package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.Map;

/** 以物品标识为键，按放入顺序列出清单。 */
final class Inventory {
    /** 地面和背包各自持有独立的集合。 */
    private final Map<String, Item> items = new LinkedHashMap<>();

    /** 初始清单为空。 */
    Inventory() { }

    /**
     * 放入物品，防止意外覆盖原物品。
     * @param item 要放入的物品
     */
    void add(Item item) {
        if (items.putIfAbsent(item.id(), item) != null) {
            throw new IllegalArgumentException("Duplicate item: " + item.id());
        }
    }

    /**
     * 计算清单总重。
     * @return 当前物品的重量之和
     */
    int weight() {
        return items.values().stream().mapToInt(Item::weight).sum();
    }

    /**
     * 列出每件物品的用途和重量。
     * @param title 清单所属位置
     * @return 物品明细，空集合也显示总重
     */
    String describe(String title) {
        StringBuilder text = new StringBuilder(title).append(" (weight: ").append(weight()).append(")");
        if (items.isEmpty()) {
            return text.append(": empty").toString();
        }
        for (Item item : items.values()) {
            text.append("\n  ").append(item.id()).append(" [").append(item.weight())
                    .append("] ").append(item.description());
        }
        return text.toString();
    }

    /**
     * 按标识查找，不移除物品。
     * @param id 物品标识
     * @return 找不到时返回 {@code null}
     */
    Item find(String id) {
        return items.get(id);
    }

    /**
     * 目标接受后再从来源移除，避免重名导致物品丢失。
     * @param id 待移动的物品
     * @param target 接收清单
     * @return 源清单中存在该物品时为真
     */
    boolean transfer(String id, Inventory target) {
        Item item = find(id);
        if (item == null) {
            return false;
        }
        target.add(item);
        items.remove(id);
        return true;
    }

    /**
     * 一次丢弃整个背包。
     * @param target 所在房间的地面
     * @return 移动件数，包括零重量物品
     */
    int transferAll(Inventory target) {
        int count = items.size();
        for (String id : java.util.List.copyOf(items.keySet())) {
            transfer(id, target);
        }
        return count;
    }

    /**
     * 只允许饼干离开游戏，避免误删任务物品。
     * @return 实际消耗了一块饼干时为真
     */
    boolean consumeCookie() {
        return items.remove("cookie") != null;
    }

    /**
     * 在满载时推荐一件非任务物品，不让玩家为取卡而丢下备份。
     * @return 最重的可放下物品标识
     */
    String heaviestOptionalItem() {
        return items.values().stream()
                .filter(item -> !java.util.Set.of("card", "usb", "whistle", "toolkit", "cable", "fuse").contains(item.id()))
                .max(java.util.Comparator.comparingInt(Item::weight)).orElseThrow().id();
    }

    /**
     * 获取当前物品，不暴露可修改的集合。
     * @return 按放入顺序排列的物品
     */
    java.util.List<Item> contents() {
        return java.util.List.copyOf(items.values());
    }

    /** 仅在重建存档副本时移除默认布局。 */
    void clear() {
        items.clear();
    }
}
