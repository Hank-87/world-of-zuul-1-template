package cn.edu.whut.sept.zuul;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 一次可恢复的游戏状态。界面和数据库均只接触不可变集合。
 * @param name 玩家姓名
 * @param room 当前地点
 * @param capacity 负重上限
 * @param stage 调查阶段
 * @param unlocked 门禁状态
 * @param photo 摄影成就
 * @param items 物品标识到持有者的映射
 * @param history 最早的位置排在前面
 * @param visited 所有到访地点
 */
record GameSnapshot(String name, String room, int capacity, Quest.Stage stage,
                    boolean unlocked, boolean photo, Map<String, String> items,
                    List<String> history, Set<String> visited) {
    /** 固定集合并检查不依赖地图的约束。 */
    GameSnapshot {
        items = Map.copyOf(items);
        history = List.copyOf(history);
        visited = Set.copyOf(visited);
        boolean eaten = "consumed".equals(items.get("cookie"));
        if ("guard".equals(items.get("card")) == "guard".equals(items.get("whistle"))
                || (unlocked && "guard".equals(items.get("card")))
                || name.isBlank() || stage == null || capacity != (eaten ? 12 : 10)
                || !visited.contains("outside") || !visited.contains(room) || room.equals("portal")
                || history.contains("portal") || !visited.containsAll(history)
                || (!unlocked && (visited.contains("server") || !"server".equals(items.get("cable"))
                || items.entrySet().stream().anyMatch(e -> e.getValue().equals("server") && !e.getKey().equals("cable"))))
                || (photo && !eaten) || (stage.ordinal() >= Quest.Stage.RESTORED.ordinal()
                && !visited.contains("server"))) {
            throw new IllegalArgumentException("Invalid game state");
        }
    }
}
