package cn.edu.whut.sept.zuul;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;

/** 在低分辨率画布上绘制校园，窗口缩放时保留像素边缘。 */
final class CampusArt {
    /** 统一的场景画幅。 */
    private final BufferedImage image = new BufferedImage(400, 160, BufferedImage.TYPE_INT_RGB);
    /** 单幅图的绘图环境。 */
    private final Graphics2D g = image.createGraphics();
    /** 固定种子使树叶与云彩在重绘时保持不变。 */
    private final Random random = new Random(87);

    /**
     * 绘制一个场景。
     * @param room 房间标识
     */
    CampusArt(String room) {
        sky();
        switch (room) {
            case "outside", "garden" -> courtyard(room.equals("outside"));
            default -> interior(room);
        }
        g.dispose();
    }

    /**
     * 返回完成的画面。
     * @return 场景图
     */
    BufferedImage image() {
        return image;
    }

    /**
     * 填充矩形色块。
     * @param x 左
     * @param y 上
     * @param w 宽
     * @param h 高
     * @param rgb 颜色
     */
    private void box(int x, int y, int w, int h, int rgb) {
        g.setColor(new Color(rgb));
        g.fillRect(x, y, w, h);
    }

    /**
     * 绘制斜屋顶或投影。
     * @param rgb 颜色
     * @param xy 交替排列的横纵坐标
     */
    private void shape(int rgb, int... xy) {
        Polygon p = new Polygon();
        for (int i = 0; i < xy.length; i += 2) {
            p.addPoint(xy[i], xy[i + 1]);
        }
        g.setColor(new Color(rgb));
        g.fillPolygon(p);
    }

    /** 晚霞、云带和远处楼群。 */
    private void sky() {
        g.setPaint(new GradientPaint(0, 0, new Color(0x6889bd), 0, 93, new Color(0xffc7a2)));
        g.fillRect(0, 0, 400, 160);
        g.setColor(new Color(0xffefb8));
        g.fillOval(265, 26, 34, 34);
        for (int i = 0; i < 17; i++) {
            int x = random.nextInt(410) - 30, y = 9 + random.nextInt(57);
            for (int j = 0; j < 5; j++) {
                box(x + random.nextInt(22), y - j * 2, 36 - j * 6, 2, 0xffc9ba);
            }
            box(x - 5, y + 2, 56, 1, 0xffe6c6);
        }
        for (int x = 0; x < 400; x += 13) {
            int y = 78 + random.nextInt(18);
            box(x, y, 14, 45, 0x837e99);
            for (int j = 1; j < 12; j += 4) {
                box(x + j, y + 4, 2, 3, 0xffcf8f);
            }
        }
        for (int i = 0; i < 4; i++) {
            int x = 212 + i * 11, y = 23 + (i % 3) * 5;
            shape(0x424761, x, y, x + 3, y + 1, x + 6, y - 1, x + 3, y + 3);
        }
    }

    /**
     * 生成分层树冠。
     * @param x 树干中心
     * @param y 树冠中心
     * @param r 尺寸
     * @param autumn 是否为枫树
     */
    private void tree(int x, int y, int r, boolean autumn) {
        box(x - 3, y, 7, 139 - y, 0x393348);
        shape(0x393348, x, y + 42, x - r, y - 5, x + 2, y + 31, x + r, y, x, y + 52);
        int[] colors = autumn ? new int[]{0x813e50, 0xc35542, 0xf18447, 0xffb955}
                : new int[]{0x163946, 0x245654, 0x478467, 0x91ac64};
        for (int level = 0; level < 4; level++) {
            for (int k = 0; k < 72; k++) {
                int dx = random.nextInt(r * 2) - r, dy = random.nextInt(r) - r / 2;
                if (dx * dx + dy * dy * 3 < r * r) {
                    box(x + dx - 6, y + dy - level * 6, 5 + random.nextInt(13), 4 + random.nextInt(8), colors[level]);
                }
            }
        }
    }

