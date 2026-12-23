package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** 单局游戏的命令表。注册次序同时决定帮助中的显示顺序。 */
final class CommandRegistry {
    /** 创建未注册任何命令的空表。 */
    CommandRegistry() { }

    /** 处理器可绑定当前游戏实例，不能在多局之间共享。 */
    private final Map<String, CommandHandler> handlers = new LinkedHashMap<>();

    /**
     * 绑定一个英文小写命令名。
     * @param name 单词形式的命令名
     * @param handler 对应的处理器
     * @throws IllegalArgumentException 名称非法或已经注册
     * @throws NullPointerException 处理器为空
     */
    void register(String name, CommandHandler handler) {
        if (name == null || !name.matches("[a-z]+")) {
            throw new IllegalArgumentException("Invalid command: " + name);
        }
        if (handlers.putIfAbsent(name, Objects.requireNonNull(handler)) != null) {
            throw new IllegalArgumentException("Duplicate command: " + name);
        }
    }

    /**
     * 列出当前可用的命令。
     * @return 用两个空格分隔的命令名
     */
    String names() {
        return String.join("  ", handlers.keySet());
    }

    /**
     * 按命令名执行，未知输入不会改变游戏状态。
     * @param command 来自界面的命令
     * @return 处理器结果或未知命令提示
     */
    CommandResult dispatch(Command command) {
        CommandHandler handler = handlers.get(command.getCommandWord());
        return handler == null
                ? CommandResult.reply("I don't know what you mean...")
                : handler.handle(command);
    }
}
