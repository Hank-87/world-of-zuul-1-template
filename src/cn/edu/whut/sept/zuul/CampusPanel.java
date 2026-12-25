package cn.edu.whut.sept.zuul;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import static cn.edu.whut.sept.zuul.DesktopModel.LABELS;

/** 使用固定设计坐标统一缩放绘图与点击区域。 */
@SuppressWarnings("serial")
final class CampusPanel extends JPanel {
    /** 从地图左上角开始排列，异常实验室只有单向入口。 */
    private static final String[][] GRID = {
        {"", "", "", "", "archive"},
        {"", "pub", "outside", "theater", "library"},
        {"dorm", "garden", "lab", "office", "server"},
        {"", "gym", "portal", "", ""}
    };
    /** 当前可操作区域，按绘制顺序更新。 */
    final Map<String, Rectangle> buttons = new LinkedHashMap<>();
    /** 本局界面状态，空值表示开始页。 */
    DesktopModel model;
    /** 通关摘要是否可见。 */
    boolean ending;
    /** 较大字号模式。 */
    boolean large;
    /** 正在读写磁盘时锁住游戏输入。 */
    boolean busy;
    /** 低动态模式下不启动定时器。 */
    boolean motion = true;
    /** 画面地点改变时通知声音播放器。 */
    Consumer<String> onLocation = room -> { };
    /** 维修中的临时接线，不直接修改存档。 */
    private RepairBoard repair;
    /** 提前自检时显示当前缺失步骤。 */
    private boolean attempted;
    /** 玩家外观和当前的短距离行走。 */
    private Student student = new Student();
    /** 演出中的镜头编号，负数表示正常游戏。 */
    private int shot = -1;
    /** 当前镜头的起点。 */
    private long cut;
    /** 动画只在面板显示期间更新。 */
    private final javax.swing.Timer pulse = new javax.swing.Timer(40, e -> {
        if (isShowing() && model != null && !busy && (!ending || shot >= 0)) tick(System.nanoTime());
    });

    /**
     * 驱动演出，不在绘制方法里改变游戏进度。
     * @param now 单调时钟纳秒数
     */
    void tick(long now) {
        if (busy || active != model) return;
        if (repair != null) {
            finishRepair(now);
            repaint();
            return;
        }
        String arrived = student.advance(now);
        if (!arrived.isEmpty()) {
            if (arrived.startsWith("talk ")) student.left = !model.state.room().equals("outside");
            dispatch(arrived);
        }
        if (portal && now-entered >= 720000000L) {
            portal = false;
            onLocation.accept(sceneLocation());
        }
        if (shot >= 0 && now - cut >= 4200000000L) nextShot(false);
        repaint();
    }

    /** 新局或首次通关播放演出，读档不触发。 */
    void startFilm() {
        shot = 0;
        cut = System.nanoTime();
        onLocation.accept(sceneLocation());
        refresh();
    }

    /**
     * 继续本段演出或直接结束。
     * @param skip 是否略过剩余镜头
     */
    private void nextShot(boolean skip) {
        shot = skip || shot == 2 ? -1 : shot + 1;
        if (shot < 0 && !ending && motion) student.arrive("north",System.nanoTime());
        cut = System.nanoTime();
        onLocation.accept(sceneLocation());
        refresh();
    }

    /** 本次场景过渡的起始时刻。 */
    private long entered;
    /** 传送期间短暂显示异常实验室。 */
    private boolean portal;
    /** 拾取或成就提示。 */
    private String toast = "";
    /** 提示消失的时间。 */
    private long until;
    /** 主窗口处理所有操作。 */
    private final Consumer<String> action;
    /** 每个地点只绘制一次原图。 */
    private final Map<String, BufferedImage> scenes = new HashMap<>();
    /** 点击格子选中的物品。 */
    private String selected = "";
    /** 逐字对话起点，零表示显示完整内容。 */
    private long spoken;
    /** 最近一次对话的角色。 */
    private String speaker = "";
    /** 档案柜打开输入面板。 */
    private boolean typing;
    /** 当前视图对应的游戏。 */
    private DesktopModel active;
    /** 场景拾取区与背包独立翻页。 */
    private final int[] pages = {0, 0};
    /** 鼠标当前所在按钮。 */
    private String hover = "";
    /** 密码只在本次输入中保留，不写入存档。 */
    private String digits = "";
    /** 单次绘制过程使用的图形上下文。 */
    private Graphics2D g;
    /** 深色文字。 */
    private static final Color INK = new Color(0x192f3f);
    /** 主操作色。 */
    private static final Color JADE = new Color(0x12695f);
    /** 提示文字。 */
    private static final Color MUTED = new Color(0x526d6c);
    /** 纸张底色。 */
    private static final Color PAPER = new Color(0xfff5db);
    /** 高亮与进度。 */
    private static final Color GOLD = new Color(0xffca68);
    /** 浅色按钮。 */
    private static final Color MINT = new Color(0xd5e5d7);

