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
        boolean fixed = "installed".equals(items.get("fuse"));
        if (fixed != "installed".equals(items.get("cable"))
                || (fixed && !visited.contains("server"))
                || "guard".equals(items.get("card")) == "guard".equals(items.get("whistle"))
                || (unlocked && "guard".equals(items.get("card")))
                || name.isBlank() || stage == null || capacity != (eaten ? 12 : 10)
                || !visited.contains("outside") || !visited.contains(room) || room.equals("portal")
                || history.contains("portal") || !visited.containsAll(history)
                || (!unlocked && (visited.contains("server") || !"server".equals(items.get("cable"))
                || items.entrySet().stream().anyMatch(e -> e.getValue().equals("server") && !e.getKey().equals("cable"))))
                || (photo && !eaten) || (stage.ordinal() >= Quest.Stage.RESTORED.ordinal()
                && (!visited.contains("server") || !fixed || "cabinet".equals(items.get("usb"))))) {
            throw new IllegalArgumentException("Invalid game state");
        }
    }

    /**
     * 四项成就按同一顺序展示在日志和通关页。
     * @return 中文成就名
     */
    String badges() {
        var names = new java.util.ArrayList<String>();
        if ("guard".equals(items.get("whistle"))) names.add("拾金不昧");
        if ("installed".equals(items.get("fuse"))) names.add("维修能手");
        if (photo) names.add("摄影搭档");
        if (visited.size() == 12) names.add("校园向导");
        return names.isEmpty() ? "暂无" : String.join(" · ", names);
    }
}
