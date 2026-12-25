package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 保安与玩家交换等重物品，满载也能完成。 */
class GuardTest {
    @Test
    void cardCannotBeTakenFromOfficeOrClaimedTwice() {
        Game game = new Game();
        assertTrue(game.execute(Parser.parse("talk guard")).message().contains("whistle"));
        for (String line : "go south,go east,take card,use card".split(",")) {
            game.execute(Parser.parse(line));
        }
        assertFalse(game.snapshot().unlocked());
        assertEquals("guard", game.snapshot().items().get("card"));
        for (String line : "back,take camera,back,go west,go south,go south,take ball,take whistle,back,back,back".split(",")) {
            game.execute(Parser.parse(line));
        }
        assertTrue(game.execute(Parser.parse("status")).message().contains("10/10"));
        game.execute(Parser.parse("talk guard"));
        assertEquals("bag", game.snapshot().items().get("card"));
        assertEquals("guard", game.snapshot().items().get("whistle"));
        game.execute(Parser.parse("drop card"));
        Game copy = Game.restore(game.snapshot());
        copy.execute(Parser.parse("talk guard"));
        assertEquals("outside", copy.snapshot().items().get("card"));
    }
}
