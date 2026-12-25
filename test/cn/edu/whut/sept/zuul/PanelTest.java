package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import javax.swing.SwingUtilities;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;

/** 向离屏 Swing 面板派发真实坐标的鼠标事件，不占用用户的光标。 */
class PanelTest {
    @TempDir Path temp;

    private void click(CampusPanel panel, String id) {
        var image = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
        var graphics = image.createGraphics();
        panel.paint(graphics);
        graphics.dispose();
        var button = panel.buttons.get(id);
        assertNotNull(button, id);
        double scale = Math.min(panel.getWidth() / 1200.0, panel.getHeight() / 780.0);
        int x = (int) (panel.getWidth() / 2.0 + (button.getCenterX() - 600) * scale);
        int y = (int) (panel.getHeight() / 2.0 + (button.getCenterY() - 390) * scale);
        panel.dispatchEvent(new MouseEvent(panel, MouseEvent.MOUSE_PRESSED, 0, 0, x, y,
                1, false, MouseEvent.BUTTON1));
        panel.tick(System.nanoTime()+1000000000L);
    }

    private CampusPanel panel(Game game) {
        CampusPanel[] ref = new CampusPanel[1];
        ref[0] = new CampusPanel(key -> ref[0].perform(key));
        ref[0].model = new DesktopModel(game);
        ref[0].setSize(936, 700);
        ref[0].large = true;
        return ref[0];
    }

