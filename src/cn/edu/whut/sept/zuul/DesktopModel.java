package cn.edu.whut.sept.zuul;

import java.util.List;
import java.util.Map;
import static java.util.Map.entry;

/** 桌面端的中文文本与界面查询。移动和物品操作都交由 Game 执行。 */
final class DesktopModel {
    /** 地图和命令共用的中文名称。 */
    static final Map<String, String> LABELS = Map.ofEntries(
            entry("outside", "校门"), entry("lab", "实验室"), entry("pub", "酒吧"),
            entry("theater", "阶梯教室"), entry("library", "图书馆"), entry("archive", "档案室"),
            entry("server", "机房"), entry("office", "办公室"), entry("garden", "花园"),
            entry("dorm", "宿舍"), entry("gym", "体育馆"), entry("portal", "异常实验室"),
            entry("north", "北"), entry("east", "东"), entry("south", "南"), entry("west", "西"),
            entry("bag", "背包"), entry("whistle", "铜哨"), entry("toolkit", "工具箱"), entry("fuse", "保险丝"),
            entry("card", "门禁卡"), entry("usb", "备份 U 盘"), entry("book", "图鉴"),
            entry("tripod", "三脚架"), entry("camera", "相机"), entry("cookie", "魔法饼干"),
            entry("leaf", "枫叶"), entry("lamp", "台灯"), entry("pen", "钢笔"), entry("ball", "篮球"),
            entry("chalk", "粉笔"), entry("folder", "文件夹"), entry("letter", "便条"),
            entry("mug", "马克杯"), entry("cable", "网线"), entry("professor", "教授"),
            entry("librarian", "管理员"), entry("guard", "保安"), entry("all", "全部物品"));
    /** 当前会话。 */
    final Game game;
    /** 上一次绘制所用的快照。 */
    GameSnapshot state;
    /** 最新反馈排在最前。 */
    final List<String> log = new java.util.ArrayList<>();

    /**
     * 绑定新游戏或已验证的存档。
     * @param game 当前会话
     */
    DesktopModel(Game game) {
        this.game = game;
        state = game.snapshot();
        log.add("点击浅绿问号探索新地点。去过的地方会留在地图上。");
    }

    /** 只展示线索，不执行任务动作。 */
    void showHint() {
        String clue = switch (state.stage()) {
            case NEW -> "校门南边的实验室还亮着灯，教授可能在那里。";
            case ACCEPTED -> "穿过阶梯教室，向东就是图书馆。管理员保管备份记录。";
            case LOCATED -> {
                if (state.items().get("usb").equals("cabinet")) {
                    yield "停电记录 · " + (state.visited().contains("theater") ? "傍晚六点" : "到阶梯教室查小时")
                            + " · " + (state.visited().contains("garden") ? "分钟为七个六相加" : "到花园查分钟");
                }
                if (state.unlocked() && !state.items().get("fuse").equals("installed")) {
                    yield "维修清单 · " + java.util.List.of("toolkit", "fuse", "cable").stream()
                            .map(id -> LABELS.get(id) + "在" + LABELS.get(state.items().get(id)))
                            .collect(java.util.stream.Collectors.joining("，"));
                }
                yield objective();
            }
            case RESTORED -> "教授正在实验室等你确认恢复结果。";
            case COMPLETE -> "调查已结束，剩余成就仍可继续探索。";
        };
        if (!log.getFirst().equals(clue)) log.addFirst(clue);
    }

    /**
     * 查询出口。
     * @param from 地点
     * @param direction 方向
     * @return 相邻房间标识，无路时返回空串
     */
    String exit(String from, String direction) {
        Room destination = game.world().room(from).getExit(direction);
        return destination == null ? "" : game.world().id(destination);
    }

    /**
     * 仅从已到访地点向外查看一步。走过的路和见过的出口在回退后仍保留。
     * @return 地点标识与已知名称，未知出口以问号标记
     */
    Map<String,String> discoveredMap() {
        Map<String,String> labels = new java.util.HashMap<>();
        for (String room : state.visited()) {
            labels.put(room, room.equals("portal") ? "传送" : LABELS.get(room));
            for (String direction : List.of("north","east","south","west")) {
                String next = exit(room,direction);
                if (!next.isEmpty()) labels.putIfAbsent(next,"?");
            }
        }
        return labels;
    }

