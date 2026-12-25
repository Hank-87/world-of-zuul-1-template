package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;

/** 验证成就的获得、持久化和重复触发边界. */
class AchievementTest {
    /** 固定饼干和传送落点，确保路线可复现. */
    private final Game game = new Game("Lee", bound -> 0);

    private String run(final String text) {
        return game.execute(Parser.parse(text)).message();
    }

    private void follow(final String route) {
        for (String line : route.split(",")) {
            run(line);
        }
    }

    @Test
    void photographyRequiresBothItemsAtOnce() {
        follow("go west,take cookie,eat cookie,back,go south");
        follow("take camera,drop camera,take tripod");
        assertFalse(run("status").contains("Photo Partners"));
        assertTrue(run("take camera").contains("Unlocked: Photo Partners"));
        run("drop all");
        assertTrue(run("status").contains("Photo Partners"));
        run("take camera");
        assertFalse(run("take tripod").contains("Unlocked"));
        String fresh = new Game().execute(Parser.parse("status")).message();
        assertFalse(fresh.contains("Photo Partners"));
    }

    @Test
    void portalCanBeTheLastLocation() {
        follow("go west,take fuse,go south,go west,take toolkit,back");
        follow("go south,take whistle,back,back,back,talk guard");
        follow("go east,go east,go north,go south,go west,go west");
        follow("go south,go east");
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
            @TempDir final Path directory) throws Exception {
        final int slot = 3;
        final int rooms = 12;
        follow("go west,take cookie,eat cookie,back,go south");
        follow("talk professor,take camera,take tripod,drop all,back");
        follow("go west,take fuse,go south,go west,take toolkit,back");
        follow("go south,take whistle,go east,back");
        follow("back,back,back,talk guard,go east,go east");
        follow("talk librarian,go north,open 1842,take usb,back,back");
        follow("back");
        follow("go south,go east,use card,go east,take cable");
        follow("use toolkit,use usb,back,back");
        String ending = run("talk professor");
        assertTrue(ending.contains("Case closed"));
        assertTrue(ending.contains("Visited: 12/12"));
        for (String badge : List.of("Campus Guide", "Photo Partners",
                "Good Neighbor", "Repair Expert")) {
            assertTrue(ending.contains(badge), badge);
        }
        var store = new SaveStore(directory.resolve("finished.db"));
        store.save(slot, game.snapshot());
        Game restored = store.load(slot);
        assertEquals(game.snapshot(), restored.snapshot());
        var view = new DesktopModel(restored);
        assertEquals(rooms, view.discoveredMap().size());
        assertFalse(view.discoveredMap().containsValue("?"));
        Command repeat = Parser.parse("talk professor");
        assertFalse(restored.execute(repeat).message().contains("Case closed"));
        assertEquals(game.snapshot(), restored.snapshot());
    }

    @Test
    void endingIncludesBadgesWithoutRequiringBoth() {
        follow("go west,take cookie,eat cookie,back,go south");
        follow("talk professor,take tripod,take camera");
        follow("drop all,back,go west,take fuse,go south,go west");
        follow("take toolkit,back,go south,take whistle,back,back,back");
        follow("talk guard,go east,go east,talk librarian,go north");
        follow("open 1842,take usb,back,back,back");
        follow("go south,go east,use card,go east,take cable");
        follow("use toolkit,use usb,back,back");
        String ending = run("talk professor");
        assertTrue(ending.contains("Photo Partners"));
        assertFalse(ending.contains("Campus Guide"));
        assertTrue(ending.contains("Case closed"));
    }
}
