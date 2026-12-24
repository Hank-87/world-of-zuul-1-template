package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** 饼干只有一块，负重提升属于当前玩家。 */
class CookieTest {
    @ParameterizedTest
    @CsvSource({"0,pub", "1,dorm", "2,garden", "3,theater"})
    void exactlyOneCookieAtChosenLocation(int index, String expected) {
        Campus campus = new Campus(bound -> index);
        for (String id : new String[]{"pub", "dorm", "garden", "theater"}) {
            assertEquals(id.equals(expected), campus.room(id).floor().find("cookie") != null);
        }
    }

    @Test
    void eatOnceThenCarryBothPiecesOfEquipment() {
        Game game = new Game("Hank", bound -> 0);
        for (String command : new String[]{"go west", "take cookie", "eat cookie", "eat cookie",
                "back", "go south", "take camera", "take tripod"}) {
            game.execute(Parser.parse(command));
        }
        assertTrue(game.execute(Parser.parse("status")).message().contains("12/12"));
        assertFalse(game.execute(Parser.parse("items")).message().contains("cookie"));
        assertTrue(game.locationDescription().contains("empty"));
        game.execute(Parser.parse("drop camera"));
        game.execute(Parser.parse("drop all"));
        assertTrue(game.locationDescription().contains("Floor (weight: 12)"));
    }

    @Test
    void zeroWeightPickupWorksEvenAtCapacity() {
        Room start = new Room("test");
        Player player = new Player("Lee", start, 1);
        start.floor().add(new Item("box", "Heavy box", 10));
        start.floor().add(new Item("cookie", "Food", 0));
        player.take("box");
        player.take("cookie");
        assertNull(start.floor().find("cookie"));
        player.eat("box");
        assertTrue(player.status().contains("10/10"));
        player.eat("cookie");
        assertTrue(player.status().contains("10/12"));
    }

    @Test
    void cookieMustBeInBag() {
        Game game = new Game("Lee", bound -> 0);
        game.execute(Parser.parse("go west"));
        game.execute(Parser.parse("eat cookie"));
        assertTrue(game.locationDescription().contains("cookie"));
        assertTrue(game.execute(Parser.parse("status")).message().contains("0/10"));
    }
}
