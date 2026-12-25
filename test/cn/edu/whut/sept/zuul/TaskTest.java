package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 提示可重复查看，物品位置随实际状态改变。 */
class TaskTest {
    private final Game game = new Game();

    private String run(String text) {
        return game.execute(Parser.parse(text)).message();
    }

    private void follow(String route) {
        for (String line : route.split(",")) {
            run(line);
        }
    }

    @Test
    void hintsAreReadOnly() {
        var initial = game.snapshot();
        assertFalse(run("task").contains("Next:"));
        assertTrue(run("task").contains("lab"));
        assertEquals(initial, game.snapshot());
    }

    @Test
    void findsMovedDriveAndCard() {
        follow("go west,go south,go south,take whistle,back,back,back,talk guard");
        follow("go south,talk professor,back,go east,go east,talk librarian,go north,open 1842,take usb");
        follow("back,back,drop usb,back");
        assertTrue(run("task").contains("theater"));
        assertTrue(run("task").endsWith("go east"));
        follow("go east,take usb,back,go south,go east,back,drop card,go east");
        assertTrue(run("task").contains("lab"));
        assertTrue(run("task").endsWith("go west"));
    }

    @Test
    void hintAvoidsEndlessPickupAttemptsAtFullCapacity() {
        follow("go west,go south,back,back");
        follow("go south,talk professor,take camera,back,go east,go east,talk librarian");
        follow("take book,go north,open 1842");
        assertTrue(run("task").endsWith("drop camera"));
        run("drop camera");
        assertTrue(run("task").endsWith("take usb"));
    }

    @Test
    void ignoresUnneededCardAfterUnlock() {
        follow("go west,go south,go south,take whistle,back,back,back,talk guard");
        follow("go south,talk professor,go east,use card,drop card");
        follow("back,back,go east,go east,talk librarian,go north,open 1842,take usb");
        assertTrue(run("task").contains("toolkit"));
        assertEquals("Usage: task", run("task now"));
    }
}
