package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 桌面提示与原始命令必须得到同一进度。 */
class DesktopModelTest {
    @Test
    void finishUsingGuidedButtons() {
        var model = new DesktopModel(new Game("小林"));
        for (int i = 0; i < 30 && !model.next().isBlank(); i++) {
            model.act(model.next());
        }
        assertEquals(Quest.Stage.COMPLETE, model.state.stage());
        assertTrue(model.objective().contains("已恢复"));
    }
}
