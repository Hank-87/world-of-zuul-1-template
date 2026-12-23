package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Scanner;

/** 使用内存流检查控制台循环的终止条件。 */
class ConsoleUITest {
    @Test
    void stopsAtEndOfInputWithoutRequiringQuit() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        new ConsoleUI(new Game(), new Scanner("go east\n"), new PrintStream(bytes)).run();
        assertTrue(bytes.toString().contains("lecture theater"));
    }

    @Test
    void stopsBeforeReadingAnotherCommandAfterQuit() {
        Scanner input = new Scanner("quit now\nquit\ngo east\n");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        new ConsoleUI(new Game(), input, new PrintStream(bytes)).run();
        assertEquals("go east", input.nextLine());
        assertTrue(bytes.toString().contains("Quit what?"));
        assertTrue(bytes.toString().contains("Good bye."));
    }
}
