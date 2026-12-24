package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 通过游戏入口验证历史栈不会记录失败的移动。 */
class MovementTest {
    private final Game game = new Game("Hank");

    private String run(String text) {
        return game.execute(Parser.parse(text)).message();
    }

    @Test
    void failedStepsDoNotPolluteHistory() {
        run("go south");
        run("go east");
        run("go north");
        run("back twice");
        assertTrue(run("back").contains("computing lab"));
        assertTrue(run("back").contains("main entrance"));
        assertTrue(run("back").contains("No previous"));
    }

    @Test
    void backThenNewBranchDoesNotRedoOldStep() {
        run("go east");
        run("back");
        run("go west");
        assertTrue(run("back").contains("main entrance"));
        assertTrue(run("back").contains("No previous"));
    }

    @Test
    void revisitCountsOnceButKeepsBothSteps() {
        run("go east");
        run("go west");
        assertTrue(run("status").contains("Visited: 2"));
        assertTrue(run("status").contains("Hank"));
        assertTrue(run("back").contains("lecture theater"));
        assertTrue(run("back").contains("main entrance"));
    }
}
