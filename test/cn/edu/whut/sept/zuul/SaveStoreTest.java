package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.sql.*;

/** 每个测试使用独立的临时数据库。 */
class SaveStoreTest {
    @TempDir Path temp;

    @Test
    void slotsAndSettingsSurviveReopen() throws Exception {
        Path path = temp.resolve("进度.db");
        var store = new SaveStore(path);
        store.setting("font", "18");
        for (int i = 1; i <= 3; i++) {
            store.save(i, new Game("李'" + i).snapshot());
        }
        store.save(1, new Game("replacement").snapshot());
        var reopened = new SaveStore(path);
        assertEquals(3, reopened.slots().size());
        assertEquals("李'2", reopened.load(2).snapshot().name());
        assertEquals("18", reopened.setting("font", null));
        assertThrows(IllegalArgumentException.class, () -> store.load(4));
    }

    @Test
    void failedOverwriteRollsBack() throws Exception {
        Path path = temp.resolve("failure.db");
        var store = new SaveStore(path);
        Game old = new Game();
        old.execute(Parser.parse("go east"));
        store.save(1, old.snapshot());
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + path); var s = db.createStatement()) {
            s.execute("CREATE TRIGGER fail BEFORE INSERT ON visited BEGIN SELECT RAISE(ABORT,'test'); END");
        }
        assertThrows(SQLException.class, () -> store.save(1, new Game().snapshot()));
        assertEquals(old.snapshot(), store.load(1).snapshot());
    }

    @Test
    void rejectsEmptyAndDamagedSlots() throws Exception {
        Path path = temp.resolve("bad.db");
        var store = new SaveStore(path);
        assertThrows(SQLException.class, () -> store.load(1));
        store.save(1, new Game().snapshot());
        try (var db = DriverManager.getConnection("jdbc:sqlite:" + path); var s = db.createStatement()) {
            s.execute("DELETE FROM item_locations WHERE item='usb'");
        }
        assertThrows(SQLException.class, () -> store.load(1));
    }
}
