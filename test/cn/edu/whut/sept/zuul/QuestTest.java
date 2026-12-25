package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 每条路线从新局开始，检查主线的前置条件与幂等性。 */
class QuestTest {
    private final Game game = new Game("Lee", bound -> 0);

    private String run(String text) {
        return game.execute(Parser.parse(text)).message();
    }

    private void follow(String route) {
        for (String line : route.split(",")) {
            run(line);
        }
    }

    @Test
    void canFinishWithoutCookieAndContinueOnlyOneCelebration() {
        follow("go west,take fuse,go south,go west,take toolkit,back,go south,take whistle,back,back,back,talk guard");
        follow("go south,talk professor,go north,go east,go east,talk librarian,go north,open 1842,take usb");
        follow("back,back,back,go south,go east,use card,go east");
        assertTrue(run("use usb").contains("Repair"));
        follow("take cable,use toolkit");
        assertTrue(run("use usb").contains("Data restored"));
        assertTrue(run("use usb").contains("already restored"));
        follow("back,back");
        String ending = run("talk professor");
        assertTrue(ending.contains("Case closed"));
        assertTrue(ending.contains("Visited: 11"));
        assertFalse(run("talk professor").contains("Case closed"));
        assertTrue(run("go north").contains("main entrance"));
    }

    @Test
    void collectingEverythingEarlyCannotSkipConversation() {
        follow("go west,take fuse,go south,go west,take toolkit,back,go south,take whistle,back,back,back,talk guard");
        follow("go east,go east,talk librarian,go north,open 1842,take usb,back,back,back");
        follow("go south,go east,use card,go east");
        assertTrue(run("use usb").contains("professor"));
        follow("back,back,talk professor,talk professor,go east,go east");
        assertTrue(run("use usb").contains("librarian"));
        follow("back,back,go north,go east,go east,talk librarian,talk librarian");
        assertTrue(run("use usb").contains("server room"));
        follow("back,back,go south,go east,go east");
        assertTrue(run("use usb").contains("Repair"));
        follow("take cable,use toolkit");
        assertTrue(run("use usb").contains("Data restored"));
    }

    @Test
    void mustCarryDriveAtServer() {
        follow("go west,take fuse,go south,go west,take toolkit,back,go south,take whistle,back,back,back,talk guard");
        follow("go south,talk professor,back,go east,go east,talk librarian");
        follow("back,back,go south,go east,use card,go east");
        assertTrue(run("use usb").contains("Take the USB"));
        follow("back,back");
        assertFalse(run("talk professor").contains("Case closed"));
    }
}
