package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** 检查所有可停留地点都能离屏绘制。 */
class ArtTest {
    @Test
    void melodyHasSilentRestAndNonSilentNotes() {
        byte[] samples = CampusSound.melody(100, 60, 0);
        assertEquals(8820, samples.length);
        assertArrayEquals(new byte[4410], java.util.Arrays.copyOfRange(samples, 4410, 8820));
        assertFalse(java.util.Arrays.equals(new byte[4410], java.util.Arrays.copyOf(samples, 4410)));
    }

    @Test
    void eachRoomHasItsOwnLoopWithSilentEdges() {
        var hashes = new java.util.HashSet<Integer>();
        for (String room : new Campus(n -> 0).locations().keySet()) {
            byte[] pcm = Soundscape.render(room,22050);
            assertEquals(352800, pcm.length);
            assertEquals(0, pcm[0] | pcm[1] | pcm[pcm.length-2] | pcm[pcm.length-1]);
            assertFalse(java.util.Arrays.equals(pcm,new byte[pcm.length]));
            assertTrue(hashes.add(java.util.Arrays.hashCode(pcm)),room);
        }
    }

    @Test
    void scenesHaveDistinctLandmarks() {
        var scenes = new java.util.HashSet<Integer>();
        for (String id : new Campus(n -> 0).locations().keySet()) {
            var image = new CampusArt(id).image();
            int[] rgb = image.getRGB(0, 0, 400, 256, null, 0, 400);
            assertTrue(scenes.add(java.util.Arrays.hashCode(rgb)), id);
        }
        assertEquals(12, scenes.size());
    }
}
