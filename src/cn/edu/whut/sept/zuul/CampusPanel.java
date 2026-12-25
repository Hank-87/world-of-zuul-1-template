package cn.edu.whut.sept.zuul;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import static cn.edu.whut.sept.zuul.DesktopModel.LABELS;

/** 使用固定设计坐标统一缩放绘图与点击区域。 */
@SuppressWarnings("serial")
final class CampusPanel extends JPanel {
    /** 从地图左上角开始排列，异常实验室只有单向入口。 */
    private static final String[][] GRID = {
        {"", "", "", "", "archive"},
        {"", "pub", "outside", "theater", "library"},
        {"dorm", "garden", "lab", "office", "server"},
        {"", "gym", "portal", "", ""}
    };
    /** 当前可操作区域，按绘制顺序更新。 */
    final Map<String, Rectangle> buttons = new LinkedHashMap<>();
    /** 本局界面状态，空值表示开始页。 */
    DesktopModel model;
    /** 通关摘要是否可见。 */
    boolean ending;
    /** 较大字号模式。 */
    boolean large;
    /** 正在读写磁盘时锁住游戏输入。 */
    boolean busy;
    /** 主窗口处理所有操作。 */
    private final Consumer<String> action;
    /** 每个地点只绘制一次原图。 */
    private final Map<String, BufferedImage> scenes = new HashMap<>();
    /** 两个物品列表的独立页码。 */
    private final int[] pages = {0, 0};
    /** 鼠标当前所在按钮。 */
    private String hover = "";
    /** 密码只在本次输入中保留，不写入存档。 */
    private String digits = "";
    /** 单次绘制过程使用的图形上下文。 */
    private Graphics2D g;
    /** 深色文字。 */
    private static final Color INK = new Color(0x163b40);
    /** 主操作色。 */
    private static final Color JADE = new Color(0x106d63);
    /** 提示文字。 */
    private static final Color MUTED = new Color(0x526d6c);
    /** 纸张底色。 */
    private static final Color PAPER = new Color(0xfffcf1);
    /** 高亮与进度。 */
    private static final Color GOLD = new Color(0xffca68);
    /** 浅色按钮。 */
    private static final Color MINT = new Color(0xdcece2);

