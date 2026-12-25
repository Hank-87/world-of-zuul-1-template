package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/** 每局新建校园，房间标识与存档设计一致。 */
final class Campus {
    /** 按地图顺序保存地点。 */
    private final Map<String, Room> rooms = new LinkedHashMap<>();
    /** 在给定上界内选择随机下标，测试可以指定落点。 */
    private final IntUnaryOperator choose;
    /** 刷卡后保持开启，直到本局结束。 */
    private boolean unlocked;
    /** 暂不属于背包或地面的物品，例如保管中的门禁卡。 */
    private final Inventory reserved = new Inventory();

    /**
     * 建立双向道路，异常实验室只有入口。
     * @param choose 接受候选数量，返回从零开始的下标
     */
    Campus(IntUnaryOperator choose) {
        this.choose = choose;
        rooms.put("outside", new Room("outside the main entrance of the university"));
        rooms.put("theater", new Room("in a lecture theater"));
        rooms.put("pub", new Room("in the campus pub"));
        rooms.put("lab", new Room("in a computing lab"));
        rooms.put("office", new Room("in the computing admin office"));
        rooms.put("library", new Room("in the library"));
        rooms.put("archive", new Room("in the archive"));
        rooms.put("server", new Room("in the server room"));
        rooms.put("garden", new Room("in the garden"));
        rooms.put("dorm", new Room("in the dorm"));
        rooms.put("gym", new Room("in the gym"));
        rooms.put("portal", new Room("in the anomalous lab"));

        road("pub", "east", "outside", "west");
        road("outside", "east", "theater", "west");
        road("outside", "south", "lab", "north");
        road("lab", "east", "office", "west");
        road("theater", "east", "library", "west");
        road("library", "north", "archive", "south");
        road("office", "east", "server", "west");
        road("pub", "south", "garden", "north");
        road("garden", "west", "dorm", "east");
        road("garden", "south", "gym", "north");
        room("gym").setExit("east", room("portal"));
        placeItems();
    }

    /**
     * 查找地图节点。
     * @param id 地点标识
     * @return 对应房间
     */
    Room room(String id) {
        return rooms.get(id);
    }

    /**
     * 同时设置去程和回程。
     * @param from 起点
     * @param direction 去程方向
     * @param to 终点
     * @param reverse 回程方向
     */
    private void road(String from, String direction, String to, String reverse) {
        room(from).setExit(direction, room(to));
        room(to).setExit(reverse, room(from));
    }

    /** 将每件器材放在玩家能从校门步行到达的位置。 */
    private void placeItems() {
        room("lab").floor().add(new Item("camera", "A camera with an empty memory card.", 6));
        room("lab").floor().add(new Item("tripod", "A folding steel tripod.", 6));
        room("theater").floor().add(new Item("chalk", "A short stick of white chalk.", 1));
        room("pub").floor().add(new Item("mug", "A chipped campus mug.", 2));
        reserved.add(new Item("card", "A server room access card.", 1));
        room("office").floor().add(new Item("folder", "An empty project folder.", 2));
        room("library").floor().add(new Item("book", "A thick field guide.", 4));
        reserved.add(new Item("usb", "A drive marked OFFLINE BACKUP.", 1));
        room("archive").floor().add(new Item("letter", "A note about the backup drive.", 1));
        room("server").floor().add(new Item("cable", "A spare network cable.", 2));
        room("garden").floor().add(new Item("leaf", "A pressed maple leaf.", 1));
        room("dorm").floor().add(new Item("lamp", "A desk lamp.", 3));
        room("dorm").floor().add(new Item("pen", "A blue fountain pen.", 1));
        room("gym").floor().add(new Item("ball", "A basketball.", 3));
        room("gym").floor().add(new Item("whistle", "A brass whistle engraved with the guard's initials.", 1));
        room("dorm").floor().add(new Item("toolkit", "Insulated tools for the server cabinet.", 2));
        room("pub").floor().add(new Item("fuse", "A spare fuse for the server.", 1));
        String[] hidingPlaces = {"pub", "dorm", "garden", "theater"};
        room(hidingPlaces[choose.applyAsInt(hidingPlaces.length)]).floor()
                .add(new Item("cookie", "Magic cookie. Eat it to carry two extra units.", 0));
    }

