package cn.edu.whut.sept.zuul;

/** 执行一种校园探险命令。 */
@FunctionalInterface
interface CommandHandler {
    /**
     * 校验参数并执行操作。
     * @param command 已按名称匹配的命令
     * @return 交给界面显示的执行结果
     */
    CommandResult handle(Command command);
}
