package cn.edu.whut.sept.zuul;

/** 命令行游戏入口。 */
public class Main {
    /** 入口类仅提供静态启动方法。 */
    private Main() { }

    /**
     * 启动一局校园探险。
     * @param args 启动参数，当前忽略
     */
    public static void main(String[] args) {
        Game game = new Game();
        game.play();
    }
}
