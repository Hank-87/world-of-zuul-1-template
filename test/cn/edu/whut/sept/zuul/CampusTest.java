package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** 逐个指定落点，确保随机传送只算一次移动。 */
class CampusTest {
    @ParameterizedTest
    @CsvSource({"0,main entrance,5", "1,lecture theater,6", "2,garden,5"})
    void portalReturnsToGym(int index, String expected, int count) {
        Game game = new Game("Lee", bound -> index);
        for (String command : new String[]{"go west", "go south", "go south", "go east"}) {
            game.execute(Parser.parse(command));
        }
        assertTrue(game.locationDescription().contains(expected));
        assertTrue(game.execute(Parser.parse("status")).message().contains("Visited: " + count));
        assertTrue(game.execute(Parser.parse("back")).message().contains("in the gym"));
        assertTrue(game.execute(Parser.parse("back")).message().contains("in the garden"));
    }

    @Test
    void allTwelveRoomsAreConnectedByTwentyOneExits() {
        Campus campus = new Campus(bound -> 0);
        java.util.Set<Room> seen = new java.util.HashSet<>();
        java.util.Queue<Room> todo = new java.util.ArrayDeque<>();
        todo.add(campus.room("outside"));
        int edges = 0;
        while (!todo.isEmpty()) {
            Room room = todo.remove();
            if (!seen.add(room)) {
                continue;
            }
            for (String direction : new String[]{"north", "south", "east", "west"}) {
                Room next = room.getExit(direction);
                if (next != null) {
                    todo.add(next);
                    edges++;
                }
            }
        }
        assertEquals(12, seen.size());
        assertEquals(21, edges);
    }
}
