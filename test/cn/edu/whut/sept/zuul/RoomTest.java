package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 锁定原版地图的查询和单向连接行为。 */
class RoomTest {
    @Test
    void exitIsOneWayUnlessExplicitlyLinked() {
        Room gate = new Room("outside");
        Room lab = new Room("in the lab");
        gate.setExit("south", lab);
        assertSame(lab, gate.getExit("south"));
        assertNull(lab.getExit("north"));
    }

    @Test
    void replacingOneExitPreservesOtherDirections() {
        Room gate = new Room("outside");
        Room lab = new Room("lab");
        Room hall = new Room("hall");
        gate.setExit("south", hall);
        gate.setExit("east", hall);
        gate.setExit("south", lab);
        assertSame(lab, gate.getExit("south"));
        assertSame(hall, gate.getExit("east"));
    }

    @Test
    void descriptionIncludesEveryExitRegardlessOfOrder() {
        Room start = new Room("outside");
        start.setExit("east", new Room("theater"));
        start.setExit("west", new Room("pub"));
        String text = start.getLongDescription();
        assertTrue(text.contains(start.getShortDescription()));
        assertTrue(text.contains("east"));
        assertTrue(text.contains("west"));
    }
}
