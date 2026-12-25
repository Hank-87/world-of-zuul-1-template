package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;

/** 维修失败不得消耗零件，成功后重开存档也不重复奖励。 */
class RepairTest {
    @TempDir Path folder;

    @Test
    void repairIsAtomicAndSurvivesLoad() throws Exception {
        Game game = new Game();
        for (String line : ("go west,take fuse,go south,go west,take toolkit,back,go south,"
                + "take whistle,back,back,back,talk guard,go south,go east,use card").split(",")) {
            game.execute(Parser.parse(line));
        }
        assertTrue(game.execute(Parser.parse("use toolkit")).message().contains("server room"));
        game.execute(Parser.parse("go east"));
        for (String id : new String[]{"toolkit", "fuse", "cable"}) {
            game.execute(Parser.parse("take cable"));
            game.execute(Parser.parse("drop " + id));
            GameSnapshot before = game.snapshot();
            assertTrue(game.execute(Parser.parse("use toolkit")).message().contains(id));
            assertEquals(before, game.snapshot());
            game.execute(Parser.parse("take " + id));
        }
        assertTrue(game.execute(Parser.parse("use toolkit")).message().contains("Unlocked"));
        SaveStore store = new SaveStore(folder.resolve("repair.db"));
        store.save(1, game.snapshot());
        Game copy = store.load(1);
        assertEquals(game.snapshot(), copy.snapshot());
        assertEquals("installed", copy.snapshot().items().get("cable"));
        assertEquals("installed", copy.snapshot().items().get("fuse"));
        assertEquals("bag", copy.snapshot().items().get("toolkit"));
        assertFalse(copy.execute(Parser.parse("use toolkit")).message().contains("Unlocked"));
        assertTrue(copy.execute(Parser.parse("status")).message().contains("Repair Expert"));
    }
}
