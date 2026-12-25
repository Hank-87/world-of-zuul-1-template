package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 成就独立于剧情，已获得的成就不因丢弃物品或再次到访而消失。 */
class AchievementTest {
    private final Game game = new Game("Lee", bound -> 0);

    private String run(String text) {
        return game.execute(Parser.parse(text)).message();
    }

    private void follow(String route) {
        for (String line : route.split(",")) {
            run(line);
        }
    }

    @Test
    void photographyRequiresBothItemsAtOnce() {
        follow("go west,take cookie,eat cookie,back,go south,take camera,drop camera,take tripod");
        assertFalse(run("status").contains("Photo Partners"));
        assertTrue(run("take camera").contains("Unlocked: Photo Partners"));
        run("drop all");
        assertTrue(run("status").contains("Photo Partners"));
        run("take camera");
        assertFalse(run("take tripod").contains("Unlocked"));
        assertFalse(new Game().execute(Parser.parse("status")).message().contains("Photo Partners"));
    }

    @Test
    void portalCanBeTheLastLocation() {
        follow("go west,take fuse,go south,go west,take toolkit,back,go south,take whistle,back,back,back,talk guard");
        follow("go east,go east,go north,go south,go west,go west,go south,go east");
        follow("use card,go east,go west,go west,go north,go west,go south");
        follow("go west,go east,go south");
        assertTrue(run("status").contains("Visited: 11"));
        assertTrue(run("go east").contains("Unlocked: Campus Guide"));
        assertTrue(run("status").contains("Campus Guide"));
        run("back");
        assertFalse(run("go east").contains("Unlocked"));
    }

    @Test
    void completeMapAndFourBadgesSurviveSavingAfterTheEnding(
            @org.junit.jupiter.api.io.TempDir java.nio.file.Path directory) throws Exception {
        follow("go west,take cookie,eat cookie,back,go south,talk professor,take camera,take tripod,drop all,back");
        follow("go west,take fuse,go south,go west,take toolkit,back,go south,take whistle,go east,back");
        follow("back,back,back,talk guard,go east,go east,talk librarian,go north,open 1842,take usb,back,back,back");
        follow("go south,go east,use card,go east,take cable,use toolkit,use usb,back,back");
        String ending = run("talk professor");
        assertTrue(ending.contains("Case closed"));
        assertTrue(ending.contains("Visited: 12/12"));
        for (String badge : java.util.List.of("Campus Guide","Photo Partners","Good Neighbor","Repair Expert")) {
            assertTrue(ending.contains(badge),badge);
        }
        var store = new SaveStore(directory.resolve("finished.db"));
        store.save(3,game.snapshot());
        Game restored = store.load(3);
        assertEquals(game.snapshot(),restored.snapshot());
        var view = new DesktopModel(restored);
        assertEquals(12,view.discoveredMap().size());
        assertFalse(view.discoveredMap().containsValue("?"));
        assertFalse(restored.execute(Parser.parse("talk professor")).message().contains("Case closed"));
        assertEquals(game.snapshot(),restored.snapshot());
    }

    @Test
    void endingIncludesBadgesWithoutRequiringBoth() {
        follow("go west,take cookie,eat cookie,back,go south,talk professor,take tripod,take camera");
        follow("drop all,back,go west,take fuse,go south,go west,take toolkit,back,go south,take whistle,back,back,back,talk guard,go east,go east,talk librarian,go north,open 1842,take usb,back,back,back");
        follow("go south,go east,use card,go east,take cable,use toolkit,use usb,back,back");
        String ending = run("talk professor");
        assertTrue(ending.contains("Photo Partners"));
        assertFalse(ending.contains("Campus Guide"));
        assertTrue(ending.contains("Case closed"));
    }
}
