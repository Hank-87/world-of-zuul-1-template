package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;

/** 每次操作独占短连接。每槽的主记录、物品和路径在同一事务内更新。 */
final class SaveStore {
    /** 存档和全局偏好共用的文件。 */
    private final Path file;

    /**
     * 绑定数据库文件，第一次存取时建库。
     * @param file 本地路径
     */
    SaveStore(Path file) {
        this.file = file.toAbsolutePath();
    }

    /**
     * 定位用户数据目录，测试或便携运行时可指定独立路径。
     * @return 当前用户的数据库
     */
    static SaveStore local() {
        String base = System.getenv("LOCALAPPDATA");
        Path dir = Path.of(base == null ? System.getProperty("user.home") : base, "CampusZuul");
        return new SaveStore(Path.of(System.getProperty("campus.db", dir.resolve("campus.db").toString())));
    }

    /**
     * 每个连接都必须单独启用外键。
     * @return 初始化完成的连接
     * @throws SQLException 无法访问数据库
     */
    private Connection open() throws SQLException {
        try {
            Files.createDirectories(file.getParent());
        } catch (IOException ex) {
            throw new SQLException("Cannot create save directory", ex);
        }
        Connection db = DriverManager.getConnection("jdbc:sqlite:" + file);
        try (Statement s = db.createStatement();
             var stream = SaveStore.class.getResourceAsStream("/save-schema.sql")) {
            if (stream == null) {
                throw new SQLException("Missing save-schema.sql");
            }
            String sql = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            for (String part : sql.split(";")) {
                if (!part.isBlank()) {
                    s.execute(part);
                }
            }
            return db;
        } catch (SQLException | IOException ex) {
            db.close();
            throw new SQLException("Cannot open save database", ex);
        }
    }

    /**
     * 校验槽号。
     * @param slot 槽号
     */
    private static void check(int slot) {
        if (slot < 1 || slot > 3) {
            throw new IllegalArgumentException("Slot must be 1, 2 or 3");
        }
    }

    /**
     * 返回已有存档的显示摘要。
     * @return 槽号对应的姓名和本地时间
     * @throws SQLException 查询失败
     */
    Map<Integer, String> slots() throws SQLException {
        Map<Integer, String> slots = new TreeMap<>();
        try (Connection db = open(); Statement s = db.createStatement();
             ResultSet rows = s.executeQuery("SELECT slot,player_name,saved_at FROM save_slots")) {
            while (rows.next()) {
                slots.put(rows.getInt(1), rows.getString(2) + "   " + rows.getString(3));
            }
        }
        return slots;
    }

