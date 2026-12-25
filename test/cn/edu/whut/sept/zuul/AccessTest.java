package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 验证门禁、地图和实际移动保持一致。 */
class AccessTest {
    private final Game game = new Game();

    private String run(String text) {
        return game.execute(Parser.parse(text)).message();
    }

    @Test
    void blockedMoveLeavesOfficeAndHistoryIntact() {
        run("go south");
        run("go east");
        run("use card");
        assertTrue(run("go east").contains("locked"));
        assertTrue(run("map").contains("@office"));
        assertTrue(run("back").contains("computing lab"));
    }

    @Test
    void unlockingPersistsAfterDroppingCard() {
        for (String line : "go west,go south,go south,take whistle,back,back,back,talk guard".split(",")) {
            run(line);
        }
        run("go south");
        run("go east");

        assertTrue(run("map").contains("Door: locked"));
        run("use card");
        assertTrue(run("items").contains("Bag (weight: 1)"));
        run("drop card");
        assertTrue(run("map").contains("Door: open"));
        assertTrue(run("go east").contains("server room"));
        run("back");
        assertTrue(run("go east").contains("server room"));
    }

    @Test
    void cannotOpenRemotelyOrWithoutCard() {
        for (String line : "go west,go south,go south,take whistle,back,back,back,talk guard".split(",")) {
            run(line);
        }
        run("go south");
        run("go east");

        run("back");
        run("use card");
        run("go east");
        run("drop card");
        run("use card");
        assertTrue(run("map").contains("Door: locked"));
    }

    @Test
    void mapDistinguishesVisitsFromCurrentPosition() {
        run("go east");
        String map = run("map");
        assertTrue(map.contains("@theater"));
        assertTrue(map.contains("+outside"));
        assertTrue(map.contains("-library"));
        assertTrue(run("back").contains("main entrance"));
    }
}
