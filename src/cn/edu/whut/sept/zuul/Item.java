package cn.edu.whut.sept.zuul;

/**
 * 校园物品，命令使用短标识，查看时显示完整描述。
 * @param id 英文标识
 * @param description 物品说明
 * @param weight 非负重量
 */
record Item(String id, String description, int weight) {
    /** all 留给批量丢弃，不能作为单件物品的名字。 */
    Item {
        if (!id.matches("[a-z]+") || id.equals("all") || weight < 0 || description.isBlank()) {
            throw new IllegalArgumentException("Invalid item: " + id);
        }
    }
}
