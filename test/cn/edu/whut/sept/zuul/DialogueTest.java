package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 对话只允许在角色所在的房间发生。 */
class DialogueTest {
    private final Game game = new Game();

    private String run(String text) {
        return game.execute(Parser.parse(text)).message();
    }

    @Test
    void gateShowsGuardAndDirections() {
        assertTrue(run("look").contains("talk guard"));
        assertTrue(run("talk guard").contains("south"));
        assertTrue(run("talk professor").contains("not here"));
    }

    @Test
    void absentOrExtraArgumentsDoNotStartDialogue() {
        run("go south");
        assertTrue(run("talk").contains("Usage"));
        assertTrue(run("talk professor now").contains("Usage"));
        assertTrue(run("talk professor").contains("Professor:"));
        assertTrue(run("back").contains("talk guard"));
    }

    @Test
    void librarianStaysInLibrary() {
        run("go east");
        assertTrue(run("talk librarian").contains("not here"));
        assertTrue(run("go east").contains("talk librarian"));
        assertTrue(run("talk librarian").contains("Librarian:"));
    }
}
