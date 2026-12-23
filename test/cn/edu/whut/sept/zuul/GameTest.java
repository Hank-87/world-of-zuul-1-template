package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** 重放命令，检查反馈和游戏状态是否一致。 */
class GameTest {
    private final Game game = new Game();

    private CommandResult run(String line) {
        return game.execute(Parser.parse(line));
    }

    @Test
    void helpListsEachBuiltInOnce() {
        String help = run("help").message();
        assertTrue(help.contains("go  quit  help"));
        assertEquals(help.indexOf("go  quit  help"), help.lastIndexOf("go  quit  help"));
    }

    @Test
    void whitespaceAroundDirectionIsIgnored() {
        String start = game.locationDescription();
        assertTrue(run("  go\t east  ").message().contains("lecture theater"));
        assertEquals(start, run("go west").message());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "xyz", "GO east"})
    void unrecognizedInputLeavesPositionAlone(String input) {
        String before = game.locationDescription();
        CommandResult result = run(input);
        assertFalse(result.quit());
        assertTrue(result.message().contains("don't know"));
        assertEquals(before, game.locationDescription());
    }

    @ParameterizedTest
    @ValueSource(strings = {"go", "go north", "go east extra", "help now", "quit now"})
    void invalidArgumentsNeitherMoveNorQuit(String input) {
        String before = game.locationDescription();
        CommandResult result = run(input);
        assertFalse(result.quit());
        assertFalse(result.message().isBlank());
        assertEquals(before, game.locationDescription());
    }

    @Test
    void sessionsDoNotSharePosition() {
        Game other = new Game();
        run("go south");
        assertTrue(game.locationDescription().contains("computing lab"));
        assertTrue(other.locationDescription().contains("main entrance"));
    }

    @Test
    void bareQuitEndsGame() {
        assertTrue(run("quit").quit());
    }
}