    /**
     * 参数化执行单条更新语句。
     * @param db 当前事务
     * @param sql SQL 模板
     * @param args 参数
     * @throws SQLException 写入失败
     */
    private static void write(Connection db, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = db.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            ps.executeUpdate();
        }
    }

    /**
     * 覆盖一槽，子记录失败时恢复旧进度。
     * @param slot 一至三
     * @param state 不可变快照
     * @throws SQLException 写入或校验失败
     */
    void save(int slot, GameSnapshot state) throws SQLException {
        check(slot);
        Game.restore(state);
        try (Connection db = open()) {
            db.setAutoCommit(false);
            try {
                write(db, "DELETE FROM save_slots WHERE slot=?", slot);
                write(db, "INSERT INTO save_slots VALUES(?,datetime('now','localtime'),1,?,?,?,?,?,?)",
                        slot, state.name(), state.room(), state.capacity(),
                        state.stage().name().toLowerCase(Locale.ROOT),
                        state.unlocked() ? 1 : 0, state.photo() ? 1 : 0);
                write(db, "INSERT INTO campaign VALUES(?,?)", slot, 5);
                for (var entry : state.items().entrySet()) {
                    write(db, "INSERT INTO item_locations VALUES(?,?,?)", slot, entry.getKey(), entry.getValue());
                }
                int step = 0;
                for (String room : state.history()) {
                    write(db, "INSERT INTO history VALUES(?,?,?)", slot, step++, room);
                }
                for (String room : state.visited()) {
                    write(db, "INSERT INTO visited VALUES(?,?)", slot, room);
                }
                if (!state.equals(read(db, slot))) {
                    throw new SQLException("Incomplete save");
                }
                db.commit();
            } catch (SQLException | RuntimeException ex) {
                db.rollback();
                throw ex;
            }
        }
    }

    /**
     * 读取同一事务中的全部记录。
     * @param db 当前连接
     * @param slot 已校验的槽号
     * @return 读取结果
     * @throws SQLException 缺失或不兼容
     */
    private GameSnapshot read(Connection db, int slot) throws SQLException {
        Map<String, String> items = new HashMap<>();
        List<String> history = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        try (Statement s = db.createStatement()) {
            try (ResultSet r = s.executeQuery("SELECT item,holder FROM item_locations WHERE slot=" + slot)) {
                while (r.next()) {
                    items.put(r.getString(1), r.getString(2));
                }
            }
            boolean legacy;
            try (ResultSet r = s.executeQuery("SELECT version FROM campaign WHERE slot=" + slot)) {
                legacy = !r.next();
                if (legacy) {
                    if (items.size() != 15 || items.containsKey("whistle")
                            || items.containsKey("toolkit") || items.containsKey("fuse")) {
                        throw new SQLException("Incomplete legacy slot");
                    }
                    items.put("whistle", "gym");
                    items.put("toolkit", "dorm");
                    items.put("fuse", "pub");
                } else if (r.getInt(1) != 5) {
                    throw new SQLException("Unknown campaign");
                }
            }
            try (ResultSet r = s.executeQuery("SELECT step,room FROM history WHERE slot=" + slot + " ORDER BY step")) {
                while (r.next()) {
                    if (r.getInt(1) != history.size()) {
                        throw new SQLException("Broken history");
                    }
                    history.add(r.getString(2));
                }
            }
            try (ResultSet r = s.executeQuery("SELECT room FROM visited WHERE slot=" + slot)) {
                while (r.next()) {
                    visited.add(r.getString(1));
                }
            }
            try (ResultSet r = s.executeQuery("SELECT * FROM save_slots WHERE slot=" + slot)) {
                if (!r.next() || r.getInt("format_version") != 1) {
                    throw new SQLException("Empty slot or unsupported version");
                }
                if (legacy) {
                    if (r.getString("quest").matches("restored|complete")) {
                        items.put("fuse", "installed");
                        items.put("cable", "installed");
                    }
                    if ("archive".equals(items.get("usb")) && !r.getString("quest").matches("restored|complete")) {
                        items.put("usb", "cabinet");
                    }
                    if ("office".equals(items.get("card")) && !r.getBoolean("unlocked")) {
                        items.put("card", "guard");
                    } else {
                        items.put("whistle", "guard");
                    }
                }
                return new GameSnapshot(r.getString("player_name"), r.getString("room"), r.getInt("capacity"),
                        Quest.Stage.valueOf(r.getString("quest").toUpperCase(Locale.ROOT)),
                        r.getBoolean("unlocked"), r.getBoolean("photo_badge"), items, history, visited);
            }
        }
    }

    /**
     * 仅返回通过完整性检查的独立游戏。
     * @param slot 存档槽
     * @return 恢复后的游戏
     * @throws SQLException 存档不可用
     */
    Game load(int slot) throws SQLException {
        check(slot);
        try (Connection db = open()) {
            db.setAutoCommit(false);
            return Game.restore(read(db, slot));
        } catch (IllegalArgumentException ex) {
            throw new SQLException("Invalid save", ex);
        }
    }

    /**
     * 修改或读取独立于槽位的偏好。
     * @param key 设置名
     * @param value 新值，传入空引用时仅读取
     * @return 当前值，未设置时为空字符串
     * @throws SQLException 存取失败
     */
    String setting(String key, String value) throws SQLException {
        try (Connection db = open();
             PreparedStatement ps = db.prepareStatement("SELECT value FROM settings WHERE preference=?")) {
            if (value != null) {
                write(db, "INSERT OR REPLACE INTO settings VALUES(?,?)", key, value);
            }
            ps.setString(1, key);
            try (ResultSet r = ps.executeQuery()) {
                return r.next() ? r.getString(1) : "";
            }
        }
    }
}
