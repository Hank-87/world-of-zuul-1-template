package cn.edu.whut.sept.zuul;

import java.awt.Color;
import java.awt.Graphics2D;

/** 场景人物和对话头像共用像素造型。 */
final class Portrait {
    /** 静态绘图工具。 */
    private Portrait() { }

    /**
     * 将角色绘制在 16 × 23 的像素网格中。
     * @param graphics 画布
     * @param id 角色标识
     * @param x 左
     * @param y 上
     * @param size 单个像素的边长
     */
    static void draw(Graphics2D graphics, String id, int x, int y, int size) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.scale(size, size);
        boolean guard = id.equals("guard");
        boolean professor = id.equals("professor");
        int hair = professor ? 0xd9cdc1 : guard ? 0x25354a : 0x783f39;
        int coat = professor ? 0xfff2d6 : guard ? 0x406481 : 0x389288;
        int[] palette = {0x1d2438, hair, 0xffce97, 0xd68b65, coat, 0xfab949, 0xe6f4ea, 0x42475d};
        String[] rows = {
            "     000000     ",
            "   0011111100   ",
            "  011111111110  ",
            " 01111111111110 ",
            " 01111222211110 ",
            " 01122222222110 ",
            " 01220222202210 ",
            " 03220222202230 ",
            " 03222233222230 ",
            "  032222222230  ",
            "   0322002230   ",
            "    00333300    ",
            "   0440660440   ",
            "  044406604440  ",
            "  044445544540  ",
            "  040445544040  ",
            "  030444444030  ",
            "  030000000030  ",
            "   0777007770   ",
            "   0777007770   ",
            "   0777007770   ",
            "  00000  00000  ",
            "  00000  00000  "
        };
        for (int row=0; row<rows.length; row++) {
            for (int col=0; col<16; col++) {
                char pixel = rows[row].charAt(col);
                if (pixel == ' ') continue;
                g.setColor(new Color(palette[pixel-'0']));
                g.fillRect(col,row,1,1);
            }
        }
        if (guard) {
            g.setColor(new Color(coat));
            g.fillRect(1,1,14,3);
            g.setColor(new Color(palette[0]));
            g.fillRect(1,4,14,1);
            g.setColor(new Color(palette[5]));
            g.fillRect(7,2,2,2);
        } else if (professor) {
            g.setColor(new Color(palette[0]));
            g.drawRect(3,5,4,3);
            g.drawRect(8,5,4,3);
            g.setColor(new Color(hair));
            g.fillRect(6,9,4,1);
        } else {
            g.setColor(new Color(hair));
            g.fillRect(1,9,2,6);
            g.fillRect(13,9,2,6);
            g.setColor(new Color(palette[5]));
            g.fillRect(11,2,2,2);
        }
        g.dispose();
    }
}
