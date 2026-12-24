package cn.edu.whut.sept.zuul;

/** 命令行游戏入口。 */
public class Main {
    /** 入口类仅提供静态启动方法。 */
    private Main() { }

    /**
     * 启动一局校园探险。
     * @param args 可选的玩家姓名
     */
    public static void main(String[] args) {
        Game game = new Game(String.join(" ", args));
        game.play();
    }
}