    @Test
    void arrowsAndBackspaceUseMapTargets() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel p = panel(new Game());
            for (String key : new String[]{"DOWN", "BACK_SPACE"}) {
                var g = new BufferedImage(936, 700, BufferedImage.TYPE_INT_RGB).createGraphics();
                p.paint(g);
                g.dispose();
                assertFalse(p.buttons.keySet().stream().anyMatch(k -> k.startsWith("go ")));
                p.getActionMap().get(key).actionPerformed(null);
                p.tick(System.nanoTime()+1000000000L);
                assertEquals(key.equals("DOWN") ? "lab" : "outside", p.model.state.room());
            }
        });
    }

    @Test
    void mouseOnlyWalkthroughAndContinue() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel panel = panel(new Game());
            GameSnapshot initial = panel.model.state;
            click(panel, "task");
            assertEquals(initial, panel.model.game.snapshot());
            for (String id : ("map:west,take fuse,map:south,map:west,take toolkit,back,map:south,take whistle,back,back,back,talk guard,map:south,talk professor,back,map:east,map:east,talk librarian,"
                    + "map:north,cabinet,digit:1,digit:8,digit:4,digit:2,submit,take usb,back,back,back,map:south,map:east,device:card,"
                    + "map:east,take cable,device:toolkit,repair:fuse,tile:0,tile:2,tile:2,tile:3,tile:3,tile:3,tile:4,tile:5,tile:5,tile:6,tile:8,repair:test,device:usb,back,back,talk professor").split(",")) {
                click(panel, id);
            }
            assertTrue(panel.ending);
            assertTrue(panel.model.state.badges().contains("拾金不昧"));
            assertTrue(panel.model.state.badges().contains("维修能手"));
            click(panel, "nextShot");
            click(panel, "skipFilm");
            panel.ending = false;
            click(panel, "talk professor");
            assertFalse(panel.ending);
            click(panel, "map:north");
            assertEquals("outside", panel.model.state.room());
        });
    }

    @Test
    void keypadAllowsCorrectionsAndNeverMovesPlayer() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel p = panel(new Game());
            for (String line : "map:west,map:south,back,back,map:east,map:east,map:north".split(",")) {
                click(p, line);
            }
            var before = p.model.state;
            for (String key : "cabinet,digit:0,digit:4,erase,digit:1,digit:1,digit:1,digit:1,submit".split(",")) {
                click(p, key);
            }
            assertEquals(before, p.model.state);
            assertTrue(p.model.log.getFirst().contains("时刻不对"));
        });
    }

    @Test
    void droppingAnItemMakesItClickableAgain() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel p = panel(new Game());
            click(p, "map:south");
            click(p, "take camera");
            click(p, "slot:camera");
            click(p, "drop camera");
            assertEquals("lab", p.model.state.items().get("camera"));
            click(p, "take camera");
            click(p, "take tripod");
            assertEquals("bag", p.model.state.items().get("camera"));
            assertEquals("lab", p.model.state.items().get("tripod"));
            click(p, "drop all");
            click(p, "take tripod");
            assertEquals("bag", p.model.state.items().get("tripod"));
        });
    }

    @Test
    void portalReturnsToGymWithMotionDisabled() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel p = panel(new Game());
            p.setMotion(false);
            for (String key : "map:west,map:south,map:south,map:east".split(",")) click(p, key);
            assertTrue(p.model.state.visited().contains("portal"));
            click(p, "back");
            assertEquals("gym", p.model.state.room());
        });
    }

    @Test
    void crowdedRoomAtMinimumSizeHasNoOverlappingTargets() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel p = panel(new Game("小林", n -> 0));
            p.setSize(760, 520);
            for (String line : ("go west,take fuse,take mug,go south,take leaf,go west,take lamp,"
                    + "take pen,take toolkit,back,back,back,go east,drop all").split(",")) p.perform(line);
            var floor = p.model.game.visibleItems(false);
            assertTrue(floor.size() > 6);
            click(p, "page0");
            var g = new BufferedImage(760,520,BufferedImage.TYPE_INT_RGB).createGraphics();
            p.paint(g);
            g.dispose();
            for (var a : p.buttons.entrySet()) {
                for (var b : p.buttons.entrySet()) {
                    if (!a.getKey().equals(b.getKey())) {
                        assertFalse(a.getValue().intersects(b.getValue()), a.getKey()+" / "+b.getKey());
                    }
                }
            }
            String id = floor.get(6).id();
            click(p, "take "+id);
            assertEquals("bag", p.model.state.items().get(id));
        });
    }

    @Test
    void introCanAdvanceOrSkipWithoutChangingGame() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel p = panel(new Game());
            var before = p.model.state;
            var locations = new java.util.ArrayList<String>();
            p.onLocation = locations::add;
            p.startFilm();
            click(p, "nextShot");
            click(p, "nextShot");
            click(p, "nextShot");
            assertEquals(java.util.List.of("outside","outside","lab","outside"),locations);
            assertEquals(before, p.model.state);
            p.startFilm();
            click(p, "skipFilm");
            click(p, "map:south");
            assertEquals("lab", p.model.state.room());
        });
    }

    @Test
    void slowerWalkFinishesOnceAndLongTripsStayUnderOneSecond() {
        Student student = new Student();
        student.walk("take camera",student.x+400,student.y,0);
        assertEquals("",student.advance(540_000_000L));
        assertTrue(student.occupied());
        assertEquals("take camera",student.advance(675_000_000L));
        assertEquals("",student.advance(700_000_000L));
        student.walk("map:west",24,student.y,700_000_000L);
        assertEquals("map:west",student.advance(1_700_000_000L));
    }

    @Test
    void walkDefersTheCommandAndIgnoresRepeatedClicks() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel p = panel(new Game());
            var g = new BufferedImage(936,700,BufferedImage.TYPE_INT_RGB).createGraphics();
            p.paint(g);
            p.activate("map:south");
            p.activate("map:west");
            assertEquals("outside",p.model.state.room());
            p.tick(System.nanoTime()+1000000000L);
            assertEquals("lab",p.model.state.room());
            p.paint(g);
            p.activate("take camera");
            p.activate("take tripod");
            assertEquals("lab",p.model.state.items().get("camera"));
            p.tick(System.nanoTime()+1000000000L);
            p.tick(System.nanoTime()+2000000000L);
            assertEquals("bag",p.model.state.items().get("camera"));
            assertEquals("lab",p.model.state.items().get("tripod"));
            assertEquals(1,p.model.state.history().size());
            g.dispose();
        });
    }

    @Test
    void timerFinishesIntroAndReturnsSoundToTheGate() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel p = panel(new Game());
            var g = new BufferedImage(936,700,BufferedImage.TYPE_INT_RGB).createGraphics();
            p.paint(g);
            p.startFilm();
            for (int i=0;i<3;i++) p.tick(System.nanoTime()+5000000000L);
            p.paint(g);
            assertEquals("outside",p.sceneLocation());
            assertTrue(p.buttons.containsKey("map:south"));
            assertFalse(p.buttons.containsKey("skipFilm"));
            g.dispose();
        });
    }

    @Test
    void failedRepairAndExitKeepMaterialsThenReducedMotionCanFinish() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel p = panel(new Game());
            p.setSize(760,520);
            for (String key : ("go west,take fuse,go south,go west,take toolkit,back,go south,take whistle,"
                    + "back,back,back,talk guard,go south,go east,use card,go east").split(",")) p.perform(key);
            var noCable = p.model.state;
            click(p,"device:toolkit");
            assertEquals(noCable,p.model.state);
            assertTrue(p.model.log.getFirst().contains("网线在机房"));
            click(p,"take cable");
            var before = p.model.state;
            click(p,"device:toolkit");
            click(p,"repair:test");
            click(p,"repair:fuse");
            click(p,"tile:0");
            click(p,"repair:test");
            click(p,"repair:reset");
            click(p,"repair:fuse");
            var g = new BufferedImage(760,520,BufferedImage.TYPE_INT_RGB).createGraphics();
            p.paint(g);
            assertFalse(p.buttons.containsKey("back"));
            assertFalse(p.buttons.containsKey("save"));
            p.getActionMap().get("ESCAPE").actionPerformed(null);
            assertEquals(before,p.model.state);
            p.setMotion(false);
            click(p,"device:toolkit");
            for (String key : "repair:fuse,tile:0,tile:2,tile:2,tile:3,tile:3,tile:3,tile:4,tile:5,tile:5,tile:6,tile:8,repair:test".split(",")) click(p,key);
            assertEquals("installed",p.model.state.items().get("fuse"));
            assertEquals("installed",p.model.state.items().get("cable"));
            assertEquals("bag",p.model.state.items().get("toolkit"));
            p.paint(g);
            assertFalse(p.buttons.containsKey("device:toolkit"));
            g.dispose();
        });
    }

    @Test
    void crossInterfaceRoundTrip() throws Exception {
        SaveStore store = new SaveStore(temp.resolve("shared.db"));
        String input = "go west,take fuse,go south,go west,take toolkit,back,go south,take whistle,back,back,back,talk guard,go south,talk professor,back,go east,go east,talk librarian,go north,"
                + "open 1842,take usb,back,back,back,go south,go east,save 1,quit";
        new ConsoleUI(new Game("林"), new java.util.Scanner(input.replace(',', '\n')),
                new java.io.PrintStream(java.io.OutputStream.nullOutputStream()), store).run();
        Game game = store.load(1);
        SwingUtilities.invokeAndWait(() -> {
            CampusPanel p = panel(game);
            p.setSize(1200, 780);
            click(p, "slot:card");
            click(p, "use card");
            click(p, "map:east");
            click(p, "take cable");
            click(p, "slot:toolkit");
            click(p, "use toolkit");
            for (String key : "repair:fuse,tile:0,tile:2,tile:2,tile:3,tile:3,tile:3,tile:4,tile:5,tile:5,tile:6,tile:8,repair:test".split(",")) {
                click(p,key);
            }
            click(p, "slot:usb");
            click(p, "use usb");
            assertEquals(Quest.Stage.RESTORED, p.model.state.stage());
        });
        store.save(2, game.snapshot());
        var bytes = new java.io.ByteArrayOutputStream();
        new ConsoleUI(new Game(), new java.util.Scanner("load 2\nback\nback\ntalk professor\nsave 3\nquit"),
                new java.io.PrintStream(bytes), store).run();
        assertTrue(bytes.toString().contains("Case closed"));
        assertFalse(store.load(3).execute(Parser.parse("talk professor")).message().contains("Case closed"));
    }
}
