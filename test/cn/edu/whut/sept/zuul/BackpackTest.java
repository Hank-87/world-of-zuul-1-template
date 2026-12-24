package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 每次转移都核对两边的物品归属。 */
class BackpackTest {
    private final Game game = new Game();

    private String run(String text) {
        return game.execute(Parser.parse(text)).message();
    }

    @Test
    void failedPickupPreservesBothInventories() {
        run("go south");
        run("take camera");
        String before = run("items");
        assertTrue(before.contains("Bag (weight: 6)"));
        assertTrue(before.contains("Floor (weight: 6)"));
        assertTrue(run("take tripod").contains("Too heavy"));
        run("take camera");
        assertEquals(before, run("items"));
        assertTrue(run("look").contains("tripod"));
        assertFalse(run("look").contains("camera"));
    }

    @Test
    void carriedItemChangesRoomsAndCanBeTakenAgain() {
        run("go south");
        run("take tripod");
        run("back");
        run("drop tripod");
        assertTrue(run("look").contains("tripod"));
        run("take tripod");
        run("go south");
        run("drop all");
        assertTrue(run("look").contains("weight: 12"));
        assertTrue(run("items").contains("Bag (weight: 0): empty"));
    }

    @Test
    void exactlyFullAndBulkDrop() {
        Room start = new Room("test");
        Player player = new Player("Lee", start, 1);
        start.floor().add(new Item("book", "Textbook", 4));
        start.floor().add(new Item("camera", "Camera", 6));
        player.take("book");
        player.take("camera");
        assertEquals(0, start.floor().weight());
        assertTrue(player.status().contains("10/10"));
        player.drop("all");
        assertEquals(10, start.floor().weight());
    }

    @Test
    void badArgumentsDoNotMoveItems() {
        run("go south");
        String before = run("items");
        for (String line : new String[]{"take", "take camera now", "drop", "drop all", "take all"}) {
            run(line);
            assertEquals(before, run("items"));
        }
    }
}