    /**
     * 校门看向钟楼，花园看向长椅和树林。
     * @param gate 是否在校门
     */
    private void courtyard(boolean gate) {
        box(0, 109, 400, 51, 0x819461);
        shape(0xe4aa83, 180, 108, 220, 108, 291, 160, 109, 160);
        for (int i = 0; i < 130; i++) {
            box(random.nextInt(400), 112 + random.nextInt(48), random.nextInt(9) + 1, 1, 0xffca91);
        }
        box(92, 63, 216, 50, 0xb65a49);
        box(87, 60, 226, 5, 0x514057);
        box(92, 65, 216, 3, 0xffc58a);
        for (int y : new int[]{72, 94}) {
            for (int x = 98; x < 307; x += 14) {
                box(x, y, 9, 14, 0x4c3b52);
                box(x + 1, y + 1, 7, 11, random.nextBoolean() ? 0xffdb89 : 0x8195a3);
                box(x + 4, y, 1, 13, 0x6a4b56);
                box(x, y + 4, 9, 1, 0x6a4b56);
                box(x - 1, y + 13, 11, 2, 0xffc18c);
            }
        }
        box(182, 38, 36, 76, 0xd68358);
        box(178, 36, 44, 5, 0xffdc9e);
        shape(0x393956, 175, 36, 200, 8, 225, 36);
        shape(0x626080, 175, 36, 200, 8, 196, 36);
        box(199, 3, 2, 10, 0x38354b);
        g.setColor(new Color(0xffebad));
        g.fillOval(189, 45, 22, 22);
        box(199, 49, 2, 8, 0x543d50);
        box(200, 55, 6, 2, 0x543d50);
        box(180, 77, 40, 37, 0x493547);
        for (int x : new int[]{179, 185, 212, 218}) {
            box(x, 76, 4, 38, 0xffce93);
        }
        shape(0xffe0a4, 171, 78, 200, 64, 229, 78);
        box(194, 93, 12, 21, 0xffcb70);
        box(199, 93, 2, 21, 0x745050);
        for (int i = 0; i < 3; i++) {
            box(173 - i * 4, 113 + 3 * i, 54 + 8 * i, 2, 0x926068);
        }
        for (int x : new int[]{22, 368, 86, 318, 125, 276}) {
            tree(x, x == 125 || x == 276 ? 90 : 64, 36, x % 4 != 0);
        }
        for (int x : new int[]{0, 398}) {
            tree(x, 18, 83, false);
        }
        for (int side : new int[]{0, 1}) {
            int x = side == 0 ? 120 : 260;
            if (gate) {
                for (int k = 0; k < 18; k++) {
                    box(x + (side == 0 ? -k : k) * 8, 96, 3, 50, 0x253243);
                }
                box(side * 268, 103, 132, 4, 0x253243);
                box(side * 268, 127, 132, 4, 0x253243);
                box(x, 83, 21, 64, 0x794458);
                box(x + 3, 84, 15, 60, 0xbc6955);
                box(x - 3, 81, 27, 5, 0xffcf96);
                box(x + 5, 63, 11, 18, 0x343448);
                box(x + 7, 66, 7, 11, 0xffef9c);
                box(x + 3, 62, 15, 3, 0x343448);
            } else {
                box(x - 30, 115, 59, 12, 0x8e4a46);
                box(x - 32, 130, 63, 5, 0xc07b53);
                for (int dx : new int[]{-25, 22}) {
                    box(x + dx, 135, 4, 11, 0x413549);
                }
            }
        }
        for (int k = 0; k < 300; k++) {
            int x = random.nextInt(115);
            box(k % 2 == 0 ? x : 399 - x, 139 + random.nextInt(20), 8, 9,
                    k % 9 == 0 ? 0xffba70 : k % 3 == 0 ? 0x326055 : 0x193e44);
        }
    }

