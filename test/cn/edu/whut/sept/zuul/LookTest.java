package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 查看不会拿走物品，也不应影响回退路线。 */
class LookTest {
    @Test
    void emptyGateAndTwoPiecesOfEquipment() {
        Game game = new Game();
        Command look = Parser.parse("look");
        assertTrue(game.execute(look).message().contains("Floor (weight: 0): empty"));
        game.execute(Parser.parse("go south"));
        String lab = game.execute(look).message();
        assertTrue(lab.contains("camera [6]"));
        assertTrue(lab.contains("tripod [6]"));
        assertTrue(lab.contains("Floor (weight: 12)"));
        assertEquals(lab, game.execute(look).message());
        assertTrue(game.execute(Parser.parse("back")).message().contains("main entrance"));
    }

    @Test
    void rejectsNegativeWeightAndReservedName() {
        assertThrows(IllegalArgumentException.class, () -> new Item("key", "Key", -1));
        assertThrows(IllegalArgumentException.class, () -> new Item("all", "Key", 1));
    }

    @Test
    void duplicateDoesNotOverwriteItem() {
        Inventory floor = new Inventory();
        floor.add(new Item("key", "Brass key", 1));
        assertThrows(IllegalArgumentException.class, () -> floor.add(new Item("key", "Fake", 2)));
        assertEquals(1, floor.weight());
    }
}