    /**
     * 建立鼠标和键盘交互。
     * @param action 点击后的操作分派
     */
    CampusPanel(Consumer<String> action) {
        this.action = action;
        setPreferredSize(new Dimension(1200, 780));
        setBackground(INK);
        MouseAdapter mouse = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                String key = hit(e);
                if (!hover.equals(key)) {
                    hover = key;
                    setCursor(Cursor.getPredefinedCursor(key.isEmpty() ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
                    repaint();
                }
            }
            @Override public void mouseExited(MouseEvent e) {
                hover = "";
                repaint();
            }
            @Override public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    activate(hit(e));
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        for (String key : List.of("UP", "DOWN", "LEFT", "RIGHT", "BACK_SPACE", "F1", "SPACE", "ESCAPE")) {
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
            getActionMap().put(key, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) {
                    activate(switch (key) {
                        case "UP" -> "map:north";
                        case "DOWN" -> "map:south";
                        case "LEFT" -> "map:west";
                        case "RIGHT" -> "map:east";
                        case "F1" -> "help";
                        case "SPACE" -> "nextShot";
                        case "ESCAPE" -> repair == null ? "skipFilm" : "repair:cancel";
                        default -> "back";
                    });
                }
            });
        }
    }

    /**
     * 接收地图、方向、物品和任务按钮触发的游戏命令。
     * @param key 控件标识
     */
    void perform(String key) {
        if (key.startsWith("device:")) {
            String id = key.substring(7);
            if ("cabinet".equals(model.state.items().get(id))) {
                speaker = selected = "";
                model.log.addFirst("备份 U 盘仍锁在档案室的柜子里。");
                refresh();
                return;
            }
            if (!"bag".equals(model.state.items().get(id))) {
                speaker = selected = "";
                model.log.addFirst("需要" + LABELS.get(id) + "，可以在" + LABELS.get(model.state.items().get(id)) + "找到。");
                refresh();
                return;
            }
            key = "use " + id;
        }
        String line = key.startsWith("map:") ? "go " + key.substring(4) : key;
        boolean complete = model.state.stage() == Quest.Stage.COMPLETE;
        speaker = line.startsWith("talk ") ? line.substring(5) : "";
        spoken = motion && isShowing() && !speaker.isEmpty() ? System.nanoTime() : 0;
        GameSnapshot before = model.state;
        String direction = line.startsWith("go ") ? line.substring(3) : line.equals("back") ? returnDirection() : "";
        model.act(line);
        if (motion && !before.room().equals(model.state.room())) {
            student.arrive(direction, System.nanoTime());
        } else if (line.startsWith("go ") && before.room().equals(model.state.room())) {
            student = new Student();
        }
        entered = 0;
        portal = false;
        if (motion && isShowing()) {
            if (!model.state.room().equals(before.room())) {
                entered = System.nanoTime();
                portal = before.room().equals("gym") && line.equals("go east");
            }
            toast = "";
            if (!before.badges().equals(model.state.badges())) {
                toast = "解锁成就 · " + Arrays.stream(model.state.badges().split(" · "))
                        .filter(b -> !before.badges().contains(b)).findFirst().orElse("");
            } else if (line.startsWith("take ") && !model.state.equals(before)) {
                toast = "已拾取 · " + LABELS.get(line.substring(5));
            }
            until = System.nanoTime() + 1700000000L;
        }
        selected = "";
        if (!model.state.room().equals("archive") || !"cabinet".equals(model.state.items().get("usb"))) {
            typing = false;
        }
        ending = !complete && model.state.stage() == Quest.Stage.COMPLETE;
        if (ending) startFilm();
        else onLocation.accept(sceneLocation());
        refresh();
    }

    /** 清除旧房间的按钮，防止连续点击执行过期命令。 */
    void refresh() {
        buttons.clear();
        hover = "";
        repaint();
    }

    /**
     * 触发当前画面上的有效动作。
     * @param key 控件标识
     */
    void activate(String key) {
        if (busy || student.occupied() || !buttons.containsKey(key)) {
            return;
        }
        if (motion && walkTo(key)) return;
        dispatch(key);
    }

    /** 推算返回时的行走方向。
     * @return 上一个房间相对当前位置的方向，传送返回时使用南侧入口 */
    private String returnDirection() {
        if (!model.state.history().isEmpty()) {
            String previous = model.state.history().getLast();
            for (String dir : List.of("north","east","south","west")) {
                if (previous.equals(model.exit(model.state.room(),dir))) return dir;
            }
        }
        return "south";
    }

    /**
     * 根据按钮或出口计算脚底目标坐标，走到后再调用游戏逻辑。
     * @param key 当前命令
     * @return 是否需要等待到达
     */
    private boolean walkTo(String key) {
        int x, y = 479;
        if (key.startsWith("map:") || key.equals("back")) {
            String direction = key.equals("back") ? returnDirection() : key.substring(4);
            x = switch (direction) {
                case "east" -> 819;
                case "west" -> 24;
                default -> 354;
            };
            if (direction.equals("north")) y = 331;
            if (direction.equals("south")) y = 596;
        } else if (key.startsWith("talk ")) {
            x = model.state.room().equals("outside") ? 568 : 221;
            y = 518;
        } else if (key.startsWith("take ") || key.startsWith("device:") || key.equals("cabinet") && !typing) {
            x = (int)buttons.get(key).getCenterX();
            if (key.startsWith("take ")) {
                x = Math.clamp(x, model.state.room().equals("outside") ? 52 : 195,
                        model.state.room().equals("outside") ? 580 : 786);
            } else {
                x = key.equals("cabinet") ? 743 : x-74;
            }
        } else return false;
        student.walk(key,x,y,System.nanoTime());
        return true;
    }

    /**
     * 在原地操作，或执行已经抵达目标的命令。
     * @param key 控件标识
     */
    private void dispatch(String key) {
        if (repair != null) {
            repairInput(key);
        } else if ((key.equals("device:toolkit") || key.equals("use toolkit"))
                && model.state.room().equals("server")
                && List.of("toolkit","fuse","cable").stream().allMatch(id -> "bag".equals(model.state.items().get(id)))) {
            repair = new RepairBoard();
            attempted = false;
            selected = "";
            refresh();
        } else if (key.equals("nextShot") || key.equals("skipFilm")) {
            nextShot(key.equals("skipFilm"));
        } else if (key.equals("skip")) {
            spoken = 0;
            refresh();
        } else if (key.startsWith("slot:")) {
            selected = key.substring(5);
            refresh();
        } else if (key.equals("cabinet")) {
            typing = !typing;
            digits = "";
            refresh();
        } else if (key.startsWith("digit:")) {
            if (digits.length() < 4) {
                digits += key.substring(6);
            }
            refresh();
        } else if (key.equals("erase")) {
            digits = "";
            refresh();
        } else if (key.equals("submit")) {
            String code = digits;
            digits = "";
            action.accept("open " + code);
        } else if (key.startsWith("page")) {
            selected = "";
            pages[key.equals("page0") ? 0 : 1]++;
            refresh();
        } else {
            digits = "";
            Arrays.fill(pages, 0);
            action.accept(key);
        }
    }

    /**
     * 自检通过后将一次维修交给游戏引擎，仍由引擎核对房间和背包。
     * @param now 当前时刻
     */
    private void finishRepair(long now) {
        if (repair.finish(now,motion)) {
            repair = null;
            Arrays.fill(pages,0);
            action.accept("use toolkit");
        }
    }

    /**
     * 操作接线板。退出或重置只丢弃临时接线。
     * @param key 面板按钮
     */
    private void repairInput(String key) {
        if (key.equals("repair:cancel")) {
            repair = null;
        } else if (key.equals("repair:reset")) {
            repair = new RepairBoard();
            attempted = false;
        } else if (key.equals("repair:fuse")) {
            repair.install();
            attempted = false;
        } else if (key.startsWith("tile:")) {
            repair.rotate(Integer.parseInt(key.substring(5)));
            attempted = false;
        } else if (key.equals("repair:test")) {
            long now = System.nanoTime();
            attempted = true;
            repair.start(now);
            finishRepair(now);
        }
        refresh();
    }

    /**
     * 计算适配窗口的等比缩放。
     * @return 缩放倍数
     */
    private double scale() {
        return Math.min(getWidth() / 1200.0, getHeight() / 780.0);
    }

    /**
     * 将屏幕坐标转换为设计坐标。
     * @param e 鼠标事件
     * @return 命中的操作标识，未命中时为空串
     */
    private String hit(MouseEvent e) {
        double x = (e.getX() - getWidth() / 2.0) / scale() + 600;
        double y = (e.getY() - getHeight() / 2.0) / scale() + 390;
        for (var entry : buttons.entrySet()) {
            if (entry.getValue().contains(x, y)) {
                return entry.getKey();
            }
        }
        return "";
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        g = (Graphics2D) graphics.create();
        g.translate(getWidth() / 2.0, getHeight() / 2.0);
        g.scale(scale(), scale());
        g.translate(-600, -390);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        buttons.clear();
        if (active != model) {
            active = model;
            repair = null;
            student = new Student();
            entered = until = spoken = 0;
            typing = false;
            speaker = selected = digits = hover = "";
            Arrays.fill(pages, 0);
        }
        if (shot >= 0) {
            film();
        } else if (model == null || ending) {
            cover();
        } else {
            play();
            if (repair != null) repairPanel();
        }
        if (busy) {
            rect(0, 0, 1200, 780, new Color(10, 25, 30, 150), 0);
            text("正在读取或保存进度…", 600, 390, 24, PAPER, true, 480);
        }
        g.dispose();
    }

    /**
     * 让画面和环境声共享同一个地点。
     * @return 当前镜头、传送场景或玩家所在地
     */
    String sceneLocation() {
        if (shot >= 0) return ending ? (shot == 0 ? "server" : "lab") : (shot == 2 ? "lab" : "outside");
        if (model == null) return "";
        return portal ? "portal" : model.state.room();
    }

    /** 校门来信和实验曲线恢复各分三个镜头。 */
    private void film() {
        double progress = motion ? Math.clamp((System.nanoTime()-cut)/4200000000.0, 0, 1) : 1;
        String place = sceneLocation();
        int zoom = (int)(progress*28);
        scene(place, -zoom, -102-zoom/2, 1200+2*zoom, 768+zoom);
        rect(0,0,1200,601,new Color(8,17,35,shot == 1 ? 121 : 35),0);
        rect(0,0,1200,68,INK,0);
        text(ending ? "终章    /    最后一组读数" : "序章    /    来自实验室的消息",38,44,22,GOLD,false,710);
        button("skipFilm","跳过演出  Esc",993,14,169,40,MINT);
        if (shot == 1 && !ending) {
            int y = 172 + (int)(Math.max(0,1-progress*5)*45);
            rect(307,y,586,244,INK,28);
            rect(316,y+9,568,226,PAPER,20);
            Portrait.draw(g,"professor",350,y+35,4);
            text("教授",444,y+68,22,JADE,false,130);
            text("刚刚",767,y+66,16,MUTED,false,90);
            text("你还在学校吗？实验室出了点状况。",444,y+119,21,INK,false,415);
            text("方便的话，来一趟实验室吧。",444,y+161,21,INK,false,415);
            rect(558,y+212,84,5,MUTED,5);
        } else if (shot == 1) {
            rect(242,150,716,302,INK,16);
            text("实验记录    /    备份校验",276,198,22,GOLD,false,410);
            for (int i=0;i<6;i++) rect(277,235+32*i,646,1,MUTED,0);
            int last = 350;
            int points = (int)(Math.min(1,progress*1.6)*161);
            g.setColor(new Color(0x7be7ca));
            g.setStroke(new BasicStroke(4));
            for (int i=1;i<=points;i++) {
                int y = (int)(350-0.44*i-31*Math.sin(i*0.12)-13*Math.sin(i*0.34));
                g.drawLine(277+4*i-4,last,277+4*i,y);
                last = y;
            }
            g.setStroke(new BasicStroke(1));
            text(points == 161 ? "校验完成" : "读取中…",800,198,18,MINT,false,130);
        }
        rect(0,600,1200,180,INK,0);
        rect(0,600,1200,4,MUTED,0);
        rect(0,600,(int)(400*(shot+progress)),4,GOLD,0);
        String[] lines = ending
                ? new String[]{"机房里，最后一盏故障灯熄灭了。", "屏幕上的曲线一点点延伸，直到最后一个采样点。",
                        "“就是这条曲线！明天的演示有着落了。谢谢你。”"}
                : new String[]{"傍晚，你正准备离开校园。口袋里的手机突然震了一下。", "离明早的实验演示，只剩一个晚上。",
                        "昨晚的实验读数全不见了。去校门南边的实验室，问问教授吧。"};
        if (ending && shot == 2) Portrait.draw(g,"professor",48,639,5);
        int x = ending && shot == 2 ? 158 : 48;
        text(ending && shot == 2 ? "教授" : LABELS.get(place),x,663,20,GOLD,false,360);
        text(lines[shot],x,720,24,PAPER,false,915-x);
        button("nextShot",shot < 2 ? "继续  空格" : ending ? "查看调查结果" : "进入校园",952,661,204,58,GOLD);
    }

    /** 绘制标题画面或通关总结。 */
    private void cover() {
        scene("outside", 0, -124, 1200, 768);
        rect(0, 480, 1200, 300, INK, 0);
        rect(0, 477, 1200, 5, GOLD, 0);
        rect(36, 36, 182, 38, INK, 12);
        text("校园探险  /  ZUUL", 127, 62, 17, PAPER, true, 165);
        text(ending ? "实验数据已恢复" : "消失的实验数据", 600, 555, 44, PAPER, true, 800);
        String subtitle = "演示在即，实验室一夜的读数却不见了。去找教授问问吧。";
        if (ending) {
            GameSnapshot s = model.state;
            subtitle = "探索 " + s.visited().size() + " / 12 个地点    ·    成就 "
                    + s.badges();
        }
        text(subtitle, 600, 599, 19, MINT, true, 950);
        button(ending ? "continue" : "new", ending ? "继续探索" : "开始调查", 334, 643, 252, 60, GOLD);
        button(ending ? "quit" : "load", ending ? "退出游戏" : "读取存档", 614, 643, 252, 60, PAPER);
        button("settings", "设置", 1066, 710, 100, 42, MINT);
    }

    /** 绘制地点、任务、反馈与操作面板。 */
    private void play() {
        GameSnapshot s = model.state;
        rect(0, 0, 1200, 780, new Color(0x111f2e), 0);
        rect(0, 0, 1200, 64, INK, 0);
        text("校园探险", 28, 46, 26, GOLD, false, 130);
        text("消失的实验数据", 165, 45, 19, PAPER, false, 200);
        text(s.name() + "   ·   已探索 " + s.visited().size() + "/12", 394, 45, 17, MINT, false, 257);
        int x = 672;
        for (String pair : List.of("log 日志", "help 帮助", "settings 设置", "save 存档", "load 读档", "quit 退出")) {
            String[] parts = pair.split(" ");
            button(parts[0], parts[1], x, 12, 77, 40, x == 927 ? GOLD : MINT);
            x += 85;
        }
        scene(s.room(), 12, 76, 824, 528);
        rect(28, 92, 144, 42, INK, 6);
        text(LABELS.get(s.room()), 100, 121, 20, GOLD, true, 126);
        landmarks();
        ambient();
        student.draw(g,motion ? System.nanoTime() : 0);
        actors();
        pickups();
        overlay();
        map();
        mission();
        bag();
        dialogue();
    }

    @Override public void addNotify() {
        super.addNotify();
        if (motion) pulse.start();
    }

    @Override public void removeNotify() {
        pulse.stop();
        super.removeNotify();
    }

    /**
     * 切换动效，关闭时立即结束过渡。
     * @param enabled 是否启用
     */
    void setMotion(boolean enabled) {
        motion = enabled;
        if (!enabled) student = new Student();
        portal = false;
        entered = until = spoken = 0;
        if (enabled && isDisplayable()) pulse.start();
        else pulse.stop();
        repaint();
    }

    /** 位置固定的标识和随调查进度变化的设备。 */
    private void landmarks() {
        GameSnapshot s = model.state;
        boolean restored = s.stage() == Quest.Stage.RESTORED || s.stage() == Quest.Stage.COMPLETE;
        Color cyan = new Color(0x80f5d3);
        Color fault = new Color(0xff9577);
        switch (s.room()) {
            case "outside" -> {
                rect(637,277,146,36,INK,3);
                rect(641,281,138,2,GOLD,0);
                text("校园值班室",710,304,16,GOLD,true,126);
            }
            case "gym" -> {
                text("主队    08 : 06    客队",424,144,19,GOLD,true,191);
                text("第 2 节",424,164,13,PAPER,true,121);
            }
            case "pub" -> text("暮 色  ·  校 园 酒 吧",424,198,22,new Color(0xffb5be),true,224);
            case "theater" -> text("18 : --",552,321,18,GOLD,true,92);
            case "library" -> {
                for (int i=0;i<4;i++) {
                    int x = new int[]{43,212,536,704}[i];
                    rect(x,197,97,28,INK,4);
                    text("书架  0"+(i+1),x+48,217,15,GOLD,true,92);
                }
            }
            case "office" -> {
                rect(714,320,27,7,s.unlocked() ? cyan : fault,3);
                if (s.unlocked()) text("已解锁",705,286,16,cyan,true,89);
            }
            case "archive" -> {
                if (!"cabinet".equals(s.items().get("usb"))) {
                    rect(354,262,140,53,INK,0);
                    rect(347,297,154,38,new Color(0x94a6a0),2);
                    rect(393,308,60,7,PAPER,0);
                    text("已开启",424,287,15,cyan,true,100);
                }
                if (motion) {
                    long t = System.nanoTime()/90000000L;
                    for (int i=0;i<32;i++) {
                        int x=40+i*24+(int)(13*Math.sin(t*0.05+i));
                        int y=150+Math.floorMod(t+79*i,263);
                        rect(x,y,3,3,new Color(255,223,160,130),0);
                    }
                }
            }
            case "lab", "server" -> {
                boolean lab = s.room().equals("lab");
                int x = lab ? 338 : 389;
                rect(x,295,160,87,new Color(0x122f43),0);
                if (restored) {
                    text("数据已恢复",x+80,320,16,cyan,true,148);
                    g.setColor(cyan);
                    for (int i=0;i<135;i++) {
                        int height=(int)(11*Math.sin(i*0.13)+5*Math.cos(i*0.34));
                        g.fillRect(x+12+i,359-i/9+height,2,3);
                    }
                } else if (lab) {
                    text("读数丢失",x+80,344,18,fault,true,138);
                }
            }
            default -> { }
        }
    }

    /** 根据地点和维修状态绘制动态细节。 */
    private void ambient() {
        long tick = motion ? System.nanoTime()/65000000L : 0;
        if (model.state.room().equals("garden") && motion) {
            for (int i=0; i<17; i++) {
                int x = 56 + i*45 + (int)(26*Math.sin(tick*0.08+i));
                int y = 90 + Math.floorMod(tick*(2+i%3)+i*131, 481);
                rect(x,y,9,4,GOLD,0);
                rect(x+4,y-3,5,4,new Color(0xe17946),0);
            }
        } else if (model.state.room().equals("server")) {
            boolean online = "installed".equals(model.state.items().get("fuse"));
            if (online && motion) {
                for (int cx : new int[]{74,774}) {
                    g.setColor(new Color(0x182839));
                    g.fillOval(cx-34,288,68,68);
                    g.setColor(new Color(0x6997a9));
                    for (int blade=0;blade<5;blade++) {
                        g.fillArc(cx-30,292,60,60,(int)(tick*7%360)+blade*72,38);
                    }
                    rect(cx-7,315,14,14,INK,14);
                }
            }
            for (int i=0; i<7; i++) {
                int x = 96 + i*119;
                if ((tick/6+i)%3 != 0 || !motion) {
                    rect(x, 213, 11, 5, online ? new Color(0x69ffcc) : new Color(0xff704a), 0);
                }
            }
        }
    }

    /** 使用单调时钟计算渐变，避免在事件线程等待。 */
    private void overlay() {
        if (!motion) return;
        long now = System.nanoTime();
        long ms = (now-entered)/1000000;
        if (entered != 0 && ms < (portal ? 720 : 260)) {
            if (portal) {
                Composite saved = g.getComposite();
                g.setComposite(AlphaComposite.SrcOver.derive(Math.min(1f,(720-ms)/350f)));
                scene("portal",12,76,824,528);
                g.setComposite(saved);
            } else {
                rect(12,76,824,528,new Color(14,24,40,(int)(160*(260-ms)/260)),0);
            }
        }
        if (!toast.isEmpty() && now < until) {
            int y = 94 + (int)Math.max(0, (until-now)/10000000-154);
            rect(574,y,240,42,INK,8);
            text(toast,694,y+28,17,GOLD,true,223);
        }
    }

    /** 对话人物与设备使用场景坐标。 */
    private void actors() {
        GameSnapshot s = model.state;
        Npc npc = Npc.at(model.game.world(), model.game.world().room(s.room()));
        if (npc != null) {
            String key = "talk " + npc.id;
            int x = s.room().equals("outside") ? 651 : 46;
            int y = s.room().equals("outside") ? 386 : 393;
            rect(x-8, y+130, 110, 13, new Color(20, 15, 35, 125), 12);
            Portrait.draw(g, npc.id, x, y, 6);
            rect(x-22, y-47, 140, 39, hover.equals(key) ? PAPER : GOLD, 8);
            text(LABELS.get(npc.id) + " · 交谈", x+48, y-21, 17, INK, true, 132);
            buttons.put(key, new Rectangle(x-22, y-47, 140, 188));
        }
        if (s.room().equals("archive") && s.items().get("usb").equals("cabinet")) {
            button("cabinet", typing ? "收起键盘" : "检查档案柜", 348, 153, 156, 40, GOLD);
            if (typing) keypad(s);
            else buttons.put("cabinet", new Rectangle(345, 153, 161, 266));
        } else if (s.room().equals("server")) {
            boolean fixed = "installed".equals(s.items().get("fuse"));
            rect(126, 138, 596, 44, INK, 8);
            text(fixed ? "已上线" : "待维修", 140, 167, 18, GOLD, false, 90);
            int col = 235;
            for (String id : List.of("toolkit", "fuse", "cable", "usb")) {
                boolean ready = "bag".equals(s.items().get(id)) || (fixed && !id.equals("usb"));
                text((ready ? "● " : "○ ") + LABELS.get(id), col, 167, 16, ready ? MINT : GOLD, false, 115);
                col += 120;
            }
            if (s.stage() != Quest.Stage.RESTORED && s.stage() != Quest.Stage.COMPLETE) {
                device(fixed ? "usb" : "toolkit", fixed ? "恢复备份" : "维修服务器", 391, 315);
            }
        } else if (s.room().equals("office") && !s.unlocked()) {
            device("card", "刷门禁卡", 630, 307);
        }
    }

    /**
     * 设备复用背包操作，在材料不足时提供提示。
     * @param id 需要的物品
     * @param title 操作
     * @param x 左边
     * @param y 顶端
     */
    private void device(String id, String title, int x, int y) {
        boolean ready = "bag".equals(model.state.items().get(id));
        String key = "device:" + id;
        button(key, ready ? title : "需要" + LABELS.get(id), x, y, 153, 42, ready ? GOLD : MINT);
        buttons.put(key, new Rectangle(x-10, y-38, 173, 117));
    }

    /** 物品按房间归属绘制，丢下的物品也可以再次拾取。 */
    private void pickups() {
        List<Item> floor = model.game.visibleItems(false);
        int page = pages[0] % Math.max(1, (floor.size()+5)/6);
        if (floor.size() > 6) button("page0", "更多物品 >", 372, 438, 140, 38, PAPER);
        int[] anchors = model.state.room().equals("outside")
                ? new int[]{336, 538, 134, 437, 235, 33}
                : new int[]{388, 592, 184, 490, 694, 286};
        for (int i = 0; i < 6 && page*6+i < floor.size(); i++) {
            Item item = floor.get(page*6+i);
            String id = item.id();
            String key = "take " + id;
            int x = anchors[i], y = 483 + (i%2)*20;
            boolean hot = hover.equals(key);
            rect(x+10, y+42, 70, 11, new Color(0,0,0,100), 10);
            rect(x+19, y, 52, 52, hot ? GOLD : PAPER, 12);
            rect(x+22, y+3, 46, 46, hot ? PAPER : MINT, 8);
            icon(id, x+27, y+8, 3);
            rect(x, y+55, 90, 31, hot ? GOLD : INK, 6);
            text(LABELS.get(id), x+45, y+77, 15, hot ? INK : PAPER, true, 85);
            buttons.put(key, new Rectangle(x, y, 90, 86));
        }
    }

    /** 小地图仅对真实出口绑定移动操作。 */
    private void map() {
        rect(848, 76, 340, 256, INK, 10);
        text("校园地图", 865, 107, 19, GOLD, false, 120);
        if (!model.state.history().isEmpty()) button("back", "原路返回", 1066, 84, 107, 32, MINT);
        var labels = model.discoveredMap();
        Map<String, Point> points = new LinkedHashMap<>();
        for (int row = 0; row < GRID.length; row++) {
            for (int col = 0; col < GRID[row].length; col++) {
                String room = GRID[row][col];
                if (labels.containsKey(room)) points.put(room, new Point(890+64*col, 144+49*row));
            }
        }
        Stroke saved = g.getStroke();
        g.setStroke(new BasicStroke(3));
        g.setColor(new Color(0x66878d));
        for (String room : model.state.visited()) {
            Point from = points.get(room);
            for (String dir : List.of("north", "east", "south", "west")) {
                Point to = points.get(model.exit(room, dir));
                if (to != null) g.drawLine(from.x, from.y, to.x, to.y);
            }
        }
        g.setStroke(saved);
        text("浅绿可走  ·  ? 待探索", 866, 149, 15, MINT, false, 208);
        points.forEach((id, p) -> {
            boolean here = id.equals(model.state.room());
            boolean seen = model.state.visited().contains(id);
            String name = labels.get(id);
            boolean locked = id.equals("server") && !model.state.unlocked();
            Color fill = here ? GOLD : seen ? new Color(0x35616a) : new Color(0x283f52);
            for (String dir : List.of("north", "east", "south", "west")) {
                if (id.equals(model.exit(model.state.room(), dir))) {
                    buttons.put("map:" + dir, new Rectangle(p.x-29, p.y-17, 58, 34));
                    if (!seen) name = LABELS.get(dir) + " ?";
                    fill = hover.equals("map:"+dir) ? PAPER : MINT;
                }
            }
            if (here && motion) {
                int alpha = 94 + (int) (65 * Math.sin(System.nanoTime() / 330000000.0));
                rect(p.x-32, p.y-21, 64, 42, new Color(255,202,104,alpha), 12);
            }
            rect(p.x-29, p.y-17, 58, 34, fill, 8);
            Color ink = here || fill == MINT || fill == PAPER ? INK : seen ? PAPER : new Color(0xacc0c4);
            text(name, p.x, p.y+6, seen ? 15 : 17, ink, true, 54);
            if (seen && !here) rect(p.x-6, p.y+13, 12, 2, fill == MINT || fill == PAPER ? JADE : GOLD, 0);
            if (locked) {
                rect(p.x+16, p.y-21, 10, 12, GOLD, 8);
                rect(p.x+18, p.y-19, 6, 7, INK, 5);
                rect(p.x+14, p.y-15, 14, 10, GOLD, 2);
            }
        });
    }

    /** 维修时只保留接线板的操作区域，避免误触背后的地图和背包。 */
    private void repairPanel() {
        buttons.clear();
        Color live = new Color(0x65efc6);
        Color dark = new Color(0x102334);
        Color steel = new Color(0x314d61);
        rect(0,0,1200,780,new Color(3,11,23,207),0);
        rect(100,65,1000,650,steel,24);
        rect(103,68,994,644,INK,22);
        rect(127,147,946,2,steel,0);
        text("服务器维修终端",148,121,28,PAPER,false,320);
        text("机房    /    03 号机柜",439,120,16,MINT,false,290);
        button("repair:cancel","退出维修  Esc",884,88,172,42,MINT);
        rect(137,169,547,501,dark,14);
        text("网络配线板",162,207,19,GOLD,false,182);
        text("点击接线片，顺时针旋转 90°",407,205,16,MINT,false,258);
        int liveCells = repair.live();
        Color source = repair.powered() ? live : MUTED;
        Color target = repair.connected() ? live : MUTED;
        text("输入",182,284,16,PAPER,true,65);
        text("输出",639,520,16,PAPER,true,65);
        rect(208,274,34,10,source,3);
        rect(578,510,34,10,target,3);
        for (int i=0;i<9;i++) {
            int x=242+(i%3)*118, y=226+(i/3)*118;
            boolean on = (liveCells & (1<<i)) != 0;
            String key = "tile:"+i;
            if (!repair.checking()) buttons.put(key,new Rectangle(x,y,106,106));
            rect(x,y,106,106,hover.equals(key) ? GOLD : on ? JADE : steel,12);
            rect(x+3,y+3,100,100,on ? new Color(0x164d4c) : INK,10);
            int ports = repair.ports(i);
            Color wire = on ? live : new Color(0x95abb9);
            if ((ports&1)!=0) rect(x+47,y-6,12,59,wire,0);
            if ((ports&2)!=0) rect(x+53,y+47,59,12,wire,0);
            if ((ports&4)!=0) rect(x+47,y+53,12,59,wire,0);
            if ((ports&8)!=0) rect(x-6,y+47,59,12,wire,0);
            rect(x+39,y+39,28,28,wire,28);
            rect(x+45,y+45,16,16,dark,16);
            if (on) rect(x+49,y+49,8,8,live,8);
        }
        text("亮色线路已通电。把左上角的输入接到右下角的输出。",410,631,16,MINT,true,507);
        text("01    电源模块",720,205,21,PAPER,false,263);
        rect(720,226,332,62,dark,10);
        rect(743,250,38,12,MUTED,2);
        rect(826,250,38,12,MUTED,2);
        rect(772,237,13,38,GOLD,3);
        rect(824,237,13,38,GOLD,3);
        if (repair.powered()) {
            rect(785,245,39,22,MINT,4);
            rect(785,254,39,4,JADE,2);
        }
        text(repair.powered() ? "已供电" : "缺保险丝",950,264,18,repair.powered() ? live : GOLD,true,134);
        if (!repair.powered()) button("repair:fuse","安装保险丝",720,300,332,45,GOLD);
        else text("保险丝已就位",886,330,17,live,true,318);
        text("02    网络连接",720,393,21,PAPER,false,246);
        text(repair.connected() ? "已接通" : "未接通",1005,393,16,repair.connected() ? live : GOLD,true,95);
        text("03    启动自检",720,463,21,PAPER,false,246);
        if (repair.checking()) {
            double progress = repair.progress(System.nanoTime());
            rect(720,495,332,10,dark,6);
            rect(720,495,(int)(332*progress),10,live,6);
            text(progress<0.45 ? "正在检测供电…" : "正在检查网络连接…",720,551,18,live,false,324);
        } else {
            String tip = !repair.powered() ? "先安装保险丝，再检查线路。"
                    : !repair.connected() ? "旋转接线片，沿亮线查找断点。" : "线路已接通，可以启动自检。";
            text(tip,720,508,17,attempted ? GOLD : MINT,false,332);
            text(attempted ? "自检未通过，材料仍在背包中。" : "自检成功后才会消耗保险丝和网线。",
                    720,545,15,attempted ? GOLD : MINT,false,332);
            button("repair:reset","重置",720,596,97,55,MINT);
            button("repair:test","启动自检",829,596,223,55,repair.connected() ? GOLD : MINT);
        }
    }

    /** 当前调查目标。 */
    private void mission() {
        rect(848, 344, 340, 104, INK, 10);
        text("当前任务", 865, 380, 19, GOLD, false, 128);
        boolean done = model.state.stage() == Quest.Stage.COMPLETE;
        button(done ? "summary" : "task", done ? "通关记录" : "任务提示", 1066, 355, 107, 34, GOLD);
        text(model.objective(), 865, 423, 17, PAPER, false, 309);
    }

    /** 显示背包、选中物品以及可用动作。 */
    private void bag() {
        List<Item> items = model.game.visibleItems(true);
        int weight = items.stream().mapToInt(Item::weight).sum();
        int limit = model.state.capacity();
        rect(848, 460, 340, 308, INK, 10);
        text("背包", 865, 494, 19, GOLD, false, 62);
        text(weight + " / " + limit, 925, 493, 16, MINT, false, 76);
        rect(865, 508, 306, 6, MUTED, 4);
        rect(865, 508, 306*weight/limit, 6, weight == limit ? GOLD : MINT, 4);
        if (!items.isEmpty()) button("drop all", "全放下", 1090, 470, 82, 32, MINT);
        int page = pages[1] % Math.max(1, (items.size()+9)/10);
        if (items.size()>10) button("page1", (page+1)+"/2 >", 1007, 470, 76, 32, MINT);
        for (int i=0; i<10; i++) {
            int x=863+i%5*63, y=528+i/5*77;
            rect(x, y, 57, 70, new Color(0x293f50), 8);
            if (page*10+i >= items.size()) continue;
            String id = items.get(page*10+i).id();
            rect(x, y, 57, 70, selected.equals(id) ? GOLD : hover.equals("slot:"+id) ? PAPER : MINT, 8);
            icon(id, x+11, y+6, 3);
            text(LABELS.get(id), x+29, y+61, 14, INK, true, 53);
            buttons.put("slot:"+id, new Rectangle(x,y,57,70));
        }
        if (selected.isEmpty()) {
            text(items.isEmpty() ? "点击场景中的物品拾取" : "选中物品后可使用或放下", 1018, 728, 16, MINT, true, 310);
        } else {
            button("info:"+selected, "详情", 864, 701, 90, 45, MINT);
            if (Set.of("usb", "card", "cookie", "toolkit").contains(selected)) {
                boolean eat = selected.equals("cookie");
                button(eat ? "eat cookie" : "use "+selected, eat ? "食用" : "使用", 968, 701, 100, 45, GOLD);
            }
            button("drop "+selected, "放下", 1082, 701, 90, 45, MINT);
        }
    }

    /** 对话和悬停说明共用下方区域，不修改调查记录。 */
    private void dialogue() {
        rect(12, 616, 824, 152, INK, 10);
        String id = hover.startsWith("take ") || hover.startsWith("slot:") ? hover.substring(5) : selected;
        if (!id.isEmpty()) {
            Item item = model.game.visibleItems(!hover.startsWith("take ")).stream()
                    .filter(i -> i.id().equals(id)).findFirst().orElseThrow();
            text(LABELS.get(id)+"   ·   重量 "+item.weight(), 42, 658, 20, GOLD, false, 650);
            text(model.description(id), 42, 702, 19, PAPER, false, 747);
            text(hover.startsWith("take ") ? "点击拾取" : "在背包中选择操作", 42, 742, 16, MINT, false, 520);
            return;
        }
        int x = speaker.isEmpty() ? 42 : 148;
        if (!speaker.isEmpty()) Portrait.draw(g, speaker, 41, 635, 5);
        text(speaker.isEmpty() ? "调查记录" : LABELS.get(speaker), x, 658, 19, GOLD, false, 220);
        String line = model.log.getFirst();
        if (!speaker.isEmpty()) line = line.replaceFirst("^" + LABELS.get(speaker) + "[说问]，", "");
        if (!speaker.isEmpty() && spoken != 0) {
            long count = 1 + (System.nanoTime()-spoken)/42000000L;
            if (count < line.length()) {
                line = line.substring(0, (int)count);
                buttons.put("skip", new Rectangle(12,616,824,152));
                text("点击显示全文", 726, 655, 15, MINT, true, 175);
            }
        }
        text(line, x, 704, 20, PAPER, false, 807-x);
        if (model.log.size()>1) text(model.log.get(1), x, 743, 16, new Color(0xa0b9c1), false, 807-x);
    }

    /**
     * 按像素边缘缩放缓存场景。
     * @param id 房间
     * @param x 左
     * @param y 上
     * @param w 宽
     * @param h 高
     */
    private void scene(String id, int x, int y, int w, int h) {
        g.drawImage(scenes.computeIfAbsent(id, k -> new CampusArt(k).image()), x, y, w, h, null);
    }

    /**
     * 画圆角块。
     * @param x 左
     * @param y 上
     * @param w 宽
     * @param h 高
     * @param color 颜色
     * @param arc 圆角直径
     */
    private void rect(int x, int y, int w, int h, Color color, int arc) {
        g.setColor(color);
        g.fillRoundRect(x, y, w, h, arc, arc);
    }

    /**
     * 长文本缩小到可用宽度，避免姓名和对话越界。
     * @param value 文本
     * @param x 水平参考点
     * @param y 基线
     * @param size 字号
     * @param color 前景色
     * @param center 是否居中
     * @param width 最大宽度
     */
    private void text(String value, int x, int y, int size, Color color, boolean center, int width) {
        int pt = size + (large ? 3 : 0);
        do {
            g.setFont(new Font("Microsoft YaHei", size >= 18 ? Font.BOLD : Font.PLAIN, pt--));
        } while (g.getFontMetrics().stringWidth(value) > width && pt > 8);
        g.setColor(color);
        g.drawString(value, center ? x - g.getFontMetrics().stringWidth(value) / 2 : x, y);
    }

    /**
     * 按钮和命中矩形使用同一组坐标。
     * @param id 操作标识
     * @param title 中文标题
     * @param x 左
     * @param y 上
     * @param w 宽
     * @param h 高
     * @param color 背景
     */
    private void button(String id, String title, int x, int y, int w, int h, Color color) {
        buttons.put(id, new Rectangle(x, y, w, h));
        rect(x, y, w, h, hover.equals(id) ? color.darker() : color, 14);
        text(title, x + w / 2, y + h / 2 + 6, h > 45 ? 19 : 16,
                color == JADE ? Color.WHITE : INK, true, w - 12);
    }

    /**
     * 物品图标按 12 格绘制，放大时与场景保持相同的像素边缘。
     * @param id 物品标识
     * @param x 左
     * @param y 上
     * @param zoom 像素倍率
     */
    private void icon(String id, int x, int y, int zoom) {
        Graphics2D p = (Graphics2D) g.create();
        p.translate(x, y);
        p.scale(zoom, zoom);
        p.setColor(INK);
        Color clay = new Color(0xc86a40);
        switch (id) {
            case "whistle" -> {
                p.setColor(clay);
                p.fillOval(0, 4, 8, 8);
                p.fillRect(5, 3, 7, 4);
                p.setColor(INK);
                p.fillOval(2, 6, 4, 4);
                p.fillRect(7, 3, 2, 2);
            }
            case "toolkit" -> {
                p.drawRect(4, 1, 4, 4);
                p.setColor(clay);
                p.fillRect(0, 4, 12, 7);
                p.setColor(INK);
                p.fillRect(0, 6, 12, 1);
                p.setColor(GOLD);
                p.fillRect(5, 6, 2, 2);
            }
            case "fuse" -> {
                p.fillRect(0, 4, 12, 5);
                p.setColor(MINT);
                p.fillRect(2, 4, 8, 5);
                p.setColor(clay);
                p.fillRect(2, 6, 8, 1);
            }
            case "card", "letter" -> {
                p.fillRect(0, 2, 12, 9);
                p.setColor(id.equals("card") ? GOLD : PAPER);
                p.fillRect(1, 3, 10, 7);
                p.setColor(INK);
                p.fillRect(1, 4, 10, 2);
                p.fillRect(7, 8, 3, 1);
            }
            case "usb" -> {
                p.fillRect(4, 0, 5, 6);
                p.setColor(MINT);
                p.fillRect(5, 1, 3, 3);
                p.setColor(JADE);
                p.fillRect(3, 4, 7, 8);
                p.setColor(GOLD);
                p.fillRect(5, 8, 3, 1);
            }
            case "camera" -> {
                p.fillRect(0, 3, 12, 8);
                p.fillRect(3, 1, 5, 2);
                p.setColor(GOLD);
                p.fillRect(1, 4, 2, 1);
                p.setColor(MINT);
                p.fillOval(4, 4, 6, 6);
                p.setColor(JADE);
                p.fillOval(5, 5, 4, 4);
            }
            case "tripod" -> {
                p.fillRect(3, 0, 6, 3);
                p.fillRect(5, 3, 2, 9);
                for (int i = 0; i < 5; i++) {
                    p.fillRect(4 - i, 2 + i * 2, 2, 2);
                    p.fillRect(6 + i, 2 + i * 2, 2, 2);
                }
            }
            case "cookie", "ball" -> {
                p.setColor(clay);
                p.fillOval(0, 0, 12, 12);
                if (id.equals("cookie")) {
                    p.setColor(GOLD);
                    p.fillOval(1, 1, 10, 10);
                    p.setColor(INK);
                    p.fillRect(3, 4, 2, 2);
                    p.fillRect(7, 3, 2, 2);
                    p.fillRect(6, 8, 2, 2);
                } else {
                    p.setColor(INK);
                    p.fillRect(5, 0, 1, 12);
                    p.fillRect(0, 5, 12, 1);
                }
            }
            case "mug", "cable" -> {
                p.drawRect(7, 4, 4, 4);
                p.setColor(JADE);
                if (id.equals("mug")) {
                    p.fillRect(1, 3, 8, 8);
                } else {
                    p.drawOval(0, 1, 9, 9);
                    p.drawOval(2, 3, 5, 5);
                }
            }
            case "lamp", "leaf" -> {
                p.fillRect(5, 5, 2, 7);
                p.setColor(id.equals("lamp") ? GOLD : JADE);
                p.fillRect(3, 1, 6, 6);
                p.fillRect(1, 4, 10, 4);
            }
            case "pen", "chalk" -> {
                p.setColor(id.equals("pen") ? INK : new Color(0x8db8c1));
                for (int i = 1; i < 10; i++) {
                    p.fillRect(i, 10 - i, 2, 3);
                }
            }
            default -> {
                p.setColor(id.equals("book") ? clay : GOLD);
                p.fillRect(1, 1, 10, 10);
                p.setColor(INK);
                p.fillRect(2, 1, 1, 10);
                p.fillRect(5, 4, 4, 1);
            }
        }
        p.dispose();
    }

    /**
     * 柜门上的四位时间锁。读档后根据到访记录重建已知线索。
     * @param state 当前进度
     */
    private void keypad(GameSnapshot state) {
        rect(95, 210, 598, 222, INK, 20);
        text("档案柜  /  停电时刻", 119, 247, 21, GOLD, false, 240);
        text("24 小时制", 375, 246, 17, PAPER, false, 105);
        for (int i = 0; i < 4; i++) {
            int x = 482 + 40 * i + (i >= 2 ? 20 : 0);
            rect(x, 219, 34, 39, i == digits.length() ? GOLD : MINT, 9);
            text(i < digits.length() ? digits.substring(i, i + 1) : "·", x + 17, 247, 21, INK, true, 30);
        }
        text(":", 569, 246, 22, GOLD, true, 15);
        text(state.visited().contains("theater") ? "教室 · 傍晚六点" : "教室 · 待调查",
                121, 281, 17, MINT, false, 245);
        text(state.visited().contains("garden") ? "花园 · 分钟数是七个六相加" : "花园 · 待调查",
                377, 281, 17, MINT, false, 280);
        for (int i = 0; i < 10; i++) {
            button("digit:" + i, Integer.toString(i), 120 + i * 55, 298, 48, 46, PAPER);
        }
        button("erase", "清空", 120, 363, 185, 48, MINT);
        if (digits.length() == 4) {
            button("submit", "打开柜门", 320, 363, 342, 48, GOLD);
        } else {
            text("输入四位数后可开柜", 490, 396, 17, PAPER, true, 315);
        }
    }
}
