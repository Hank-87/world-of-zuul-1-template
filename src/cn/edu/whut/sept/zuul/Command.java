package cn.edu.whut.sept.zuul;

/** 一次输入中的命令名与可选参数。 */
public class Command
{
    /** 输入的命令名。 */
    private final String commandWord;
    /** 可选的命令参数。 */
    private final String secondWord;

    /**
     * 保存已经分词的输入。
     * @param firstWord 命令名，空行时为 {@code null}
     * @param secondWord 参数，省略时为 {@code null}
     */
    public Command(String firstWord, String secondWord)
    {
        commandWord = firstWord;
        this.secondWord = secondWord;
    }

    /**
     * 取得解析后的命令名。
     * @return 命令名，空行时返回 {@code null}
     */
    public String getCommandWord()
    {
        return commandWord;
    }

    /**
     * 读取可选参数。
     * @return 命令名后的文本，缺省时返回 {@code null}
     */
    public String getSecondWord()
    {
        return secondWord;
    }

    /**
     * 判断是否缺少命令名。
     * @return 命令名为空时返回真
     */
    public boolean isUnknown()
    {
        return (commandWord == null);
    }

    /**
     * 检查是否给出了第二个词。
     * @return 输入包含参数时返回真
     */
    public boolean hasSecondWord()
    {
        return (secondWord != null);
    }
}
