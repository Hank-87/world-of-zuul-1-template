package cn.edu.whut.sept.zuul;

import java.util.Arrays;
import javax.swing.SwingUtilities;

/** 两种界面共用同一个游戏引擎。 */
public final class Main {
    /** 入口类不持有游戏状态。 */
    private Main() { }

    /**
     * 无参数时保留原有命令行启动方式。
     * @param args --gui、--auto 或 --cli，命令行可附加玩家姓名
     */
    public static void main(String[] args) {
        String flag = args.length == 0 ? "" : args[0];
        boolean desktop = flag.equals("--gui");
        if (flag.equals("--auto")) {
            try {
                desktop = !"cli".equals(SaveStore.local().setting("mode", null));
            } catch (java.sql.SQLException ex) {
                desktop = true;
            }
        }
        if (desktop) {
            SwingUtilities.invokeLater(() -> new SwingUI(SaveStore.local()).show());
            return;
        }
        String[] name = flag.equals("--cli") || flag.equals("--auto")
                ? Arrays.copyOfRange(args, 1, args.length) : args;
        new Game(String.join(" ", name)).play();
    }
}
