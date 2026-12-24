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
        room("office").floor().add(new Item("card", "A server room access card.", 1));
        room("office").floor().add(new Item("folder", "An empty project folder.", 2));
        room("library").floor().add(new Item("book", "A thick field guide.", 4));
        room("archive").floor().add(new Item("usb", "A drive marked OFFLINE BACKUP.", 1));
        room("archive").floor().add(new Item("letter", "A note about the backup drive.", 1));
        room("server").floor().add(new Item("cable", "A spare network cable.", 2));
        room("garden").floor().add(new Item("leaf", "A pressed maple leaf.", 1));
        room("dorm").floor().add(new Item("lamp", "A desk lamp.", 3));
        room("dorm").floor().add(new Item("pen", "A blue fountain pen.", 1));
        room("gym").floor().add(new Item("ball", "A basketball.", 3));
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
}