    /**
     * 室内共享窗景与地板，按用途布置书架、显示器或球场。
     * @param room 地点标识
     */
    private void interior(String room) {
        boolean server = room.equals("server") || room.equals("portal");
        int wall = server ? 0x183048 : room.equals("pub") ? 0x883e43 : 0x416470;
        box(0, 0, 400, 12, 0x242b43);
        for (int x = 0; x <= 360; x += 90) {
            box(x, 12, 36, 100, wall);
            box(x + 36, 12, 4, 90, 0x282e45);
            box(x + 61, 12, 3, 90, 0x383a50);
            box(x + 86, 12, 4, 90, 0x282e45);
        }
        box(0, 48, 400, 3, 0x393449);
        box(0, 88, 400, 25, wall);
        box(0, 110, 400, 50, 0xb57860);
        for (int x = -300; x < 700; x += 40) {
            shape(0x85525a, 200 + (x - 200) / 3, 110, x, 160, x + 3, 160);
        }
        for (int y : new int[]{111, 116, 125, 139, 158}) {
            box(0, y, 400, 1, 0x804d4b);
        }
        for (int x : new int[]{60, 195, 330}) {
            box(x, 0, 2, 19, 0x343044);
            box(x - 14, 17, 30, 4, 0xffdd97);
            box(x - 11, 21, 24, 2, 0xfff9d1);
        }
        if (server) {
            box(0, 0, 400, 160, 0x182439);
            for (int x = 0; x < 400; x += 58) {
                box(x, 8, 54, 140, 0x304965);
                for (int y = 15; y < 144; y += 11) {
                    box(x + 3, y, 48, 8, 0x142636);
                    box(x + 6, y + 2, 26, 1, 0x436978);
                    box(x + 41, y + 3, 5, 2, random.nextBoolean() ? 0x5de6bd : 0xffba65);
                }
            }
        }
        if (room.equals("gym")) {
            box(168, 22, 64, 43, 0xfce6bc);
            box(183, 41, 34, 24, 0xc84837);
            box(186, 44, 28, 19, 0xfce6bc);
            box(181, 64, 38, 4, 0xea562f);
            g.setColor(Color.WHITE);
            g.drawOval(94, 122, 212, 30);
            g.setColor(new Color(0xee7733));
            g.fillOval(98, 102, 30, 30);
            box(112, 103, 2, 28, 0x522f38);
            box(99, 116, 28, 2, 0x522f38);
            return;
        }
        if (room.equals("theater")) {
            box(105, 23, 190, 75, 0xffbc86);
            box(108, 26, 184, 69, 0x245056);
            for (int i = 0; i < 9; i++) {
                box(126 + i * 14, 72 - i * 4, 10, 2, 0xbdd9be);
            }
            for (int y = 101; y < 160; y += 21) {
                for (int x = 0; x < 400; x += 45) {
                    box(x, y, 40, 18, 0x7d3944);
                    box(x, y, 40, 3, 0xe99363);
                }
            }
            return;
        }
        if (room.equals("library") || room.equals("archive") || room.equals("pub")) {
            boolean archive = room.equals("archive");
            int[] colors = {0xd15d50, 0x417575, 0xeab06d, 0x706291, 0x9ca86e};
            for (int x : new int[]{0, 82, 240, 322}) {
                box(x, 8, 79, 116, 0x492f40);
                for (int y = 30; y < 120; y += 22) {
                    for (int i = 4; i < 74; i += archive ? 24 : 6) {
                        int h = 11 + random.nextInt(8);
                        box(x + i, y - h, archive ? 21 : 5, h, archive ? 0xc28b60 : colors[random.nextInt(5)]);
                        box(x + i, y - 6, archive ? 14 : 4, 2, 0xffdf9a);
                    }
                    box(x, y, 79, 3, 0xbb714d);
                }
            }
        }
        if (room.equals("dorm")) {
            box(0, 66, 165, 77, 0x603e4d);
            box(4, 84, 160, 43, 0xd9c4a4);
            box(51, 81, 114, 50, 0x388685);
            box(55, 87, 110, 4, 0x82c9ae);
        }
        box(23, 126, 356, 34, 0x493246);
        for (int x = 33; x < 368; x += 68) {
            box(x, 132, 61, 26, 0x684052);
            box(x + 24, 136, 14, 3, 0xd89562);
        }
        box(18, 117, 366, 12, 0xaf6951);
        box(18, 117, 366, 3, 0xffc486);
        if (server || room.equals("lab") || room.equals("office") || room.equals("dorm")) {
            for (int x : room.equals("lab") ? new int[]{50, 154, 258} : new int[]{179}) {
                box(x + 36, 91, 13, 25, 0x243041);
                box(x + 21, 114, 43, 3, 0x243041);
                box(x, 54, 86, 52, 0x141d34);
                box(x + 4, 58, 78, 42, 0x236078);
                for (int i = 0; i < 11; i++) {
                    box(x + 10 + i * 6, 90 - i * 2 - random.nextInt(13), 4, 3, 0x96ffe4);
                }
                box(x + 10, 65, 32, 2, 0x96ffe4);
            }
        } else {
            box(146, 104, 85, 13, 0xb54b3c);
            box(150, 106, 81, 9, 0xffe2b8);
            box(157, 94, 72, 10, 0x509994);
        }
        box(303, 98, 15, 19, 0xffce80);
        box(286, 87, 4, 30, 0x383448);
        box(275, 82, 26, 10, 0xee8754);
        box(277, 92, 22, 2, 0xffed9b);
    }
}
