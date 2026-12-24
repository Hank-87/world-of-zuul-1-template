package cn.edu.whut.sept.zuul;

/** 每个角色有固定的谈话地点，移动和查看时共用同一个提示。 */
enum Npc {
    /** 校门保安。 */
    GUARD("guard", "outside"),
    /** 实验室负责人。 */
    PROFESSOR("professor", "lab"),
    /** 备份登记人。 */
    LIBRARIAN("librarian", "library");

    /** talk 命令使用的标识。 */
    final String id;
    /** 角色所在地点。 */
    private final String location;

    /**
     * 创建固定地点的角色。
     * @param id 角色标识
     * @param location 房间标识
     */
    Npc(String id, String location) {
        this.id = id;
        this.location = location;
    }

    /**
     * 查找当前房间可交谈的角色。
     * @param campus 本局地图
     * @param room 当前房间
     * @return 在场角色，无人时返回空值
     */
    static Npc at(Campus campus, Room room) {
        for (Npc npc : values()) {
            if (campus.room(npc.location) == room) {
                return npc;
            }
        }
        return null;
    }
}
