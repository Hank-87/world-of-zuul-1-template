package cn.edu.whut.sept.zuul;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Random;

/** 在低分辨率画布上绘制校园，窗口缩放时保留像素边缘。 */
final class CampusArt {
    /** 统一的场景画幅。 */
    private final BufferedImage image = new BufferedImage(400, 256, BufferedImage.TYPE_INT_RGB);
    /** 单幅图的绘图环境。 */
    private final Graphics2D g = image.createGraphics();
    /** 固定种子使树叶与云彩在重绘时保持不变。 */
    private final Random random = new Random(87);

    /**
     * 绘制一个场景。
     * @param room 房间标识
     */
    CampusArt(String room) {
        g.translate(0, 48);
        sky();
        if (room.equals("outside") || room.equals("garden")) {
            courtyard(room.equals("outside"));
            grounds(room.equals("outside"));
        } else {
            interior(room);
            furnish(room);
        }
        g.translate(0, -48);
        details(room);
        g.setPaint(new GradientPaint(0, 184, new Color(17, 19, 43, 0), 0, 256, new Color(17, 19, 43, 150)));
        g.fillRect(0, 184, 400, 72);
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
        g.setPaint(new GradientPaint(0, -48, new Color(0x484279), 0, 93, new Color(0xffc7a2)));
        g.fillRect(0, -48, 400, 256);
        g.setColor(new Color(0xffefb8));
        g.fillOval(265, 26, 34, 34);
        for (int i = 0; i < 17; i++) {
            int x = random.nextInt(410) - 30, y = -29 + random.nextInt(95);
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
        box(0, -48, 400, 60, 0x242b43);
        for (int x = 0; x <= 360; x += 90) {
            box(x, 12, 36, 100, wall);
            box(x + 36, 12, 4, 90, 0x282e45);
            box(x + 61, 12, 3, 90, 0x383a50);
            box(x + 86, 12, 4, 90, 0x282e45);
        }
        box(0, 48, 400, 3, 0x393449);
        box(0, 88, 400, 25, wall);
        box(0, 110, 400, 98, 0xb57860);
        for (int x = -300; x < 700; x += 40) {
            shape(0x85525a, 200 + (x - 200) / 3, 110, x, 208, x + 3, 208);
        }
        for (int y : new int[]{111, 116, 125, 139, 158, 183}) {
            box(0, y, 400, 1, 0x804d4b);
        }
        for (int x : new int[]{60, 195, 330}) {
            box(x, 0, 2, 19, 0x343044);
            box(x - 14, 17, 30, 4, 0xffdd97);
            box(x - 11, 21, 24, 2, 0xfff9d1);
        }
        if (server) {
            box(0, -48, 400, 256, 0x182439);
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
        if (room.equals("library") || room.equals("archive")) {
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
        box(23, 126, 356, 82, 0x493246);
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

    /**
     * 为灯光绘制半透明的光晕。
     * @param x 光心横坐标
     * @param y 光心纵坐标
     * @param radius 半径
     * @param rgb 光色
     */
    private void glow(int x, int y, int radius, int rgb) {
        g.setPaint(new RadialGradientPaint(x, y, radius, new float[]{0, 1},
                new Color[]{new Color(rgb | 0x99000000, true), new Color(rgb, true)}));
        g.fillRect(x - radius, y - radius, 2 * radius, 2 * radius);
    }

    /**
     * 校门的岗亭和花园的水池共用近景石板路。
     * @param gate 是否在校门
     */
    private void grounds(boolean gate) {
        for (int y = 160; y < 208; y += 12) {
            for (int x = -(y % 24) * 2; x < 400; x += 48) {
                box(x, y, 47, 11, random.nextBoolean() ? 0xae7770 : 0xbb8171);
                box(x, y, 47, 1, 0xf5b48c);
            }
        }
        for (int i = 0; i < 145; i++) {
            int x = random.nextInt(400), y = 155 + random.nextInt(53);
            box(x, y, 2 + random.nextInt(5), 1, i % 3 == 0 ? 0xffcb69 : 0x804153);
        }
        if (gate) {
            box(302, 73, 76, 88, 0x33324d);
            box(305, 76, 70, 46, 0x8c5150);
            for (int x = 309; x < 373; x += 21) {
                box(x, 79, 17, 39, 0xffb965);
                box(x, 79, 17, 7, 0xd6774c);
                box(x, 96, 17, 2, 0x573950);
            }
            box(297, 66, 86, 10, 0x232b45);
            box(295, 66, 90, 2, 0xf6ae60);
            for (int y = 126; y < 160; y += 6) box(305, y, 70, 4, 0x754351);
            glow(338, 101, 58, 0xffb24a);
            for (int x : new int[]{130, 270}) glow(x, 70, 33, 0xffbd53);
        } else {
            for (int x : new int[]{60, 332}) tree(x, 54, 76, true);
            g.translate(0, -34);
            for (int i = 0; i < 4; i++) {
                g.setColor(new Color(new int[]{0x31364b, 0xe9bb8d, 0x347581, 0x74c6ad}[i]));
                g.fillOval(124 + i * 5, 136 - i * 2, 152 - i * 10, 40 - i * 3);
            }
            for (int i = 0; i < 34; i++) box(149 + random.nextInt(94), 138 + random.nextInt(14), 6, 1, 0xffecb4);
            box(193, 108, 14, 37, 0xeabe8f);
            box(177, 105, 46, 7, 0x905c66);
            for (int i = -24; i <= 24; i++) box(200 + i, 63 + i * i / 13, 2, 3, 0xb9fffa);
            glow(200, 103, 43, 0x9af6f0);
            g.translate(0, 34);
        }
        glow(282, 43, 80, 0xffb867);
    }

    /**
     * 为每个室内地点绘制独有的设备和照明。
     * @param room 地点标识
     */
    private void furnish(String room) {
        for (int y = -46; y < 0; y += 8) box(0, y, 400, 2, 0x343650);
        for (int x : new int[]{60, 195, 330}) {
            box(x, -48, 2, 65, 0x151f36);
            if (!room.equals("server") && !room.equals("portal")) {
                shape(0x21263b, x-19, 17, x-6, 6, x+7, 6, x+19, 17);
                glow(x, 21, 48, 0xffb054);
            }
        }
        switch (room) {
            case "portal" -> {
                box(0, -48, 400, 256, 0x171731);
                for (int r = 95; r > 4; r -= 4) {
                    g.setColor(new Color(102 + r, 65, 227));
                    g.drawArc(200-r, 80-r, 2*r, 2*r, r*7, 268);
                }
                for (int i = 0; i < 170; i++) box(random.nextInt(400), random.nextInt(256)-48, 2, 2, 0xb798ff);
                glow(200, 80, 92, 0xf3bbff);
            }
            case "server" -> {
                for (int x = 4; x < 400; x += 58) {
                    box(x, -11, 44, 12, 0x3a536a);
                    box(x+4, -6, 22, 1, 0xa5ffff);
                    glow(x+41, 65, 47, 0x3e96bf);
                }
                glow(220, 78, 68, 0x44cde9);
            }
            case "office" -> {
                box(27, 24, 112, 78, 0x603b43);
                box(31, 28, 104, 70, 0xc48759);
                for (int x = 37; x < 116; x += 33) {
                    box(x, 37, 26, 40, 0xfbe3b0);
                    for (int i = 44; i < 70; i += 5) box(x+3, i, 17, 1, 0xb79070);
                    box(x+10, 35, 4, 4, 0xb6344d);
                }
                box(307, 27, 61, 90, 0x24344a);
                box(312, 32, 51, 85, 0x507189);
                box(320, 42, 35, 17, 0x253447);
                box(318, 80, 11, 3, 0xeac489);
            }
            case "archive" -> {
                box(163, 10, 74, 107, 0x242539);
                for (int y = 14; y < 117; y += 25) {
                    box(166, y, 68, 22, 0x637077);
                    box(187, y+5, 26, 6, 0xf8dea1);
                    box(191, y+14, 18, 3, 0x303648);
                }
                glow(199, 60, 55, 0xe89e59);
            }
            case "dorm" -> {
                for (int y : new int[]{48, 98}) {
                    box(0, y, 144, 19, 0x47a19b);
                    box(3, y-4, 39, 17, 0xffdfaf);
                    box(0, y+14, 144, 6, 0x482e44);
                    for (int x = 45; x < 144; x += 7) box(x, y, 2, 14, 0x75d7bd);
                }
                for (int x : new int[]{6, 118, 140}) box(x, 31, 4, 94, 0x643d45);
                for (int y = 48; y < 124; y += 11) box(118, y, 24, 2, 0xf1b279);
            }
            case "pub" -> {
                for (int y : new int[]{60, 107}) {
                    for (int x = 12; x < 400; x += 19) {
                        int color = new int[]{0x8eb478, 0xdf7846, 0x469a95}[random.nextInt(3)];
                        box(x+3, y-31, 5, 14, color);
                        box(x, y-21, 11, 21, color);
                        box(x+1, y-16, 9, 10, 0xffdc96);
                    }
                    box(0, y, 400, 5, 0x492e44);
                }
                for (int x = 55; x < 400; x += 98) {
                    box(x, 162, 8, 46, 0x221f36);
                    box(x-20, 153, 48, 11, 0xb5454d);
                    box(x-20, 153, 48, 2, 0xf4a45f);
                }
            }
            case "gym" -> {
                for (int x = 182; x < 220; x += 6) {
                    g.setColor(new Color(0xffe9b6));
                    g.drawLine(x, 68, 200+(x-200)/2, 88);
                }
                for (int x : new int[]{47, 303}) {
                    box(x, 29, 48, 62, 0xb83942);
                    shape(0xb83942, x,91,x+48,91,x+24,108);
                    shape(0xffbd59,x+24,40,x+40,65,x+24,83,x+8,65);
                }
            }
            case "theater" -> {
                for (int y = 160; y < 208; y += 24) {
                    for (int x = 0; x < 400; x += 55) {
                        box(x, y, 51, 23, 0x45283b);
                        box(x, y, 51, 3, 0xa75852);
                    }
                }
                box(174, -19, 52, 18, 0xa6b7ba);
                box(193, -15, 14, 12, 0x162039);
                glow(200, -9, 35, 0xecffff);
            }
            case "library" -> {
                for (int x : new int[]{138, 158}) box(x, 19, 3, 100, 0xd48b52);
                for (int y = 24; y < 118; y += 12) box(138, y, 22, 3, 0xe6ac68);
                glow(200, 57, 50, 0xffb565);
            }
            case "lab" -> {
                for (int x : new int[]{92, 196, 300}) {
                    glow(x, 76, 49, 0x63d9e2);
                    for (int i = 0; i < 8; i++) box(x-34+i*9, 126, 7, 2, 0xc1ccbb);
                }
            }
            default -> throw new IllegalArgumentException(room);
        }
    }

    /**
     * 近景陈设使用整幅画布坐标，避开下方拾取区。
     * @param room 地点
     */
    private void details(String room) {
        int ink = 0x202139, brass = 0xf9bc65, paper = 0xffe9b7;
        switch (room) {
            case "outside" -> {
                // 停车架和两辆自行车。
                for (int x = 8; x < 112; x += 15) {
                    box(x,170,3,27,0x596178);
                    box(x,170,2,22,0xa7adb5);
                }
                for (int x : new int[]{18,71}) {
                    for (int dx : new int[]{0,32}) {
                        g.setColor(new Color(ink));
                        g.fillOval(x+dx-11,177,23,23);
                        g.setColor(new Color(0x819799));
                        g.fillOval(x+dx-9,179,19,19);
                        g.setColor(new Color(0x354156));
                        g.fillOval(x+dx-8,180,17,17);
                        g.setColor(new Color(paper));
                        g.drawLine(x+dx,181,x+dx,195);
                        g.drawLine(x+dx-7,188,x+dx+7,188);
                    }
                    g.setColor(new Color(x == 18 ? brass : 0xef7854));
                    g.drawPolyline(new int[]{x,x+16,x+24,x+10,x,x+16,x+8},
                            new int[]{188,188,174,174,188,188,170},7);
                    g.drawLine(x+24,166,x+32,188);
                    box(x+3,168,11,3,ink);
                    box(x+21,165,11,2,ink);
                }
                box(13,125,86,33,ink);
                box(16,128,80,27,0x508171);
                for (int x=21;x<=78;x+=19) {
                    box(x,132,14,19,paper);
                    box(x+1,134,11,3,x%2==0 ? 0xb84d48 : 0x438198);
                    for (int y=140;y<149;y+=3) box(x+2,y,9,1,0xa5897a);
                }
            }
            case "garden" -> {
                for (int i=0;i<92;i++) {
                    int x=random.nextInt(100)+(i%2)*300, y=172+random.nextInt(28);
                    box(x,y,1,10,0x69905d);
                    box(x-2,y,5,3,i%3==0 ? paper : i%3==1 ? 0xff9d84 : 0xbf8ede);
                    box(x,y+1,1,1,brass);
                }
                box(280,144,4,49,ink);
                box(260,136,44,26,ink);
                box(262,138,40,22,0x588682);
                box(267,142,30,12,0x18364b);
                for (int x=270;x<295;x+=5) box(x,145,2,5,0x89fbd5);
            }
            case "lab" -> {
                for (int x : new int[]{15,109,348}) {
                    box(x,139,35,26,ink);
                    box(x+2,141,31,21,0xc5c6b0);
                    box(x+4,143,20,12,0x204759);
                    for (int i=0;i<18;i++) box(x+5+i,149+(int)(3*Math.sin(i)),1,2,0x64ebbe);
                    for (int i=0;i<3;i++) box(x+26,144+5*i,4,3,i==0 ? 0xf57147 : ink);
                    box(x+7,158,14,2,0x86635f);
                }
                for (int x : new int[]{84,239,313}) {
                    box(x,161,27,5,paper);
                    box(x+3,162,16,1,0x996751);
                    box(x+4,164,19,1,0x996751);
                }
            }
            case "theater" -> {
                g.setColor(new Color(paper));
                g.drawLine(120,132,280,132);
                g.drawLine(120,132,120,84);
                for (int x=129;x<271;x+=10) box(x,130,1,5,paper);
                box(248,85,30,3,0xf6c571);
                box(248,92,18,2,0xbdd9be);
                shape(0x553346,61,138,109,138,98,181,71,181);
                box(56,135,58,6,0xce7455);
                box(72,117,2,18,ink);
                box(70,115,7,4,ink);
            }
            case "office" -> {
                box(161,126,39,39,ink);
                for (int i=0;i<4;i++) {
                    int x=163+i*9;
                    box(x,128,7,36,i%2==0 ? 0xb65343 : 0x458482);
                    box(x+1,133,5,15,paper);
                    box(x+2,156,3,3,ink);
                }
                box(336,114,21,30,ink);
                box(338,116,17,26,0x405969);
                box(340,126,13,3,ink);
            }
            case "library" -> {
                for (int x : new int[]{175,242}) {
                    box(x,143,4,21,brass);
                    box(x-7,162,18,3,ink);
                    shape(0x13746a,x-17,146,x-10,134,x+14,134,x+21,146);
                    box(x-16,146,36,2,paper);
                    glow(x+2,149,20,0xffca67);
                }
                shape(0xffdfa6,189,153,210,157,231,153,236,165,210,168,184,165);
                box(209,157,2,10,0xb37859);
                for (int y=157;y<165;y+=3) {
                    box(191,y,15,1,0x986656);
                    box(214,y,13,1,0x986656);
                }
            }
            case "archive" -> {
                for (int x : new int[]{7,93,250,330}) {
                    box(x,140,47,25,0x603d38);
                    box(x+1,141,45,21,0xb3744c);
                    box(x+19,141,8,22,0xd29f62);
                    box(x-2,138,51,5,0xd8955b);
                    box(x+5,149,13,7,paper);
                    box(x+6,151,9,1,ink);
                }
            }
            case "dorm" -> {
                box(283,76,56,45,paper);
                box(285,78,52,41,0x5d5897);
                g.setColor(new Color(brass));
                g.fillOval(310,83,17,17);
                shape(0x344f6c,285,119,302,91,319,119);
                shape(0x203642,297,119,321,99,337,119);
                for (int x : new int[]{144,153,162}) {
                    box(x,137,8,28,0x883a49);
                    box(x,143,8,3,paper);
                }
                box(353,143,19,22,0x1f7478);
                box(350,141,25,6,brass);
                box(355,151,4,11,0x71d3ac);
            }
            case "pub" -> {
                box(137,31,126,44,ink);
                box(140,34,120,38,0x57344e);
                box(142,36,116,34,ink);
                glow(200,57,63,0xe24868);
                for (int x=31;x<375;x+=52) {
                    box(x,149,12,15,0xdab68a);
                    box(x+2,152,8,9,0xb46741);
                    box(x,148,12,4,paper);
                }
            }
            case "gym" -> {
                box(145,7,110,44,ink);
                box(148,10,104,38,0x3b4759);
                box(150,12,100,34,ink);
                for (int x : new int[]{8,298}) {
                    for (int dx : new int[]{6,81}) box(x+dx,173,5,21,ink);
                    box(x,169,93,8,0xab5446);
                    box(x,169,93,2,brass);
                    box(x+11,154,4,15,0xb4dddd);
                    box(x+10,153,6,3,0x367199);
                }
                box(199,159,2,49,paper);
            }
            case "server" -> {
                for (int i=0;i<5;i++) {
                    g.setColor(new Color(i%2==0 ? 0x3d8fad : 0xb86453));
                    g.drawArc(8+i*12,-61,200+22*i,85+i*6,180,180);
                    g.drawArc(275+i*9,-35,94,61+i*4,180,180);
                }
                for (int x : new int[]{30,370}) {
                    g.setColor(new Color(ink));
                    g.fillOval(x-20,99,41,41);
                    g.setColor(new Color(0x61869c));
                    g.drawOval(x-18,101,36,36);
                    for (int i=0;i<5;i++) g.fillArc(x-15,104,30,30,i*72,39);
                    box(x-3,116,7,7,ink);
                }
            }
            case "portal" -> {
                for (int x : new int[]{15,341}) {
                    box(x,64,44,132,0x30244f);
                    for (int y=72;y<190;y+=13) {
                        box(x+5,y,34,7,0x130f34);
                        box(x+8,y+2,17,2,0x996bea);
                    }
                    glow(x+21,128,36,0x8059f7);
                }
            }
            default -> throw new IllegalArgumentException(room);
        }
    }
}
