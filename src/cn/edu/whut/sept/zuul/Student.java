package cn.edu.whut.sept.zuul;

import java.awt.Color;
import java.awt.Graphics2D;

/** 背双肩包的学生。位置属于画面，不写入游戏存档。 */
final class Student {
    /** 同步放慢位移和步频，保持每一步的距离。 */
    private static final double WALK_SPEED = 0.8;
    /** 当前脚底中心。 */
    int x = 354, y = 479;
    /** 上次面朝的方向。 */
    boolean left;
    /** 行走起点和目的地。 */
    private int fromX, fromY, toX, toY;
    /** 出发时刻和行走时长。 */
    private long start, duration;
    /** 到达后执行一次的动作，入场时为空串。 */
    private String pending = "";

    /** 从画面中央站立。 */
    Student() { }

    /** 判断行走状态。
     * @return 是否有尚未执行的操作 */
    boolean occupied() {
        return !pending.isEmpty();
    }

    /**
     * 开始一段短距离移动。
     * @param key 抵达时执行的操作
     * @param targetX 目标横坐标
     * @param targetY 目标纵坐标
     * @param now 出发时刻
     */
    void walk(String key, int targetX, int targetY, long now) {
        fromX = x;
        fromY = y;
        toX = targetX;
        toY = targetY;
        if (toX != fromX) left = toX < fromX;
        start = now;
        double baseNanos = Math.clamp(Math.hypot(toX-x, toY-y)*1350000, 165000000, 790000000);
        duration = Math.round(baseNanos / WALK_SPEED);
        pending = key;
    }

    /**
     * 推进时间，先清空待执行操作再将它交给调用者。
     * @param now 单调时钟读数
     * @return 已到达时的操作，否则为空串
     */
    String advance(long now) {
        if (duration == 0) return "";
        double t = Math.clamp((now-start)/(double)duration, 0, 1);
        double distance = t*t*(3-2*t);
        x = fromX + (int)Math.round((toX-fromX)*distance);
        y = fromY + (int)Math.round((toY-fromY)*distance);
        if (t < 1) return "";
        String command = pending;
        pending = "";
        duration = 0;
        return command;
    }

    /**
     * 根据来路从画面边缘走入，避免与两侧人物重叠。
     * @param direction 离开上一房间时的方向
     * @param now 当前时刻
     */
    void arrive(String direction, long now) {
        x = switch (direction) {
            case "east" -> 20;
            case "west" -> 828;
            default -> 354;
        };
        y = direction.equals("south") ? 345 : direction.equals("north") ? 590 : 479;
        walk("", x < 100 ? 253 : x > 800 ? 534 : 354, 479, now);
    }

    /**
     * 绘制独立摆动的鞋、手臂、背包和校服。
     * @param canvas 场景
     * @param now 动画时钟，零表示静止
     */
    void draw(Graphics2D canvas, long now) {
        Graphics2D g = (Graphics2D)canvas.create();
        g.clipRect(12,76,824,528);
        g.translate(x,y);
        g.setColor(new Color(12,18,35,135));
        g.fillOval(-38,-9,76,13);
        g.scale(left ? -4 : 4,4);
        double phase = duration == 0 ? 0 : Math.sin((now-start)*WALK_SPEED/53000000.0);
        int swing = (int)Math.round(phase*3);
        int bob = duration == 0 ? (int)Math.round(Math.sin(now/480000000.0)*0.55) : -(int)Math.round(Math.abs(phase));
        int ink = 0x192139, hair = 0x433041, skin = 0xffc690, blue = 0x4279b0;
        for (int side : new int[]{-1,1}) {
            int leg = side*3+side*swing;
            int lift = side*phase>0.5 ? 1 : 0;
            block(g,leg-2,-7,4,6-lift,ink);
            block(g,leg-1,-6,2,4-lift,0x36496c);
            block(g,leg-2,-2-lift,5,2,0xffefd1);
            block(g,leg-2,-1-lift,5,1,0xb45d3f);
        }
        g.translate(0,bob);
        block(g,-6,-16,12,10,ink);
        block(g,-5,-15,10,8,blue);
        block(g,1,-14,2,7,0xfff0ca);
        block(g,-5,-9,10,1,0x92c8da);
        block(g,-9,-15,6,9,ink);
        block(g,-8,-14,4,7,0xbd5336);
        block(g,-8,-12,4,2,0xffb44c);
        block(g,-4-swing,-13,4,6,ink);
        block(g,-3-swing,-13,2,5,0x71aecb);
        block(g,-3-swing,-9,2,2,skin);
        block(g,-6,-17,12,3,0xe97935);
        block(g,-4,-16,8,2,0xffc650);
        block(g,-6,-25,13,10,ink);
        block(g,-7,-24,15,6,ink);
        block(g,-5,-27,10,3,ink);
        block(g,-4,-26,9,6,hair);
        block(g,-2,-22,9,6,skin);
        block(g,-4,-20,2,3,skin);
        block(g,-3,-23,4,3,hair);
        block(g,1,-23,3,2,hair);
        block(g,-5,-24,5,1,0x805046);
        int eye = now != 0 && Math.floorMod(now/1000000,3900)<130 ? 1 : 2;
        block(g,2,-20,1,eye,ink);
        block(g,6,-20,1,eye,ink);
        block(g,0,-18,2,1,0xea875e);
        g.dispose();
    }

    /**
     * 填充像素色块。
     * @param g 画布
     * @param x 左边
     * @param y 顶部
     * @param w 宽度
     * @param h 高度
     * @param rgb 颜色
     */
    private static void block(Graphics2D g, int x, int y, int w, int h, int rgb) {
        g.setColor(new Color(rgb));
        g.fillRect(x,y,w,h);
    }
}