    /**
     * 当前任务的中文概述。
     * @return 任务文字
     */
    String objective() {
        return switch (state.stage()) {
            case NEW -> "前往实验室，询问教授发生了什么";
            case ACCEPTED -> "到图书馆，向管理员核实备份";
            case LOCATED -> state.items().get("usb").equals("cabinet") ? "找出停电时刻，打开档案室的密码柜"
                    : !state.items().get("usb").equals("bag")
                    ? "找回备份 U 盘 · " + LABELS.get(state.items().get("usb"))
                    : state.items().get("card").equals("guard") ? (state.items().get("whistle").equals("bag") ? "回校门归还铜哨，换取门禁卡"
                    : "寻找保安的铜哨 · " + LABELS.get(state.items().get("whistle")))
                    : state.unlocked() ? repairGoal()
                    : "用门禁卡开启机房 · " + (state.items().get("card").equals("bag")
                    ? "办公室" : LABELS.get(state.items().get("card")) + "取卡");
            case RESTORED -> "回实验室向教授确认结果";
            case COMPLETE -> "实验数据已恢复，继续自由探索";
        };
    }

    /**
     * 定位维修材料。全部拿齐后仍要由玩家决定何时操作。
     * @return 下一项维修目标
     */
    private String repairGoal() {
        if (state.items().get("fuse").equals("installed")) {
            return "到机房使用 U 盘恢复实验数据";
        }
        for (String id : new String[]{"toolkit", "fuse", "cable"}) {
            String owner = state.items().get(id);
            if (!owner.equals("bag")) {
                return "服务器离线 · 去" + LABELS.get(owner) + "找" + LABELS.get(id);
            }
        }
        return state.room().equals("server") ? "材料已齐，使用工具箱维修服务器" : "材料已齐，到机房使用工具箱";
    }

    /**
     * 把可执行命令转换为中文按钮文字。
     * @param line 命令
     * @return 动作名称
     */
    String label(String line) {
        if (line.isEmpty()) {
            return "已完成";
        }
        Command c = Parser.parse(line);
        String id = c.getSecondWord();
        return switch (c.getCommandWord()) {
            case "go" -> "向" + LABELS.get(id) + " · " + LABELS.get(exit(state.room(), id));
            case "talk" -> "与" + LABELS.get(id) + "交谈";
            case "take" -> "拾取" + LABELS.get(id);
            case "drop" -> "放下" + LABELS.get(id);
            case "use" -> "使用" + LABELS.get(id);
            case "eat" -> "吃掉饼干";
            default -> "原路返回";
        };
    }

