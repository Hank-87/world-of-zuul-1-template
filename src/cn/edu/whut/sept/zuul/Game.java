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
    /** 本局校园地图。 */
    private final Campus campus;
    /** 每局独立的实验数据调查。 */
    private final Quest quest = new Quest();

    /** 使用默认姓名开始游戏。 */
    public Game() {
        this("Player");
    }

    /**
     * 从校门开始一局游戏。
     * @param name 玩家姓名
     */
    public Game(String name) {
        this(name, new java.util.Random()::nextInt);
    }

    /**
     * 使用指定随机源建立可复现的游戏。
     * @param name 玩家姓名
     * @param choose 生成候选位置的下标
     */
    Game(String name, java.util.function.IntUnaryOperator choose) {
        campus = new Campus(choose);
        player = new Player(name, campus.room("outside"), campus.size());
        commands.register("go", this::goRoom);
        commands.register("quit", this::quit);
        commands.register("help", this::help);
        commands.register("look", c -> CommandResult.reply(
                c.hasSecondWord() ? "Usage: look" : locationDescription()));
        commands.register("map", c -> CommandResult.reply(
                c.hasSecondWord() ? "Usage: map" : campus.map(player)));
        commands.register("use", c -> itemAction(c, id -> switch (id) {
            case "card" -> campus.unlock(player);
            case "toolkit" -> campus.repair(player);
            case "usb" -> quest.restore(player, campus);
            default -> "Usage: use card | use toolkit | use usb";
        }));
        commands.register("eat", c -> itemAction(c, player::eat));
        commands.register("take", c -> itemAction(c, player::take));
        commands.register("drop", c -> itemAction(c, player::drop));
        commands.register("items", c -> CommandResult.reply(
                c.hasSecondWord() ? "Usage: items" : player.items()));
        commands.register("task", c -> CommandResult.reply(
                c.hasSecondWord() ? "Usage: task" : quest.hint(player, campus)));
        commands.register("open", c -> CommandResult.reply(campus.openCabinet(player, c.getSecondWord())));
        commands.register("talk", this::talk);
        commands.register("back", this::back);
        commands.register("status", c -> CommandResult.reply(
                c.hasSecondWord() ? "Usage: status" : player.status() + campus.achievements()));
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
        Npc npc = Npc.at(campus, player.room());
        String clue = switch (campus.id(player.room())) {
            case "garden" -> "\nSprinkler clock: the minute reading froze at seven times six.";
            case "theater" -> "\nProjector clock: the hour was six in the evening.";
            case "archive" -> campus.holds("usb") ? "\nCabinet: enter the outage time with open HHMM." : "";
            default -> "";
        };
        return player.room().getLongDescription() + clue + (npc == null ? "" : "\nTalk: talk " + npc.id);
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
        return CommandResult.reply("Your command words are:\n" + commands.names()
                + "\nSave or resume: save 1 or load 1 (slots 1-3)."
                + "\nMove: go north, go east, go south, go west. Type back to retrace a step."
                + "\nTry: look, take camera, items, drop camera or drop all."
                + "\nUse: eat cookie to raise your limit, use card in the office, use toolkit with cable and fuse in the server room."
                + "\nTalk: talk guard at the gate, talk professor in the lab or talk librarian in the library."
                + "\nArchive: open HHMM with the outage time. Check: task for clues, map for routes, status for your load and progress.");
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
        if (campus.locked(nextRoom)) {
            return CommandResult.reply("The server room is locked. Use the card in the office.");
        }
        boolean explored = player.exploredAll();
        boolean portal = nextRoom == campus.room("portal");
        if (portal) {
            player.visit(nextRoom);
            nextRoom = campus.landing();
        }
        player.moveTo(nextRoom);
        String message = portal ? "The anomalous lab teleports you!\n" : "";
        String badge = !explored && player.exploredAll() ? "\nUnlocked: Campus Guide" : "";
        return CommandResult.reply(message + locationDescription() + badge);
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

    /**
     * 先核对人物与地点，防止远程触发剧情。
     * @param command 对话命令
     * @return 在场角色的回答或用法
     */
    private CommandResult talk(Command command) {
        if (!command.hasSecondWord() || !command.getSecondWord().matches("[a-z]+")) {
            return CommandResult.reply("Usage: talk <person>");
        }
        Npc npc = Npc.at(campus, player.room());
        if (npc == null || !npc.id.equals(command.getSecondWord())) {
            return CommandResult.reply("That person is not here. Try look.");
        }
        boolean closing = npc == Npc.PROFESSOR && quest.stage() == Quest.Stage.RESTORED;
        String response = npc == Npc.GUARD ? campus.guard(player) : quest.talk(npc, player);
        return CommandResult.reply(closing ? response + campus.achievements() : response);
    }

    /**
     * 读取当前进度。
     * @return 本局快照
     */
    GameSnapshot snapshot() {
        return player.snapshot(campus, quest.stage());
    }

    /**
     * 验证并还原存档，不修改原来的游戏。
     * @param saved 待恢复的快照
     * @return 独立游戏实例
     */
    static Game restore(GameSnapshot saved) {
        Game copy = new Game(saved.name());
        copy.player.resume(saved, copy.campus);
        copy.quest.resume(saved.stage());
        return copy;
    }

    /**
     * 查询本局地图，供桌面端绘制实际出口。
     * @return 当前校园
     */
    Campus world() {
        return campus;
    }

    /**
     * 获取可见物品。
     * @param bag 是否查看背包
     * @return 只读清单
     */
    java.util.List<Item> visibleItems(boolean bag) {
        return bag ? player.contents() : player.room().floor().contents();
    }
}
