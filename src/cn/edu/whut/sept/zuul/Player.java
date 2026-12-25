package cn.edu.whut.sept.zuul;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/** 玩家走过的路线允许重复到访，探索进度只计算不同的地点。 */
final class Player {
    /** 显示名称。 */
    private final String name;
    /** 当前位置不在栈顶，回退一次只需弹出一个房间。 */
    private final Deque<Room> history = new ArrayDeque<>();
    /** 包含起点。 */
    private final Set<Room> visited = new HashSet<>();
    /** 当前停留位置。 */
    private Room room;
    /** 背包按重量限制，不限制件数。 */
    private final Inventory bag = new Inventory();
    /** 初始负重上限。 */
    private int capacity = 10;
    /** 首次同时携带两件摄影器材后永久保留。 */
    private boolean photoBadge;
    /** 校园地点总数，用于探索进度。 */
    private final int roomCount;

    /**
     * 在指定规模的校园中开始探索。
     * @param name 显示名
     * @param start 出生地点
     * @param roomCount 校园地点总数
     */
    Player(String name, Room start, int roomCount) {
        this.roomCount = roomCount;
        this.name = name.isBlank() ? "Player" : name.strip();
        room = start;
        visited.add(start);
    }

    /**
     * 查询当前位置。
     * @return 当前房间
     */
    Room room() {
        return room;
    }

    /**
     * 仅在移动条件满足后调用。
     * @param destination 最终落点
     */
    void moveTo(Room destination) {
        history.push(room);
        room = destination;
        visited.add(room);
    }

    /**
     * 沿原路退一步，不把离开的房间再次压栈。
     * @return 有可回退的历史时为真
     */
    boolean back() {
        if (history.isEmpty()) {
            return false;
        }
        room = history.pop();
        return true;
    }

    /**
     * 显示身份和探索进度。
     * @return 当前状态
     */
    String status() {
        return status(java.util.List.of());
    }

    /**
     * 合并玩家和校园事件的成就。
     * @param events 已获得的事件成就
     * @return 当前状态
     */
    String status(java.util.List<String> events) {
        return name + " | " + room.getShortDescription() + " | Visited: " + visited.size() + "/" + roomCount
                + " | Load: " + bag.weight() + "/" + capacity
                + "\nBadges: " + badges(events);
    }

    /**
     * 同时查看地面与随身物品。
     * @return 两份独立清单
     */
    String items() {
        return room.floor().describe("Floor") + "\n" + bag.describe("Bag");
    }

    /**
     * 确认重量后拾取，恰好达到上限也允许。
     * @param id 物品标识
     * @return 拾取结果
     */
    String take(String id) {
        Item item = room.floor().find(id);
        if (item == null) {
            return "Not on the floor: " + id + ". Try look.";
        }
        if (item.weight() > remainingCapacity()) {
            return "Too heavy. Remaining capacity: " + (remainingCapacity());
        }
        room.floor().transfer(id, bag);
        if (!photoBadge && carries("camera") && carries("tripod")) {
            photoBadge = true;
            return "Taken: " + id + "\nUnlocked: Photo Partners";
        }
        return "Taken: " + id;
    }

    /**
     * 将物品留在当前位置。
     * @param id 物品标识或 all
     * @return 操作结果
     */
    String drop(String id) {
        if ("all".equals(id)) {
            int count = bag.transferAll(room.floor());
            return count == 0 ? "Bag is empty." : "Items dropped: " + count;
        }
        return bag.transfer(id, room.floor()) ? "Dropped: " + id : "Not in bag: " + id;
    }

    /**
     * 经过传送入口时只计入探索进度，不生成停留记录。
     * @param entrance 传送房间
     */
    void visit(Room entrance) {
        visited.add(entrance);
    }