    /**
     * 确认通过共享引擎执行后才更新显示。
     * @param line 按钮对应的命令
     */
    void act(String line) {
        if (line.equals("task")) {
            showHint();
            return;
        }
        GameSnapshot before = state;
        String action = label(line);
        String message = game.execute(Parser.parse(line)).message();
        state = game.snapshot();
        String feedback = switch (line.startsWith("open ") ? "open" : line) {
            case "open" -> !state.items().get("usb").equals("cabinet") ? "柜门打开了。取走备份 U 盘吧。"
                    : message.contains("garden") ? "先去花园和阶梯教室，找到两处停电记录。" : "时刻不对，请使用 24 小时制。";
            case "talk guard" -> before.items().get("card").equals("guard")
                    ? state.items().get("card").equals("bag") ? "归还铜哨，获得门禁卡和「拾金不昧」成就。"
                    : "保安说，铜哨掉在体育馆了。找回来，我就把门禁卡借给你。"
                    : "保安说，穿过实验室往东走，到办公室就能刷卡。";
            case "talk professor" -> switch (before.stage()) {
                case NEW -> "教授说，昨晚的读数全没了！快去图书馆问问离线备份。";
                case ACCEPTED -> "教授问，图书管理员找到昨晚的备份了吗？";
                case LOCATED -> "教授说，请在机房恢复备份，完成后回来找我。";
                case RESTORED -> "教授说，曲线回来了！最后一个读数也在。谢谢你！";
                case COMPLETE -> "教授说，演示很顺利，辛苦了。";
            };
            case "talk librarian" -> switch (state.stage()) {
                case NEW -> "管理员说，先去实验室问问教授需要哪一份数据。";
                case LOCATED -> "管理员说，北面档案室的密码是停电时刻。去教室和花园找记录。";
                default -> "管理员说，备份派上用场就好。";
            };
            case "use card" -> before.unlocked() ? "机房已经开门。" : state.unlocked()
                    ? "门禁已开启，向东可进入机房。" : "请到办公室的读卡器旁刷卡。";
            case "use toolkit" -> !state.room().equals("server") ? "请在机房使用工具箱。"
                    : before.items().get("fuse").equals("installed") ? "服务器已经修好。"
                    : state.items().get("fuse").equals("installed") ? "服务器重新上线！获得成就 · 维修能手"
                    : missingParts();
            case "use usb" -> state.stage() == Quest.Stage.COMPLETE || before.stage() == Quest.Stage.RESTORED
                    ? "数据已经恢复。" : state.stage() == Quest.Stage.RESTORED
                    ? "备份恢复成功，回实验室找教授。" : objective();
            case "eat cookie" -> "吃下魔法饼干，负重上限提高到 12。";
            default -> message.contains("Too heavy") ? "超出负重上限，请先放下一件物品。"
                    : message.contains("is locked") ? "机房已锁，请在办公室使用门禁卡。"
                    : message.contains("teleports") ? "异常实验室将你传送到了" + LABELS.get(state.room()) + "。"
                    : action + "。";
        };
        log.addFirst(feedback);
        if (!state.room().equals(before.room()) && state.items().get("usb").equals("cabinet")) {
            if (state.room().equals("theater")) {
                log.addFirst("投影仪的时钟停了，小时栏还亮着：傍晚六点。");
            } else if (state.room().equals("garden")) {
                log.addFirst("喷灌器停电记录：分钟数是七个六相加。");
            }
        }
        if (!before.photo() && state.photo()) {
            log.addFirst("获得成就 · 摄影搭档");
        }
        if (before.visited().size() < 12 && state.visited().size() == 12) {
            log.addFirst("获得成就 · 校园向导");
        }
        if (log.size() > 100) {
            log.subList(100, log.size()).clear();
        }
    }

    /**
     * 从当前物品归属给出提示，玩家移动过零件后仍能正确定位。
     * @return 未携带的维修材料和位置
     */
    private String missingParts() {
        var missing = List.of("toolkit","fuse","cable").stream()
                .filter(id -> !"bag".equals(state.items().get(id)))
                .map(id -> LABELS.get(id)+"在"+LABELS.get(state.items().get(id)))
                .toList();
        return "还缺少维修材料。" + String.join("，",missing) + "。";
    }

    /**
     * 中文物品说明。
     * @param id 物品标识
     * @return 查看物品时显示的短句
     */
    String description(String id) {
        return switch (id) {
            case "whistle" -> "刻着保安姓名的铜哨，拿回校门交给他。";
            case "toolkit" -> "宿舍维修箱。带上保险丝和网线，在机房使用。";
            case "fuse" -> "一枚备用保险丝，维修服务器时需要。";
            case "card" -> "机房门禁卡。在办公室点击使用，刷卡后可向东进入机房。";
            case "usb" -> "标签写着“离线备份”。请先找管理员确认来源，再带到机房使用。";
            case "cookie" -> "魔法饼干。食用后负重上限从 10 提高到 12。";
            case "camera", "tripod" -> "摄影器材。同时携带相机和三脚架可以获得摄影搭档成就。";
            case "book" -> "厚厚的野外图鉴。背包太重时可以先把它放下。";
            case "letter" -> "便条上写着：昨晚的读数已备份，原件留在档案室。";
            case "pen" -> "一支深蓝色钢笔。";
            case "chalk" -> "写到只剩一小截的白粉笔。";
            case "leaf" -> "一片夹平的枫叶。";
            case "mug" -> "杯口缺了一角的校徽马克杯。";
            case "cable" -> "机房备用网线。";
            case "ball" -> "体育馆里的一只篮球。";
            case "lamp" -> "宿舍书桌上的台灯。";
            default -> "装实验资料的空文件夹。";
        };
    }
}