    /**
     * 传送落点避开门禁和传送入口。
     * @return 可正常步行离开的房间
     */
    Room landing() {
        String[] destinations = {"outside", "theater", "garden"};
        return room(destinations[choose.applyAsInt(destinations.length)]);
    }

    /**
     * 判断目标是否需要先刷卡。
     * @param destination 目的地
     * @return 当前门禁是否阻止进入
     */
    boolean locked(Room destination) {
        return destination == room("server") && !unlocked;
    }

    /**
     * 在办公室的读卡器上使用门禁卡。
     * @param player 操作人
     * @return 开门结果或缺少的条件
     */
    String unlock(Player player) {
        if (player.room() != room("office")) {
            return "The card reader is in the office.";
        }
        if (unlocked) {
            return "The server room is already open.";
        }
        if (!player.carries("card")) {
            return "Take the card first.";
        }
        unlocked = true;
        return "Door unlocked. Go east to enter the server room.";
    }

    /**
     * 直接读取各房间的出口，避免地图和实际路线不一致。
     * @param player 提供当前位置和到访记录
     * @return 各方向对应的目的地和门禁状态
     */
    String map(Player player) {
        StringBuilder text = new StringBuilder("@ here   + visited   ? unexplored");
        if (player.hasVisited(room("office"))) text.append(unlocked ? "   Door: open" : "   Door: locked");
        text.append("\nRoom           North       East        South       West");
        Map<Room, String> ids = new java.util.HashMap<>();
        rooms.forEach((id, room) -> ids.put(room, id));
        rooms.forEach((id, place) -> {
            if (!player.hasVisited(place)) return;
            String mark = place == player.room() ? "@" : "+";
            text.append(String.format("%n%-15s", mark + id));
            if (place == room("portal")) {
                text.append("Random transfer");
            } else {
                for (String direction : new String[]{"north", "east", "south", "west"}) {
                    Room destination = place.getExit(direction);
                    String label = destination == null ? "." : player.hasVisited(destination) ? ids.get(destination) : "?";
                    text.append(String.format("%-12s", locked(destination) ? label + "[X]" : label));
                }
            }
        });
        return text.toString().stripTrailing();
    }

    /**
     * 按地面清单查找玩家放下的任务物品。
     * @param id 物品标识
     * @return 当前所在房间标识
     * @throws IllegalStateException 未携带的任务物品也不在地图上
     */
    String locate(String id) {
        return rooms.entrySet().stream()
                .filter(entry -> entry.getValue().floor().find(id) != null)
                .map(Map.Entry::getKey).findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing item: " + id));
    }

    /**
     * 广度优先寻找最短步行路线。跳过锁门和随机传送，返回第一步。
     * @param start 当前位置
     * @param target 目标地点标识
     * @param action 到达后可执行的命令
     * @return 一条能直接输入的命令
     */
    String nextStep(Room start, String target, String action) {
        Room goal = room(target);
        if (start == goal) {
            return action;
        }
        java.util.Queue<Room> queue = new java.util.ArrayDeque<>();
        Map<Room, String> first = new java.util.HashMap<>();
        first.put(start, "");
        queue.add(start);
        while (!queue.isEmpty()) {
            Room here = queue.remove();
            for (String direction : new String[]{"north", "east", "south", "west"}) {
                Room next = here.getExit(direction);
                if (next == null || locked(next) || next == room("portal") || first.containsKey(next)) {
                    continue;
                }
                String step = here == start ? "go " + direction : first.get(here);
                if (next == goal) {
                    return step;
                }
                first.put(next, step);
                queue.add(next);
            }
        }
        throw new IllegalStateException("No walking route to " + target);
    }

    /**
     * 获取本局地点总数，含传送入口。
     * @return 地点数
     */
    int size() {
        return rooms.size();
    }

    /**
     * 查找稳定的存档标识。
     * @param room 本局房间
     * @return 地点标识
     */
    String id(Room room) {
        return rooms.entrySet().stream().filter(e -> e.getValue() == room)
                .findFirst().orElseThrow().getKey();
    }

    /**
     * 读取地图节点，供存档和绘制出口使用。
     * @return 地点表的只读视图
     */
    Map<String, Room> locations() {
        return java.util.Collections.unmodifiableMap(rooms);
    }

