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

    /**
     * 创建玩家。
     * @param name 显示名，空白时使用 Player
     * @param start 出生地点
     */
    Player(String name, Room start) {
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
        return name + " | " + room.getShortDescription() + " | Visited: " + visited.size();
    }
}
