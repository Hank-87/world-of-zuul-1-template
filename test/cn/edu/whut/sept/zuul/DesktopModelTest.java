package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 桌面提示与原始命令必须得到同一进度。 */
class DesktopModelTest {
    @Test
    void discoveryStopsAtTheFirstUnknownExitAndSurvivesLoad(
            @org.junit.jupiter.api.io.TempDir java.nio.file.Path temp) throws Exception {
        var m = new DesktopModel(new Game());
        assertEquals(java.util.Map.of("outside","校门","pub","?","lab","?","theater","?"),m.discoveredMap());
        m.act("go east");
        assertEquals("阶梯教室",m.discoveredMap().get("theater"));
        assertEquals("?",m.discoveredMap().get("library"));
        assertFalse(m.discoveredMap().containsKey("archive"));
        m.act("back");
        assertEquals("阶梯教室",m.discoveredMap().get("theater"));
        var store = new SaveStore(temp.resolve("map.db"));
        store.save(1,m.state);
        assertEquals(m.discoveredMap(),new DesktopModel(store.load(1)).discoveredMap());
        assertFalse(new DesktopModel(new Game()).discoveredMap().containsKey("library"));
    }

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
