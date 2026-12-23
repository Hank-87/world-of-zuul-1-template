package cn.edu.whut.sept.zuul;

/** 维护有效命令名及其在帮助中的显示顺序。 */
public class CommandWords
{
    /** 帮助和命令校验共用的词表。 */
    private static final String[] validCommands = {
            "go", "quit", "help"
    };

    /**
     * 使用游戏内置的命令表。
     */
    public CommandWords()
    {
        // nothing to do at the moment...
    }

    /**
     * 按大小写精确匹配命令名。
     * @param aString 待查词，可为空
     * @return 仅在词表中存在该词时返回真
     */
    public boolean isCommand(String aString)
    {
        for(int i = 0; i < validCommands.length; i++) {
            if(validCommands[i].equals(aString))
                return true;
        }
        return false;
    }

    /**
     * 按声明顺序将所有有效命令打印到控制台。
     */
    public void showAll()
    {
        for(String command: validCommands) {
            System.out.print(command + "  ");
        }
        System.out.println();
    }
}
