package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 桌面提示与原始命令必须得到同一进度。 */
class DesktopModelTest {
    @Test
    void hintLeavesGameUntouched() {
        var model = new DesktopModel(new Game("小林"));
        var before = model.game.snapshot();
        model.act("task");
        model.act("task");
        assertEquals(before, model.game.snapshot());
        assertTrue(model.log.getFirst().contains("实验室"));
    }
}
