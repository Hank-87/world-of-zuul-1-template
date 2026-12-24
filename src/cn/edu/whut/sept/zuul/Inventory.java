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
}
