package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 从校门走完整条路线，覆盖地图和各命令之间的衔接。 */
class CampusRouteTest {
    @Test
    void allLocationsCanBeVisitedWithoutEatingCookie() {
        Game game = new Game("Lee", bound -> 0);
        for (String line : "go west,go south,go south,take whistle,back,back,back,talk guard".split(",")) {
            game.execute(Parser.parse(line));
        }
        String route = "west south west east south east east east north south west west south east";
        for (String direction : route.split(" ")) {
            game.execute(Parser.parse("go " + direction));
        }
        assertTrue(game.locationDescription().contains("admin office"));
        game.execute(Parser.parse("use card"));
        game.execute(Parser.parse("go east"));
        assertTrue(game.locationDescription().contains("server room"));
        assertTrue(game.execute(Parser.parse("status")).message().contains("Visited: 12"));
    }

    @Test
    void bookAndCameraFitButTripodStaysInLab() {
        Game game = new Game();
        for (String line : new String[]{"go east", "go east", "take book", "back", "back",
                "go south", "take camera", "take tripod"}) {
            game.execute(Parser.parse(line));
        }
        assertTrue(game.locationDescription().contains("tripod"));
        assertTrue(game.execute(Parser.parse("status")).message().contains("10/10"));
        assertTrue(game.execute(Parser.parse("items")).message().contains("Floor (weight: 6)"));
    }
}
