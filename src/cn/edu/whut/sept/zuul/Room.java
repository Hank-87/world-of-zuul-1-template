package cn.edu.whut.sept.zuul;

import java.util.Set;
import java.util.HashMap;

/** 校园地图中的一个地点，以方向为键保存单向出口。 */
public class Room
{
    /** 不含出口的方位短语。 */
    private final String description;
    /** 房间地面上的物品。 */
    private final Inventory floor = new Inventory();

    /**
     * 获取本房间的物品清单。
     * @return 地面清单
     */
    Inventory floor() {
        return floor;
    }

    /** 以方向为键的相邻房间表。 */
    private HashMap<String, Room> exits;

    /**
     * 创建尚未连接出口的地点。
     * @param description 可接在英文位置提示之后的短语
     */
    public Room(String description)
    {
        this.description = description;
        exits = new HashMap<>();
    }

    /**
     * 设置或覆盖一个方向的出口。回程需要在相邻房间单独设置。
     * @param direction 方向名
     * @param neighbor 沿此方向到达的房间
     */
    public void setExit(String direction, Room neighbor)
    {
        exits.put(direction, neighbor);
    }

    /**
     * 取得简短的位置描述。
     * @return 不含出口的位置描述
     */
    public String getShortDescription()
    {
        return description;
    }

    /**
     * 生成进入房间时显示的文本。
     * @return 当前地点描述及换行后的出口列表
     */
    public String getLongDescription()
    {
        return "You are " + description + ".\n" + getExitString() + "\n" + floor.describe("Floor");
    }

    /**
     * 列出本地点的可用方向。
     * @return 出口方向列表，顺序由映射决定
     */
    private String getExitString()
    {
        String returnString = "Exits:";
        Set<String> keys = exits.keySet();
        for(String exit : keys) {
            returnString += " " + exit;
        }
        return returnString;
    }

    /**
     * 查询指定方向，不改变玩家位置。
     * @param direction 方向名
     * @return 相邻房间，无出口时返回 {@code null}
     */
    public Room getExit(String direction)
    {
        return exits.get(direction);
    }
}
