package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Path;
import java.sql.DriverManager;
import org.junit.jupiter.api.io.TempDir;

/** 旧槽在内存中补齐新增物品，只有主动保存时才升级。 */
class LegacySaveTest {
    @TempDir Path temp;

    @Test
    void oldSlotCanBeLoadedWithoutChangingItsRows() throws Exception {
        Path file = temp.resolve("old.db");
        SaveStore store = new SaveStore(file);
        Game game = new Game("林");
        game.execute(Parser.parse("go south"));
        store.save(1, game.snapshot());
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + file); var s = db.createStatement()) {
            s.execute("DELETE FROM campaign");
            s.execute("DELETE FROM item_locations WHERE item IN ('whistle','toolkit','fuse')");
            s.execute("UPDATE item_locations SET holder='archive' WHERE item='usb'");
            s.execute("UPDATE item_locations SET holder='office' WHERE item='card'");
            Game copy = store.load(1);
            assertEquals("lab", copy.snapshot().room());
            assertEquals(18, copy.snapshot().items().size());
            try (var r = s.executeQuery("SELECT count(*) FROM item_locations")) {
                assertEquals(15, r.getInt(1));
            }
            store.save(2, copy.snapshot());
            assertEquals(copy.snapshot(), store.load(2).snapshot());
        }
    }

    @Test
    void missingNewItemIsDamageNotLegacy() throws Exception {
        Path file = temp.resolve("broken.db");
        SaveStore store = new SaveStore(file);
        store.save(1, new Game().snapshot());
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + file); var s = db.createStatement()) {
            s.execute("DELETE FROM item_locations WHERE item='fuse'");
        }
        assertThrows(java.sql.SQLException.class, () -> store.load(1));
    }
}
