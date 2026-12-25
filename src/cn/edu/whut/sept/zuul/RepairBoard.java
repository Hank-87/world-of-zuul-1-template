package cn.edu.whut.sept.zuul;

/** 临时维修面板。位掩码从低位到高位分别表示北、东、南、西四个接口。 */
final class RepairBoard {
    /** 九块接线片，左上角西侧输入，右下角东侧输出。 */
    private final int[] tiles = {5,10,6,3,5,12,9,10,5};
    /** 保险丝是否已在面板内装好。 */
    private boolean fused;
    /** 自检开始时刻。 */
    private long start;
    /** 防止自检完成后重复提交。 */
    private boolean finished;
    /** 自检期间不允许改线。 */
    private boolean running;

    /** 每次检修使用独立的初始接线。 */
    RepairBoard() { }

    /**
     * 查询接线方向。
     * @param index 接线片编号
     * @return 端口掩码
     */
    int ports(int index) {
        return tiles[index];
    }

    /** 将保险丝放入临时插座，成功前不修改背包。 */
    void install() {
        if (!running) fused = true;
    }

    /**
     * 查询供电状态。
     * @return 是否已装入保险丝
     */
    boolean powered() {
        return fused;
    }

    /**
     * 顺时针旋转九十度，西侧端口转到北侧。
     * @param index 接线片编号
     */
    void rotate(int index) {
        if (running) return;
        int mask = tiles[index];
        tiles[index] = ((mask << 1) & 15) | (mask >> 3);
    }

    /**
     * 沿成对接通的端口追踪信号。每片仅有两个端口，排除来路后只剩一个出口。
     * @return 能从左上角输入端到达的接线片位集
     */
    int live() {
        if (!fused) return 0;
        int index = 0, incoming = 8, reached = 0;
        while (index >= 0 && index < tiles.length && (reached & (1 << index)) == 0) {
            int ports = tiles[index];
            if ((ports & incoming) == 0) break;
            reached |= 1 << index;
            int outgoing = ports ^ incoming;
            switch (outgoing) {
                case 1 -> { index -= 3; incoming = 4; }
                case 2 -> {
                    if (index % 3 == 2) return reached;
                    index++;
                    incoming = 8;
                }
                case 4 -> { index += 3; incoming = 1; }
                case 8 -> {
                    if (index % 3 == 0) return reached;
                    index--;
                    incoming = 2;
                }
                default -> throw new IllegalStateException("Invalid connector");
            }
        }
        return reached;
    }

    /**
     * 判断输出端是否收到信号。
     * @return 右下角接线片向东导通
     */
    boolean connected() {
        return (live() & (1 << 8)) != 0 && (tiles[8] & 2) != 0;
    }

    /**
     * 发起自检，条件不足时允许继续调整。
     * @param now 单调时钟的纳秒读数
     */
    void start(long now) {
        if (!running && connected()) {
            running = true;
            start = now;
        }
    }

    /**
     * 判断是否锁定接线。
     * @return 是否开始自检
     */
    boolean checking() {
        return running;
    }

    /**
     * 计算自检进度。
     * @param now 单调时钟的纳秒读数
     * @return 从零到一的进度
     */
    double progress(long now) {
        return running ? Math.clamp((now-start)/900000000.0,0,1) : 0;
    }

    /**
     * 领取消耗材料的唯一一次提交机会。
     * @param now 单调时钟的纳秒读数
     * @param motion 是否播放自检动画
     * @return 本次是否应执行原有的维修命令
     */
    boolean finish(long now, boolean motion) {
        if (!running || finished || motion && progress(now)<1) return false;
        finished = true;
        return true;
    }
}
