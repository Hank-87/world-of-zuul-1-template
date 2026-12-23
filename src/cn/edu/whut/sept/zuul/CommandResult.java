package cn.edu.whut.sept.zuul;

/**
 * 一条命令产生的反馈，由调用界面负责展示。
 * @param message 显示给玩家的文本
 * @param quit 是否结束本局
 */
public record CommandResult(String message, boolean quit) {
    /**
     * 构造继续游戏的结果。
     * @param message 操作反馈
     * @return 不请求退出的结果
     */
    static CommandResult reply(String message) {
        return new CommandResult(message, false);
    }
}
