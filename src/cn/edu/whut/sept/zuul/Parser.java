package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/** 逐行读取控制台输入，将文本转换为命令对象。 */
public class Parser
{
    /** 输入校验使用的命令词表。 */
    private CommandWords commands;
    /** 控制台输入源。 */
    private Scanner reader;

    /**
     * 使用标准输入和内置词表。
     */
    public Parser()
    {
        commands = new CommandWords();
        reader = new Scanner(System.in);
    }

    /**
     * 读取一行，最多提取命令名和一个参数。
     * @return 空行或无法识别的命令产生 {@link Command#isUnknown()} 为真的对象
     * @throws java.util.NoSuchElementException 标准输入已结束
     */
    public Command getCommand()
    {
        String inputLine;
        String word1 = null;
        String word2 = null;

        System.out.print("> ");

        inputLine = reader.nextLine();

        Scanner tokenizer = new Scanner(inputLine);
        if(tokenizer.hasNext()) {
            word1 = tokenizer.next();
            if(tokenizer.hasNext()) {
                word2 = tokenizer.next();
            }
        }

        if(commands.isCommand(word1)) {
            return new Command(word1, word2);
        }
        else {
            return new Command(null, word2);
        }
    }

    /**
     * 输出当前词表中的全部命令。
     */
    public void showCommands()
    {
        commands.showAll();
    }
}
