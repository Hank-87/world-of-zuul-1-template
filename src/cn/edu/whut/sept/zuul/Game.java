package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/**
 * 管理一局校园探险的当前位置与命令处理器。
 * @author Michael Kölling and David J. Barnes
 */
public final class Game {
    /** 每个处理器绑定当前游戏，帮助按注册顺序列出命令。 */
    private final CommandRegistry commands = new CommandRegistry();
    /** 位置与路径由玩家统一管理。 */
    private final Player player;

    /** 建立校园地图并注册原版命令。 */
    public Game() {
        this("Player");
    }

    /**
     * 从校门开始一局游戏。
     * @param name 玩家姓名
     */
    public Game(String name) {
        player = new Player(name, createRooms());
        commands.register("go", this::goRoom);
        commands.register("quit", this::quit);
        commands.register("help", this::help);
        commands.register("look", c -> CommandResult.reply(
                c.hasSecondWord() ? "Usage: look" : locationDescription()));
        commands.register("take", c -> itemAction(c, player::take));
        commands.register("drop", c -> itemAction(c, player::drop));
        commands.register("items", c -> CommandResult.reply(
                c.hasSecondWord() ? "Usage: items" : player.items()));
        commands.register("back", this::back);
        commands.register("status", c -> CommandResult.reply(
                c.hasSecondWord() ? "Usage: status" : player.status()));
    }

    /**
     * 连接地图中的单向出口。
     * @return 校门，即游戏起点
     */
    private Room createRooms() {
        Room outside = new Room("outside the main entrance of the university");
        Room theater = new Room("in a lecture theater");
        Room pub = new Room("in the campus pub");
        Room lab = new Room("in a computing lab");
        Room office = new Room("in the computing admin office");

        lab.floor().add(new Item("camera", "A camera with an empty memory card.", 6));
        lab.floor().add(new Item("tripod", "A folding steel tripod.", 6));
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);
        theater.setExit("west", outside);
        pub.setExit("east", outside);
        lab.setExit("north", outside);
        lab.setExit("east", office);
        office.setExit("west", lab);
        return outside;
    }

    /** 使用标准输入和输出启动命令行界面。 */
    public void play() {
        new ConsoleUI(this, new Scanner(System.in), System.out).run();
    }

    /**
     * 取得当前地点的完整描述。
     * @return 房间及其出口
     */
    public String locationDescription() {
        return player.room().getLongDescription();
    }

    /**
     * 执行一次命令，调用方决定如何展示反馈。
     * @param command 已经分词的命令
     * @return 本次操作的文本及退出标志
     */
    public CommandResult execute(Command command) {
        return commands.dispatch(command);
    }

    /**
     * 生成帮助文本。
     * @param command 不带参数的帮助命令
     * @return 可用命令或用法提示
     */
    private CommandResult help(Command command) {
        if (command.hasSecondWord()) {
            return CommandResult.reply("Usage: help");
        }
        return CommandResult.reply("You are lost. You are alone. You wander\n"
                + "around at the university.\n\nYour command words are:\n" + commands.names());
    }

    /**
     * 沿指定方向移动。
     * @param command 参数为出口方向的命令
     * @return 新地点描述或无法移动的原因
     */
    private CommandResult goRoom(Command command) {
        if (!command.hasSecondWord()) {
            return CommandResult.reply("Go where?");
        }
        String direction = command.getSecondWord();
        if (direction.matches(".*\\s.*")) {
            return CommandResult.reply("Usage: go <direction>");
        }
        Room nextRoom = player.room().getExit(direction);
        if (nextRoom == null) {
            return CommandResult.reply("There is no door!");
        }
        player.moveTo(nextRoom);
        return CommandResult.reply(locationDescription());
    }

    /**
     * 判断是否可以结束本局。
     * @param command 退出请求
     * @return 仅无参数时请求退出
     */
    private CommandResult quit(Command command) {
        return command.hasSecondWord()
                ? CommandResult.reply("Quit what?")
                : new CommandResult("Thank you for playing.  Good bye.", true);
    }

    /**
     * 回到上一次成功移动前的位置。
     * @param command 不带参数的返回命令
     * @return 到达地点或历史为空的提示
     */
    private CommandResult back(Command command) {
        if (command.hasSecondWord()) {
            return CommandResult.reply("Usage: back");
        }
        return CommandResult.reply(player.back() ? locationDescription() : "No previous room.");
    }

    /**
     * 物品命令只接受一个标识。
     * @param command 输入命令
     * @param action 通过校验后执行的操作
     * @return 用法提示或操作结果
     */
    private CommandResult itemAction(Command command, java.util.function.Function<String, String> action) {
        String id = command.getSecondWord();
        if (id == null || !id.matches("[a-z]+")) {
            return CommandResult.reply("Usage: " + command.getCommandWord() + " <item>");
        }
        return CommandResult.reply(action.apply(id));
    }
}
