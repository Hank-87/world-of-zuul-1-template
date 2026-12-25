package cn.edu.whut.sept.zuul;

import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.*;

/** 桌面会话。所有界面操作都在事件线程进行，数据库操作交给 SwingWorker。 */
final class SwingUI {
    /** 主窗口。 */
    private final JFrame frame = new JFrame("校园探险  ·  消失的实验数据");
    /** 随窗口释放音频线路。 */
    private final CampusSound sound = new CampusSound();
    /** 当前设备的存档。 */
    private final SaveStore store;
    /** 交互面板。 */
    private final CampusPanel panel = new CampusPanel(this::act);
    /** 判断是否会丢失进度的基准。 */
    private GameSnapshot checkpoint;

    /**
     * 初始化中文界面。
     * @param store 当前用户的数据库
     */
    SwingUI(SaveStore store) {
        this.store = store;
        panel.onLocation = sound::enter;
        UIManager.put("OptionPane.yesButtonText", "确定");
        UIManager.put("OptionPane.noButtonText", "取消");
        UIManager.put("OptionPane.okButtonText", "确定");
        UIManager.put("OptionPane.cancelButtonText", "取消");
        frame.setIconImage(new CampusArt("outside").image().getSubimage(160, 48, 80, 80));
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) {
                sound.close();
            }
            @Override public void windowClosing(WindowEvent e) {
                act("quit");
            }
        });
        frame.setContentPane(panel);
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        double ratio = Math.min(1, Math.min((screen.width - 30) / 1200.0, (screen.height - 65) / 780.0));
        panel.setPreferredSize(new Dimension((int) (1200 * ratio), (int) (780 * ratio)));
        frame.pack();
        frame.setMinimumSize(new Dimension(760, 520));
        frame.setLocationRelativeTo(null);
    }

    /** 启动后读取本机偏好，空白数据库使用标准字号。 */
    void show() {
        frame.setVisible(true);
        background(() -> Map.of("font", store.setting("font", null), "motion", store.setting("motion", null),
                "surroundings", store.setting("surroundings", null),
                "music", store.setting("music", null), "effects", store.setting("effects", null)),
                prefs -> {
                    sound.surroundings = !"off".equals(prefs.get("surroundings"));
                    sound.configure("on".equals(prefs.get("music")), !"off".equals(prefs.get("effects")));
                    panel.large = "large".equals(prefs.get("font"));
                    panel.setMotion(!"off".equals(prefs.get("motion")));
                });
    }

    /**
     * 确认退出或覆盖。
     * @param prompt 警告内容
     * @return 玩家选择确定时为真
     */
    private boolean confirm(String prompt) {
        return JOptionPane.showConfirmDialog(frame, prompt, "校园探险", JOptionPane.YES_NO_OPTION)
                == JOptionPane.YES_OPTION;
    }

    /**
     * 检查当前局是否可以安全离开。
     * @return 没有未保存的改变，或玩家确认放弃
     */
    private boolean canLeave() {
        return panel.model == null || panel.model.state.equals(checkpoint)
                || confirm("还有未保存的进度。确定放弃这些变化吗？");
    }

    /**
     * 绑定新会话，避免加载完成状态时再次触发通关。
     * @param game 新局或经过校验的存档
     */
    private void start(Game game) {
        panel.model = new DesktopModel(game);
        panel.ending = false;
        sound.enter(panel.model.state.room());
        checkpoint = panel.model.state;
        panel.refresh();
    }

    /**
     * 执行主画面操作。
     * @param key 控件标识
     */
    private void act(String key) {
        if (panel.busy) {
            return;
        }
        switch (key) {
            case "new" -> {
                String name = (String) JOptionPane.showInputDialog(frame, "输入角色姓名（最多 16 字）",
                        "开始调查", JOptionPane.PLAIN_MESSAGE, null, null, "小林");
                if (name != null) {
                    if (name.strip().length() > 16) {
                        JOptionPane.showMessageDialog(frame, "姓名太长，请重新输入。");
                    } else {
                        start(new Game(name.isBlank() ? "小林" : name));
                        panel.startFilm();
                    }
                }
            }
            case "save", "load" -> background(store::slots, slots -> chooseSlot(slots, key.equals("save")));
            case "settings" -> settings();
            case "log" -> {
                GameSnapshot state = panel.model.state;
                String badges = "已获得成就 · " + state.badges();
                JTextArea area = new JTextArea(badges + "\n\n" + String.join("\n\n", panel.model.log), 15, 36);
                area.setLineWrap(true);
                area.setEditable(false);
                area.setFont(new Font("Microsoft YaHei", Font.PLAIN, panel.large ? 19 : 16));
                area.setCaretPosition(0);
                JOptionPane.showMessageDialog(frame, new JScrollPane(area), "调查日志 · 最新在前", JOptionPane.PLAIN_MESSAGE);
            }
            case "help" -> JOptionPane.showMessageDialog(frame,
                    "演出中按空格继续或按 Esc 跳过。人物走到目标后才会操作。\n"
                    + "任务提示只显示线索。点击档案柜输入密码。教室和花园的停电记录与档案柜有关。\n"
                    + "点击浅绿地点或用方向键移动，退格键返回。问号表示尚未到访的出口。\n"
                    + "在机房备齐材料，点服务器或使用工具箱。装上保险丝，旋转接线片，接通后启动自检。\n"
                    + "点击人物交谈，点击场景物品拾取。选中背包格子查看用途或放下。归还铜哨和修好服务器均可解锁成就。\n"
                    + "造访全部地点可解锁校园向导，同时携带两件摄影器材可解锁摄影搭档。\n"
                    + "游戏没有自动保存。退出前请使用右上角的存档按钮。",
                    "玩法帮助", JOptionPane.PLAIN_MESSAGE);
            case "quit" -> {
                if (canLeave()) {
                    frame.dispose();
                }
            }
            case "summary", "continue" -> panel.ending = key.equals("summary");
            default -> {
                if (key.startsWith("info:")) {
                    String id = key.substring(5);
                    JOptionPane.showMessageDialog(frame, panel.model.description(id),
                            DesktopModel.LABELS.get(id), JOptionPane.PLAIN_MESSAGE);
                    return;
                }
                if (key.equals("drop all") && !confirm("将背包里的全部物品放到地面？")) {
                    return;
                }
                GameSnapshot previous = panel.model.state;
                panel.perform(key);
                if (!previous.equals(panel.model.state)) sound.cue(key);
            }
        }
        panel.refresh();
    }

    /**
     * 在事件线程以外读写数据库。失败时保留原会话。
     * @param <T> 读取结果类型
     * @param work 后台工作
     * @param success 操作成功后的界面更新
     */
    private <T> void background(Callable<T> work, Consumer<T> success) {
        panel.busy = true;
        panel.refresh();
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception {
                return work.call();
            }

            @Override protected void done() {
                panel.busy = false;
                try {
                    success.accept(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException ex) {
                    JOptionPane.showMessageDialog(frame,
                            "无法读取或保存数据，当前进度没有改变。\n请检查存档是否完整、目录是否可写。",
                            "存档不可用", JOptionPane.ERROR_MESSAGE);
                }
                panel.refresh();
            }
        }.execute();
    }

    /**
     * 每个槽显示最后保存时间，空槽不能读。
     * @param slots 已占用的槽位
     * @param save 是否正在保存
     */
    private void chooseSlot(Map<Integer, String> slots, boolean save) {
        String title = save ? "保存进度" : "读取进度";
        JDialog dialog = new JDialog(frame, title, true);
        JPanel list = new JPanel(new GridLayout(3, 1, 0, 10));
        list.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        for (int i = 1; i <= 3; i++) {
            int slot = i;
            JButton button = new JButton("存档 " + i + "    " + slots.getOrDefault(i, "空槽"));
            button.setEnabled(save || slots.containsKey(i));
            button.setPreferredSize(new Dimension(420, 52));
            button.addActionListener(event -> {
                dialog.dispose();
                if (save && (!slots.containsKey(slot) || confirm("覆盖存档 " + slot + " 的旧进度？"))) {
                    GameSnapshot state = panel.model.state;
                    background(() -> {
                        store.save(slot, state);
                        return state;
                    }, saved -> {
                        checkpoint = saved;
                        panel.model.log.addFirst("进度已保存到存档 " + slot + "。");
                    });
                } else if (!save && canLeave()) {
                    background(() -> store.load(slot), game -> {
                        start(game);
                        panel.model.log.addFirst("已读取存档 " + slot + "。");
                    });
                }
            });
            list.add(button);
        }
        dialog.setContentPane(list);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.pack();
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);
    }

    /** 保存显示偏好。显式的启动参数优先于首选模式。 */
    private void settings() {
        background(() -> store.setting("mode", null), preferred -> {
            JCheckBox large = new JCheckBox("放大游戏文字", panel.large);
            JCheckBox motion = new JCheckBox("场景动效与提示动画", panel.motion);
            JCheckBox music = new JCheckBox("背景音乐", sound.ambient);
            JCheckBox environment = new JCheckBox("环境音效", sound.surroundings);
            JCheckBox effects = new JCheckBox("操作音效", sound.effects);
            JCheckBox gui = new JCheckBox("自动模式下优先使用图形界面", !preferred.equals("cli"));
            if (JOptionPane.showConfirmDialog(frame, new Object[]{large, motion, music, environment, effects, gui}, "游戏设置",
                    JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                boolean backgroundMusic = music.isSelected();
                boolean surroundings = environment.isSelected();
                boolean playEffects = effects.isSelected();
                boolean animate = motion.isSelected();
                String size = large.isSelected() ? "large" : "normal";
                String mode = gui.isSelected() ? "gui" : "cli";
                background(() -> {
                    store.setting("surroundings", surroundings ? "on" : "off");
                    store.setting("music", backgroundMusic ? "on" : "off");
                    store.setting("effects", playEffects ? "on" : "off");
                    store.setting("motion", animate ? "on" : "off");
                    store.setting("mode", mode);
                    return store.setting("font", size);
                }, value -> {
                    panel.large = value.equals("large");
                    panel.setMotion(animate);
                    sound.surroundings = surroundings;
                    sound.enter(panel.sceneLocation());
                    sound.configure(backgroundMusic, playEffects);
                });
            }
        });
    }
}
