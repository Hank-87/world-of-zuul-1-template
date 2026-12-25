package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 两段线索与密码柜的边界情况。 */
class CabinetTest {
    @Test
    void guessedCodeCannotReplaceInvestigation() {
        Game game = new Game();
        for (String line : "go east,go east,go north,open 1842,take usb".split(",")) {
            game.execute(Parser.parse(line));
        }
        assertEquals("cabinet", game.snapshot().items().get("usb"));
        assertTrue(game.execute(Parser.parse("open 1842")).message().contains("garden"));
    }

    @Test
    void invalidAttemptsNeverDuplicateOrLoseDrive() {
        Game game = new Game();
        for (String line : "go west,go south,back,back,go east,go east,go north".split(",")) {
            game.execute(Parser.parse(line));
        }
        GameSnapshot before = game.snapshot();
        for (String cmd : new String[]{"open", "open 9999", "open abcd", "open 1842 now"}) {
            game.execute(Parser.parse(cmd));
            assertEquals(before, game.snapshot());
        }
        Game copy = Game.restore(before);
        copy.execute(Parser.parse("open 1842"));
        copy.execute(Parser.parse("take usb"));
        copy.execute(Parser.parse("open 1842"));
        assertEquals("bag", Game.restore(copy.snapshot()).snapshot().items().get("usb"));
    }
}