    /**
     * 建立鼠标和键盘交互。
     * @param action 点击后的操作分派
     */
    CampusPanel(Consumer<String> action) {
        this.action = action;
        setPreferredSize(new Dimension(1200, 780));
        setBackground(INK);
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                String key = hit(e);
                if (!hover.equals(key)) {
                    hover = key;
                    setCursor(Cursor.getPredefinedCursor(key.isEmpty() ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
                    repaint();
                }
            }
            @Override public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    activate(hit(e));
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        for (String key : List.of("UP", "DOWN", "LEFT", "RIGHT", "BACK_SPACE", "F1")) {
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
            getActionMap().put(key, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) {
                    activate(switch (key) {
                        case "UP" -> "go north";
                        case "DOWN" -> "go south";
                        case "LEFT" -> "go west";
                        case "RIGHT" -> "go east";
                        case "F1" -> "help";
                        default -> "back";
                    });
                }
            });
        }
    }

    /**
     * 接收地图、方向、物品和任务按钮触发的游戏命令。
     * @param key 控件标识
     */
    void perform(String key) {
        String line = key.startsWith("map:") ? "go " + key.substring(4) : key;
        boolean complete = model.state.stage() == Quest.Stage.COMPLETE;
        model.act(line);
        ending = !complete && model.state.stage() == Quest.Stage.COMPLETE;
        refresh();
    }

    /** 清除旧房间的按钮，防止连续点击执行过期命令。 */
    void refresh() {
        buttons.clear();
        hover = "";
        repaint();
    }

    /**
     * 触发当前画面上的有效动作。
     * @param key 控件标识
     */
    void activate(String key) {
        if (busy || !buttons.containsKey(key)) {
            return;
        }
        if (key.startsWith("digit:")) {
            if (digits.length() < 4) {
                digits += key.substring(6);
            }
            refresh();
        } else if (key.equals("erase")) {
            digits = "";
            refresh();
        } else if (key.equals("submit")) {
            String code = digits;
            digits = "";
            action.accept("open " + code);
        } else if (key.startsWith("page")) {
            pages[key.equals("page0") ? 0 : 1]++;
            refresh();
        } else {
            digits = "";
            Arrays.fill(pages, 0);
            action.accept(key);
        }
    }

    /**
     * 计算适配窗口的等比缩放。
     * @return 缩放倍数
     */
    private double scale() {
        return Math.min(getWidth() / 1200.0, getHeight() / 780.0);
    }

    /**
     * 将屏幕坐标转换为设计坐标。
     * @param e 鼠标事件
     * @return 命中的操作标识，未命中时为空串
     */
    private String hit(MouseEvent e) {
        double x = (e.getX() - getWidth() / 2.0) / scale() + 600;
        double y = (e.getY() - getHeight() / 2.0) / scale() + 390;
        for (var entry : buttons.entrySet()) {
            if (entry.getValue().contains(x, y)) {
                return entry.getKey();
            }
        }
        return "";
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        g = (Graphics2D) graphics.create();
        g.translate(getWidth() / 2.0, getHeight() / 2.0);
        g.scale(scale(), scale());
        g.translate(-600, -390);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        buttons.clear();
        if (model == null || ending) {
            cover();
        } else {
            play();
        }
        if (busy) {
            rect(0, 0, 1200, 780, new Color(10, 25, 30, 150), 0);
            text("正在读取或保存进度…", 600, 390, 24, PAPER, true, 480);
        }
        g.dispose();
    }

    /** 绘制标题画面或通关总结。 */
    private void cover() {
        scene("outside", 0, 0, 1200, 480);
        rect(0, 480, 1200, 300, INK, 0);
        rect(0, 477, 1200, 5, GOLD, 0);
        rect(36, 36, 182, 38, INK, 12);
        text("校园探险  /  ZUUL", 127, 62, 17, PAPER, true, 165);
        text(ending ? "实验数据已恢复" : "消失的实验数据", 600, 555, 44, PAPER, true, 800);
        String subtitle = "演示在即，实验室一夜的读数却不见了。去找教授问问吧。";
        if (ending) {
            GameSnapshot s = model.state;
            subtitle = "探索 " + s.visited().size() + " / 12 个地点    ·    成就 "
                    + s.badges();
        }
        text(subtitle, 600, 599, 19, MINT, true, 950);
        button(ending ? "continue" : "new", ending ? "继续探索" : "开始调查", 334, 643, 252, 60, GOLD);
        button(ending ? "quit" : "load", ending ? "退出游戏" : "读取存档", 614, 643, 252, 60, PAPER);
        button("settings", "设置", 1066, 710, 100, 42, MINT);
    }

    /** 绘制地点、任务、反馈与操作面板。 */
    private void play() {
        GameSnapshot s = model.state;
        rect(0, 0, 1200, 780, new Color(0xecebdd), 0);
        rect(0, 0, 1200, 72, INK, 0);
        text("校园探险", 28, 46, 26, GOLD, false, 130);
        text("消失的实验数据", 165, 45, 19, PAPER, false, 200);
        text(s.name() + "   ·   已探索 " + s.visited().size() + "/12", 394, 45, 17, MINT, false, 257);
        int x = 672;
        for (String pair : List.of("log 日志", "help 帮助", "settings 设置", "save 存档", "load 读档", "quit 退出")) {
            String[] parts = pair.split(" ");
            button(parts[0], parts[1], x, 16, 77, 40, x == 927 ? GOLD : MINT);
            x += 85;
        }
        scene(s.room(), 24, 94, 740, 296);
        rect(39, 109, 145, 42, INK, 14);
        text(LABELS.get(s.room()), 111, 138, 20, PAPER, true, 128);
        rect(24, 390, 740, 96, INK, 0);
        text("当前任务", 47, 424, 16, GOLD, false, 118);
        text(model.objective(), 47, 461, 22, PAPER, false, 445);
        if (s.stage() != Quest.Stage.COMPLETE) {
            button("task", "任务提示", 501, 410, 241, 56, GOLD);
        } else {
            button("summary", "查看通关记录", 501, 410, 241, 56, GOLD);
        }
        rect(24, 501, 740, 121, PAPER, 18);
        text("调查记录", 45, 533, 18, JADE, false, 160);
        text(model.log.getFirst(), 45, 569, 20, INK, false, 695);
        if (model.log.size() > 1) {
            text(model.log.get(1), 45, 601, 16, MUTED, false, 695);
        }
        rect(24, 638, 740, 119, PAPER, 18);
        text("前往", 45, 671, 17, MUTED, false, 80);
        if (!s.history().isEmpty()) {
            button("back", "原路返回", 606, 651, 138, 33, MINT);
        }
        x = 43;
        for (String dir : List.of("north", "east", "south", "west")) {
            String dest = model.exit(s.room(), dir);
            if (!dest.isEmpty()) {
                button("go " + dir, LABELS.get(dir) + " · " + LABELS.get(dest), x, 693, 166, 48, JADE);
                x += 176;
            }
        }
        Npc npc = Npc.at(model.game.world(), model.game.world().room(s.room()));
        if (npc != null) {
            button("talk " + npc.id, "与" + LABELS.get(npc.id) + "交谈", 564, 325, 182, 47, PAPER);
        }
        if (s.room().equals("archive") && s.items().get("usb").equals("cabinet")) {
            keypad(s);
        } else if (s.room().equals("server")) {
            boolean fixed = "installed".equals(s.items().get("fuse"));
            rect(42, 317, 704, 56, INK, 13);
            text(fixed ? "服务器在线" : "等待维修", 63, 353, 18, GOLD, false, 121);
            int col = 203;
            for (String id : List.of("toolkit", "fuse", "cable", "usb")) {
                boolean ready = "bag".equals(s.items().get(id)) || (fixed && !id.equals("usb"));
                text((ready ? "● " : "○ ") + LABELS.get(id), col, 353, 17,
                        ready ? MINT : GOLD, false, 127);
                col += 132;
            }
        }
        map();
        items(false, 359);
        items(true, 556);
    }

    /** 只给真实相邻的地图节点绑定移动操作。 */
    private void map() {
        rect(784, 94, 392, 250, PAPER, 18);
        text("校园地图", 804, 128, 20, INK, false, 145);
        text("点击相邻地点移动", 982, 128, 15, MUTED, false, 175);
        Map<String, Point> points = new LinkedHashMap<>();
        for (int row = 0; row < GRID.length; row++) {
            for (int col = 0; col < GRID[row].length; col++) {
                if (!GRID[row][col].isEmpty()) {
                    points.put(GRID[row][col], new Point(834 + 73 * col, 157 + 48 * row));
                }
            }
        }
        g.setStroke(new BasicStroke(3));
        g.setColor(new Color(0x91aa9c));
        for (var e : points.entrySet()) {
            for (String dir : List.of("east", "south")) {
                Point to = points.get(model.exit(e.getKey(), dir));
                if (to != null) {
                    g.drawLine(e.getValue().x, e.getValue().y, to.x, to.y);
                }
            }
        }
        text("● 当前位置    + 已到访", 805, 162, 15, JADE, false, 235);
        points.forEach((id, p) -> {
            boolean here = id.equals(model.state.room());
            boolean seen = model.state.visited().contains(id);
            String name = id.equals("portal") ? "传送" : LABELS.get(id);
            if (id.equals("server") && !model.state.unlocked()) {
                name = "机房·锁";
            }
            rect(p.x - 33, p.y - 17, 66, 34, here ? JADE : seen ? MINT : new Color(0xebe7d8), 11);
            text((here ? "●" : seen ? "+" : "") + name, p.x, p.y + 6, 15,
                    here ? PAPER : INK, true, 61);
            for (String dir : List.of("north", "east", "south", "west")) {
                if (id.equals(model.exit(model.state.room(), dir))) {
                    buttons.put("map:" + dir, new Rectangle(p.x - 33, p.y - 17, 66, 34));
                }
            }
        });
    }

    /**
     * 每页显示三件物品；页码随房间切换归零。
     * @param bag 是否为背包
     * @param y 面板上边界
     */
    private void items(boolean bag, int y) {
        List<Item> all = model.game.visibleItems(bag);
        if (bag) {
            all = all.stream().sorted(Comparator.comparing(item ->
                    !Set.of("card", "toolkit", "usb").contains(item.id()))).toList();
        }
        int weight = all.stream().mapToInt(Item::weight).sum();
        rect(784, y, 392, bag ? 201 : 182, PAPER, 18);
        text(bag ? "我的背包" : "地面物品", 804, y + 32, 19, INK, false, 112);
        text(bag ? weight + " / " + model.state.capacity() : "总重 " + weight, 918, y + 32, 16, MUTED, false, 85);
        if (bag) {
            rect(804, y + 44, 352, 6, MINT, 6);
            rect(804, y + 44, 352 * weight / model.state.capacity(), 6, JADE, 6);
            if (!all.isEmpty()) {
                button("drop all", "全放下", 1082, y + 7, 77, 32, MINT);
            }
        }
        int index = bag ? 1 : 0;
        int count = Math.max(1, (all.size() + 2) / 3);
        int page = pages[index] % count;
        if (count > 1) {
            button("page" + index, (page + 1) + "/" + count + " >", 1003, y + 7, 71, 32, MINT);
        }
        if (all.isEmpty()) {
            text(bag ? "背包还是空的" : "这里没有可拾取的物品", 980, y + 113, 17, MUTED, true, 350);
        }
        int top = y + (bag ? 60 : 44);
        for (int i = page * 3; i < Math.min(page * 3 + 3, all.size()); i++) {
            Item item = all.get(i);
            String id = item.id();
            icon(id, 804, top + 6);
            text(LABELS.get(id) + "  ·  " + item.weight(), 836, top + 25, 17, INK, false, 138);
            buttons.put("info:" + id, new Rectangle(804, top, 171, 37));
            if (bag && Set.of("usb", "card", "cookie", "toolkit").contains(id)) {
                button(id.equals("cookie") ? "eat cookie" : "use " + id,
                        id.equals("cookie") ? "食用" : "使用", 982, top, 80, 36, JADE);
            }
            button((bag ? "drop " : "take ") + id, bag ? "放下" : "拾取", 1075, top, 83, 36, bag ? MINT : JADE);
            top += 44;
        }
    }

    /**
     * 按像素边缘缩放缓存场景。
     * @param id 房间
     * @param x 左
     * @param y 上
     * @param w 宽
     * @param h 高
     */
    private void scene(String id, int x, int y, int w, int h) {
        g.drawImage(scenes.computeIfAbsent(id, k -> new CampusArt(k).image()), x, y, w, h, null);
    }

    /**
     * 画圆角块。
     * @param x 左
     * @param y 上
     * @param w 宽
     * @param h 高
     * @param color 颜色
     * @param arc 圆角直径
     */
    private void rect(int x, int y, int w, int h, Color color, int arc) {
        g.setColor(color);
        g.fillRoundRect(x, y, w, h, arc, arc);
    }

    /**
     * 长文本缩小到可用宽度，避免姓名和对话越界。
     * @param value 文本
     * @param x 水平参考点
     * @param y 基线
     * @param size 字号
     * @param color 前景色
     * @param center 是否居中
     * @param width 最大宽度
     */
    private void text(String value, int x, int y, int size, Color color, boolean center, int width) {
        int pt = size + (large ? 3 : 0);
        do {
            g.setFont(new Font("Microsoft YaHei", size >= 18 ? Font.BOLD : Font.PLAIN, pt--));
        } while (g.getFontMetrics().stringWidth(value) > width && pt > 8);
        g.setColor(color);
        g.drawString(value, center ? x - g.getFontMetrics().stringWidth(value) / 2 : x, y);
    }

    /**
     * 按钮和命中矩形使用同一组坐标。
     * @param id 操作标识
     * @param title 中文标题
     * @param x 左
     * @param y 上
     * @param w 宽
     * @param h 高
     * @param color 背景
     */
    private void button(String id, String title, int x, int y, int w, int h, Color color) {
        buttons.put(id, new Rectangle(x, y, w, h));
        rect(x, y, w, h, hover.equals(id) ? color.darker() : color, 14);
        text(title, x + w / 2, y + h / 2 + 6, h > 45 ? 19 : 16,
                color == JADE ? Color.WHITE : INK, true, w - 12);
    }

    /**
     * 物品图标按 12 格绘制，放大时与场景保持相同的像素边缘。
     * @param id 物品标识
     * @param x 左
     * @param y 上
     */
    private void icon(String id, int x, int y) {
        Graphics2D p = (Graphics2D) g.create();
        p.translate(x, y);
        p.scale(2, 2);
        p.setColor(INK);
        Color clay = new Color(0xc86a40);
        switch (id) {
            case "whistle" -> {
                p.setColor(clay);
                p.fillOval(0, 4, 8, 8);
                p.fillRect(5, 3, 7, 4);
                p.setColor(INK);
                p.fillOval(2, 6, 4, 4);
                p.fillRect(7, 3, 2, 2);
            }
            case "toolkit" -> {
                p.drawRect(4, 1, 4, 4);
                p.setColor(clay);
                p.fillRect(0, 4, 12, 7);
                p.setColor(INK);
                p.fillRect(0, 6, 12, 1);
                p.setColor(GOLD);
                p.fillRect(5, 6, 2, 2);
            }
            case "fuse" -> {
                p.fillRect(0, 4, 12, 5);
                p.setColor(MINT);
                p.fillRect(2, 4, 8, 5);
                p.setColor(clay);
                p.fillRect(2, 6, 8, 1);
            }
            case "card", "letter" -> {
                p.fillRect(0, 2, 12, 9);
                p.setColor(id.equals("card") ? GOLD : PAPER);
                p.fillRect(1, 3, 10, 7);
                p.setColor(INK);
                p.fillRect(1, 4, 10, 2);
                p.fillRect(7, 8, 3, 1);
            }
            case "usb" -> {
                p.fillRect(4, 0, 5, 6);
                p.setColor(MINT);
                p.fillRect(5, 1, 3, 3);
                p.setColor(JADE);
                p.fillRect(3, 4, 7, 8);
                p.setColor(GOLD);
                p.fillRect(5, 8, 3, 1);
            }
            case "camera" -> {
                p.fillRect(0, 3, 12, 8);
                p.fillRect(3, 1, 5, 2);
                p.setColor(GOLD);
                p.fillRect(1, 4, 2, 1);
                p.setColor(MINT);
                p.fillOval(4, 4, 6, 6);
                p.setColor(JADE);
                p.fillOval(5, 5, 4, 4);
            }
            case "tripod" -> {
                p.fillRect(3, 0, 6, 3);
                p.fillRect(5, 3, 2, 9);
                for (int i = 0; i < 5; i++) {
                    p.fillRect(4 - i, 2 + i * 2, 2, 2);
                    p.fillRect(6 + i, 2 + i * 2, 2, 2);
                }
            }
            case "cookie", "ball" -> {
                p.setColor(clay);
                p.fillOval(0, 0, 12, 12);
                if (id.equals("cookie")) {
                    p.setColor(GOLD);
                    p.fillOval(1, 1, 10, 10);
                    p.setColor(INK);
                    p.fillRect(3, 4, 2, 2);
                    p.fillRect(7, 3, 2, 2);
                    p.fillRect(6, 8, 2, 2);
                } else {
                    p.setColor(INK);
                    p.fillRect(5, 0, 1, 12);
                    p.fillRect(0, 5, 12, 1);
                }
            }
            case "mug", "cable" -> {
                p.drawRect(7, 4, 4, 4);
                p.setColor(JADE);
                if (id.equals("mug")) {
                    p.fillRect(1, 3, 8, 8);
                } else {
                    p.drawOval(0, 1, 9, 9);
                    p.drawOval(2, 3, 5, 5);
                }
            }
            case "lamp", "leaf" -> {
                p.fillRect(5, 5, 2, 7);
                p.setColor(id.equals("lamp") ? GOLD : JADE);
                p.fillRect(3, 1, 6, 6);
                p.fillRect(1, 4, 10, 4);
            }
            case "pen", "chalk" -> {
                p.setColor(id.equals("pen") ? INK : new Color(0x8db8c1));
                for (int i = 1; i < 10; i++) {
                    p.fillRect(i, 10 - i, 2, 3);
                }
            }
            default -> {
                p.setColor(id.equals("book") ? clay : GOLD);
                p.fillRect(1, 1, 10, 10);
                p.setColor(INK);
                p.fillRect(2, 1, 1, 10);
                p.fillRect(5, 4, 4, 1);
            }
        }
        p.dispose();
    }

    /**
     * 柜门上的四位时间锁。读档后根据到访记录重建已知线索。
     * @param state 当前进度
     */
    private void keypad(GameSnapshot state) {
        rect(95, 156, 598, 222, INK, 20);
        text("档案柜  /  停电时刻", 119, 193, 21, GOLD, false, 240);
        text("24 小时制", 375, 192, 17, PAPER, false, 105);
        for (int i = 0; i < 4; i++) {
            int x = 482 + 40 * i + (i >= 2 ? 20 : 0);
            rect(x, 165, 34, 39, i == digits.length() ? GOLD : MINT, 9);
            text(i < digits.length() ? digits.substring(i, i + 1) : "·", x + 17, 193, 21, INK, true, 30);
        }
        text(":", 569, 192, 22, GOLD, true, 15);
        text(state.visited().contains("theater") ? "教室 · 傍晚六点" : "教室 · 待调查",
                121, 227, 17, MINT, false, 245);
        text(state.visited().contains("garden") ? "花园 · 分钟数是七个六相加" : "花园 · 待调查",
                377, 227, 17, MINT, false, 280);
        for (int i = 0; i < 10; i++) {
            button("digit:" + i, Integer.toString(i), 120 + i * 55, 244, 48, 46, PAPER);
        }
        button("erase", "清空", 120, 309, 185, 48, MINT);
        if (digits.length() == 4) {
            button("submit", "打开柜门", 320, 309, 342, 48, GOLD);
        } else {
            text("输入四位数后可开柜", 490, 342, 17, PAPER, true, 315);
        }
    }
}
