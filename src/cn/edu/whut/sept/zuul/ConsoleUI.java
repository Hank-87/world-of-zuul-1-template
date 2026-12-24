package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.Scanner;

/** 控制台适配器，负责提示符、行输入和结果展示。 */
final class ConsoleUI {
    /** 一次会话对应一局游戏。 */
    private final Game game;
    /** 输入流由调用者管理。 */
    private final Scanner input;
    /** 展示命令反馈的输出流。 */
    private final PrintStream output;

    /**
     * 绑定游戏和输入输出，便于在测试中重放一段会话。
     * @param game 当前游戏
     * @param input 逐行输入
     * @param output 反馈输出
     */
    ConsoleUI(Game game, Scanner input, PrintStream output) {
        this.game = game;
        this.input = input;
        this.output = output;
    }

    /** 在玩家退出或输入流结束时终止，不关闭调用者的流。 */
    void run() {
        output.println();
        output.println("Welcome to the World of Zuul!");
        output.println("The campus is quiet. A light is still on in the lab to the south.");
        output.println("Type 'task' for your next command, 'map' for directions or 'help' for examples.");
        output.println();
        output.println(game.locationDescription());
        while (true) {
            output.print("> ");
            output.flush();
            if (!input.hasNextLine()) {
                break;
            }
            CommandResult result = game.execute(Parser.parse(input.nextLine()));
            output.println(result.message());
            if (result.quit()) {
                break;
            }
        }
    }
}
