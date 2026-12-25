package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 数据往返不能重建随机物品或再次进入传送入口。 */
class SnapshotTest {
    @Test
    void keepsPortalHistoryAndConsumedCookie() {
        Game game = new Game("小林", n -> 0);
        for (String line : "go west,take cookie,eat cookie,go south,go south,go east".split(",")) {
            game.execute(Parser.parse(line));
        }
        GameSnapshot state = game.snapshot();
        Game copy = Game.restore(state);
        assertEquals(state, copy.snapshot());
        assertEquals("consumed", state.items().get("cookie"));
        assertTrue(copy.execute(Parser.parse("back")).message().contains("gym"));
        assertTrue(copy.execute(Parser.parse("back")).message().contains("garden"));
    }

    @Test
    void restoredWorldDoesNotShareMutableState() {
        Game game = new Game();
        game.execute(Parser.parse("go south"));
        GameSnapshot state = game.snapshot();
        Game copy = Game.restore(state);
        copy.execute(Parser.parse("take camera"));
        assertEquals(state, game.snapshot());
        assertEquals("bag", copy.snapshot().items().get("camera"));
    }
}
