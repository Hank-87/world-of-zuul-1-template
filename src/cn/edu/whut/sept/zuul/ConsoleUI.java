package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.util.Scanner;

/** 控制台适配器，负责提示符、行输入和结果展示。 */
final class ConsoleUI {
    /** 一次会话对应一局游戏。 */
    private Game game;
    /** 上次成功读取或保存的状态。 */
    private GameSnapshot checkpoint;
    /** 与桌面窗口共用的存档。 */
    private final SaveStore store;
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
        this(game, input, output, SaveStore.local());
    }

    /**
     * 在指定存档库中运行控制台。
     * @param game 当前游戏
     * @param input 输入源
     * @param output 输出目标
     * @param store 存档库
     */
    ConsoleUI(Game game, Scanner input, PrintStream output, SaveStore store) {
        this.game = game;
        this.store = store;
        checkpoint = game.snapshot();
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
            Command command = Parser.parse(input.nextLine());
            String word = command.getCommandWord();
            if ("save".equals(word) || "load".equals(word)) {
                storage(command);
                continue;
            }
            CommandResult result = game.execute(command);
            if (result.quit() && System.console() != null && !game.snapshot().equals(checkpoint)
                    && !confirm("Quit without saving?")) {
                continue;
            }
            output.println(result.message());
            if (result.quit()) {
                break;
            }
        }
    }

    /**
     * 仅明确输入 y 时允许覆盖。
     * @param question 操作说明
     * @return 是否继续
     */
    private boolean confirm(String question) {
        output.print(question + " [y/N] ");
        if (input.hasNextLine() && "y".equalsIgnoreCase(input.nextLine().strip())) {
            return true;
        }
        output.println("Cancelled.");
        return false;
    }

    /**
     * 存取属于会话操作，读档成功前不更换当前游戏。
     * @param command 存取命令
     */
    private void storage(Command command) {
        if (!command.hasSecondWord() || !command.getSecondWord().matches("[123]")) {
            output.println("Usage: save 1|2|3 or load 1|2|3");
            return;
        }
        int slot = Integer.parseInt(command.getSecondWord());
        try {
            boolean exists = store.slots().containsKey(slot);
            if ("save".equals(command.getCommandWord())) {
                if (exists && !confirm("Overwrite slot " + slot + "?")) {
                    return;
                }
                GameSnapshot state = game.snapshot();
                store.save(slot, state);
                checkpoint = state;
                output.println("Saved slot " + slot);
            } else if (!exists) {
                output.println("Empty slot.");
            } else if (game.snapshot().equals(checkpoint) || confirm("Discard current progress?")) {
                game = store.load(slot);
                checkpoint = game.snapshot();
                output.println("Loaded slot " + slot + "\n" + game.locationDescription());
            }
        } catch (java.sql.SQLException ex) {
            output.println("Storage unavailable: " + ex.getMessage());
        }
    }
}
