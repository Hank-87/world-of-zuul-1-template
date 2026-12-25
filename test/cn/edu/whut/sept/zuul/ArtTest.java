package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 检查所有可停留地点都能离屏绘制。 */
class ArtTest {
    @Test
    void scenesHaveDistinctLandmarks() {
        var scenes = new java.util.HashSet<Integer>();
        for (String id : new Campus(n -> 0).locations().keySet()) {
            if (!id.equals("portal")) {
                var image = new CampusArt(id).image();
                int[] rgb = image.getRGB(0, 0, 400, 160, null, 0, 400);
                assertTrue(scenes.add(java.util.Arrays.hashCode(rgb)), id);
            }
        }
        assertEquals(11, scenes.size());
    }
}
