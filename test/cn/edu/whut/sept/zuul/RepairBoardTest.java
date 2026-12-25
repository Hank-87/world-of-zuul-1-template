package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RepairBoardTest {
    @Test
    void powerAndContinuousRouteAreBothRequired() {
        RepairBoard board = new RepairBoard();
        board.start(0);
        assertFalse(board.checking());
        board.install();
        assertEquals(0,board.live());
        board.rotate(0);
        assertEquals(3,board.live());
        board.start(0);
        assertFalse(board.finish(1_000_000_000L,true));
        for (int cell : new int[]{2,2,3,3,3,4,5,5,6,8}) board.rotate(cell);
        assertEquals(511,board.live());
        assertTrue(board.connected());
        board.start(0);
        board.rotate(0);
        assertTrue(board.connected());
        assertFalse(board.finish(899_999_999L,true));
        assertTrue(board.finish(900_000_000L,true));
        assertFalse(board.finish(2_000_000_000L,false));
    }

    @Test
    void wiringBeforePowerWorksAndReducedMotionFinishesImmediately() {
        RepairBoard board = new RepairBoard();
        for (int cell : new int[]{0,2,2,3,3,3,4,5,5,6,8}) board.rotate(cell);
        assertFalse(board.connected());
        board.install();
        board.start(1);
        assertTrue(board.finish(1,false));
    }

    @Test
    void signalCannotWrapAcrossTheRightEdge() {
        RepairBoard board = new RepairBoard();
        board.install();
        board.rotate(0);
        board.rotate(2);
        board.rotate(2);
        board.rotate(2);
        assertEquals(7,board.live());
        assertFalse(board.connected());
    }
}