    /**
     * 读档时按保存的归属重新分配新局物品。
     * @param saved 已读取的快照
     * @param bag 新玩家的空背包
     */
    void resume(GameSnapshot saved, Inventory bag) {
        Map<String, Item> catalog = new LinkedHashMap<>();
        reserved.contents().forEach(item -> catalog.put(item.id(), item));
        reserved.clear();
        for (Room room : rooms.values()) {
            room.floor().contents().forEach(item -> catalog.put(item.id(), item));
            room.floor().clear();
        }
        if (!catalog.keySet().equals(saved.items().keySet())
                || !rooms.keySet().containsAll(saved.visited())) {
            throw new IllegalArgumentException("Unknown room or item");
        }
        catalog.forEach((id, item) -> {
            String owner = saved.items().get(id);
            if ("bag".equals(owner)) {
                bag.add(item);
            } else if (rooms.containsKey(owner) && !"portal".equals(owner)) {
                room(owner).floor().add(item);
            } else if ("installed".equals(owner) && (id.equals("fuse") || id.equals("cable"))) {
                reserved.add(item);
            } else if ("cabinet".equals(owner) && id.equals("usb")) {
                reserved.add(item);
            } else if ("guard".equals(owner) && ("card".equals(id) || "whistle".equals(id))) {
                reserved.add(item);
            } else if (!("cookie".equals(id) && "consumed".equals(owner))) {
                throw new IllegalArgumentException("Invalid item location");
            }
        });
        unlocked = saved.unlocked();
    }

    /**
     * 获取由角色或设施保管的物品位置。
     * @param items 快照中的物品位置表
     */
    void recordReserved(Map<String, String> items) {
        reserved.contents().forEach(item -> items.put(item.id(), switch (item.id()) {
            case "usb" -> "cabinet";
            case "cable", "fuse" -> "installed";
            default -> "guard";
        }));
    }

    /**
     * 在校门交换等重物品，首次交谈前捡到铜哨也有效。
     * @param player 对话中的玩家
     * @return 保安的答复
     */
    String guard(Player player) {
        if (reserved.find("card") == null) {
            return "Guard: The card reader is in the office south and east of here.";
        }
        if (!player.carries("whistle")) {
            return "Guard: The lab is south. I lost my whistle near the gym. Bring it back for a card.";
        }
        player.exchange(reserved);
        return "Guard: My whistle! Here is the access card. Use it in the office.\nUnlocked: Good Neighbor";
    }

    /**
     * 查询尚未发放的物品。
     * @param id 物品标识
     * @return 是否由角色或设施保管
     */
    boolean holds(String id) {
        return reserved.find(id) != null;
    }

    /**
     * 以实验中断的时间开启柜门，线索可在看见后随时回查。
     * @param player 当前玩家
     * @param code 四位时间
     * @return 操作反馈
     */
    String openCabinet(Player player, String code) {
        if (player.room() != room("archive")) {
            return "The cabinet is in the archive.";
        }
        if (!holds("usb")) {
            return "The cabinet is already open.";
        }
        if (!player.hasVisited(room("garden")) || !player.hasVisited(room("theater"))) {
            return "Read both clocks in the garden and theater first.";
        }
        if (code == null || !code.matches("[0-9]{4}")) {
            return "Usage: open HHMM";
        }
        if (!code.equals("1842")) {
            return "Wrong time. Use the 24-hour clock.";
        }
        reserved.transfer("usb", player.room().floor());
        return "Cabinet opened. You can now take usb.";
    }

    /**
     * 全部条件满足后一次安装两件零件，保留工具箱。
     * @param player 操作人
     * @return 缺少的条件或维修结果
     */
    String repair(Player player) {
        if (player.room() != room("server")) {
            return "Use the toolkit in the server room.";
        }
        if (holds("fuse")) {
            return "The server is already repaired.";
        }
        for (String id : new String[]{"toolkit", "fuse", "cable"}) {
            if (!player.carries(id)) {
                return "Missing " + id + ". Check " + locate(id) + ".";
            }
        }
        player.install(reserved);
        return "Server online. Use the USB drive.\nUnlocked: Repair Expert";
    }

    /**
     * 用实际物品归属判断两项支线成就。
     * @return 已完成的委托和维修
     */
    java.util.List<String> achievements() {
        java.util.List<String> earned = new java.util.ArrayList<>();
        if (holds("whistle")) earned.add("Good Neighbor");
        if (holds("fuse")) earned.add("Repair Expert");
        return earned;
    }
}
