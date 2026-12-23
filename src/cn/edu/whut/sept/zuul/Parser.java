package cn.edu.whut.sept.zuul;

/** 将控制台文本拆成命令和参数。命令名是否有效由注册表统一判断。 */
public final class Parser {
    /** 分词不依赖游戏状态。 */
    private Parser() { }

    /**
     * 解析一行输入，保留第一个词之后的全部参数以免误执行多余输入。
     * @param line 一行命令文本
     * @return 空行产生命令名为空的对象
     */
    public static Command parse(String line) {
        String input = line.strip();
        if (input.isEmpty()) {
            return new Command(null, null);
        }
        String[] words = input.split("\\s+", 2);
        return new Command(words[0], words.length == 2 ? words[1] : null);
    }
}