    /**
     * 只有取出饼干成功时才提升负重。
     * @param id 请求食用的物品标识
     * @return 食用结果
     */
    String eat(String id) {
        if (!"cookie".equals(id)) {
            return "Usage: eat cookie";
        }
        if (!bag.consumeCookie()) {
            return "No cookie in your bag.";
        }
        capacity += 2;
        return "You ate the cookie. Capacity: " + capacity;
    }

    /**
     * 查询背包，使用门禁卡时不消耗道具。
     * @param id 物品标识
     * @return 是否随身携带
     */
    boolean carries(String id) {
        return bag.find(id) != null;
    }

    /**
     * 查询探索记录。
     * @param place 地图节点
     * @return 是否曾经进入
     */
    boolean hasVisited(Room place) {
        return visited.contains(place);
    }

    /**
     * 查询背包还能承受的重量。
     * @return 剩余负重
     */
    int remainingCapacity() {
        return capacity - bag.weight();
    }

    /**
     * 满载时给出单件丢弃建议。
     * @return 可释放负重的命令
     */
    String lightenLoad() {
        return "drop " + bag.heaviestOptionalItem();
    }

    /**
     * 传送入口也计作探索地点。
     * @return 是否已到访全部地点
     */
    boolean exploredAll() {
        return visited.size() == roomCount;
    }

    /**
     * 汇总本局已获得的成就。
     * @param events 校园事件成就
     * @return 成就名称，尚未取得时显示 none
     */
    private String badges(java.util.List<String> events) {
        java.util.List<String> earned = new java.util.ArrayList<>();
        if (exploredAll()) {
            earned.add("Campus Guide");
        }
        if (photoBadge) {
            earned.add("Photo Partners");
        }
        earned.addAll(events);
        return earned.isEmpty() ? "none" : String.join(", ", earned);
    }

    /**
     * 采集本局状态，栈底为第一次移动前的位置。
     * @param campus 当前地图
     * @param stage 任务阶段
     * @return 与后续操作隔离的快照
     */
    GameSnapshot snapshot(Campus campus, Quest.Stage stage) {
        var items = new java.util.TreeMap<String, String>();
        campus.locations().forEach((id, place) ->
                place.floor().contents().forEach(item -> items.put(item.id(), id)));
        campus.recordReserved(items);
        bag.contents().forEach(item -> items.put(item.id(), "bag"));
        if (capacity == 12) {
            items.put("cookie", "consumed");
        }
        return new GameSnapshot(name, campus.id(room), capacity, stage,
                !campus.locked(campus.room("server")), photoBadge, items,
                history.reversed().stream().map(campus::id).toList(),
                visited.stream().map(campus::id).collect(java.util.stream.Collectors.toSet()));
    }

    /**
     * 只在全新实例中调用，不经过移动或拾取命令。
     * @param saved 已读取的状态
     * @param campus 新局地图
     */
    void resume(GameSnapshot saved, Campus campus) {
        campus.resume(saved, bag);
        room = campus.room(saved.room());
        saved.history().forEach(id -> history.push(campus.room(id)));
        saved.visited().forEach(id -> visited.add(campus.room(id)));
        capacity = saved.capacity();
        photoBadge = saved.photo();
        if (remainingCapacity() < 0 || (!photoBadge && carries("camera") && carries("tripod"))) {
            throw new IllegalArgumentException("Invalid inventory");
        }
    }

    /**
     * 查看随身物品。
     * @return 不可修改的清单
     */
    java.util.List<Item> contents() {
        return bag.contents();
    }

    /**
     * 用一枚铜哨换取等重的门禁卡。
     * @param guard 保管清单
     */
    void exchange(Inventory guard) {
        if (bag.transfer("whistle", guard)) {
            guard.transfer("card", bag);
        }
    }

    /**
     * 由机房在校验所有零件后调用。
     * @param installed 已安装的零件
     */
    void install(Inventory installed) {
        bag.transfer("fuse", installed);
        bag.transfer("cable", installed);
    }
}
