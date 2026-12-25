package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.io.TempDir;
import java.io.*;
import java.util.Scanner;
import java.nio.file.Path;

/** 模拟控制台中的读写、确认与取消。 */
class ConsoleSaveTest {
    @TempDir Path temp;

    @Test
    void cancelOverwriteAndRestore() throws Exception {
        var store = new SaveStore(temp.resolve("console.db"));
        var out = new ByteArrayOutputStream();
        var input = new Scanner("go south\ntalk professor\nsave 1\ngo east\nsave 1\nn\nload 1\ny\nsave 2\nquit\n");
        new ConsoleUI(new Game("Lee"), input, new PrintStream(out), store).run();
        assertEquals("lab", store.load(1).snapshot().room());
        assertEquals(store.load(1).snapshot(), store.load(2).snapshot());
        assertTrue(out.toString().contains("Cancelled"));
    }

    @Test
    void invalidLoadDoesNotReplaceCurrentSession() throws Exception {
        var store = new SaveStore(temp.resolve("empty.db"));
        var input = new Scanner("go east\nload 3\nsave 8\nsave 1\nquit\n");
        var out = new ByteArrayOutputStream();
        new ConsoleUI(new Game(), input, new PrintStream(out), store).run();
        assertEquals("theater", store.load(1).snapshot().room());
        assertTrue(out.toString().contains("Empty slot"));
    }
}
