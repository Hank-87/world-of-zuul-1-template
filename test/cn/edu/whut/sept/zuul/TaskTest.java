package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 每一步只按 task 给出的建议输入，避免提示与实际出口脱节。 */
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
    void hintsCanGuideAWholeGame() {
        for (int step = 0; step < 30; step++) {
            String hint = run("task");
            assertEquals(hint, run("task"));
            assertTrue(hint.contains("Next: "), hint);
            if (run(hint.split("Next: ")[1]).contains("Case closed")) {
                assertTrue(run("task").contains("Complete"));
                return;
            }
        }
        fail("No ending after following 30 hints");
    }

    @Test
    void findsMovedDriveAndCard() {
        follow("go south,talk professor,back,go east,go east,talk librarian,go north,take usb");
        follow("back,back,drop usb,back");
        assertTrue(run("task").contains("theater"));
        assertTrue(run("task").endsWith("go east"));
        follow("go east,take usb,back,go south,go east,take card,back,drop card,go east");
        assertTrue(run("task").contains("lab"));
        assertTrue(run("task").endsWith("go west"));
    }

    @Test
    void hintAvoidsEndlessPickupAttemptsAtFullCapacity() {
        follow("go south,talk professor,take camera,back,go east,go east,talk librarian");
        follow("take book,go north");
        assertTrue(run("task").endsWith("drop camera"));
        run("drop camera");
        assertTrue(run("task").endsWith("take usb"));
    }

    @Test
    void ignoresUnneededCardAfterUnlock() {
        follow("go south,talk professor,go east,take card,use card,drop card");
        follow("back,back,go east,go east,talk librarian,go north,take usb");
        assertTrue(run("task").contains("server"));
        assertEquals("Usage: task", run("task now"));
    }
}
