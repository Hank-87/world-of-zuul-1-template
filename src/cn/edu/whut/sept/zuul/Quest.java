package cn.edu.whut.sept.zuul;

/** 数据恢复调查。开门和拾取可以提前进行，剧情只在对话或恢复成功时推进。 */
final class Quest {
    /** 存档使用的五个调查阶段。 */
    enum Stage {
        /** 尚未接受调查。 */
        NEW,
        /** 教授委托玩家查找实验数据。 */
        ACCEPTED,
        /** 管理员确认了备份。 */
        LOCATED,
        /** 机房已经恢复数据。 */
        RESTORED,
        /** 教授确认演示可继续。 */
        COMPLETE
    }

    /** 当前调查进度。 */
    private Stage stage = Stage.NEW;

    /** 新局从校门开始，尚未接受委托。 */
    Quest() { }

    /**
     * 接收已经核实在场的角色。
     * @param campus 本局校园与保管物品
     * @param npc 对话对象
     * @param player 用于结束时显示探索统计
     * @return 对话和首次通关反馈
     */
    String talk(Npc npc, Player player, Campus campus) {
        return switch (npc) {
            case GUARD -> campus.guard(player);
            case PROFESSOR -> professor(player, campus);
            case LIBRARIAN -> librarian();
        };
    }

    /**
     * 教授负责委托与最终确认。重复交谈不再次结算。
     * @param player 当前玩家
     * @param campus 提供事件成就
     * @return 对话内容
     */
    private String professor(Player player, Campus campus) {
        return switch (stage) {
            case NEW -> {
                stage = Stage.ACCEPTED;
                yield "Professor: The overnight readings are gone. The demo starts soon! "
                        + "Ask the librarian for the offline backup.";
            }
            case ACCEPTED -> "Professor: Did the librarian find our backup?";
            case LOCATED -> "Professor: Restore the backup on the server, then come back here.";
            case RESTORED -> {
                stage = Stage.COMPLETE;
                yield "Professor: The graph is back! Even the last reading is here. Thank you.\n"
                        + "Case closed: The Missing Experiment Data\n" + player.status(campus.achievements())
                        + "\nYou can keep exploring or type quit.";
            }
            case COMPLETE -> "Professor: The demo went well. Thanks for your help!";
        };
    }

    /**
     * 在接受委托后确认 U 盘来源。
     * @return 备份线索或当前进度
     */
    private String librarian() {
        return switch (stage) {
            case NEW -> "Librarian: Ask the professor which experiment you need first.";
            case ACCEPTED, LOCATED -> {
                stage = Stage.LOCATED;
                yield "Librarian: I logged the USB backup in the archive north of here. "
                        + "Ask the guard about the access card.";
            }
            case RESTORED, COMPLETE -> "Librarian: Glad the backup worked!";
        };
    }

    /**
     * 仅允许在机房使用已确认的备份，不消耗原件。
     * @param player 当前玩家
     * @param campus 本局地图
     * @return 恢复结果或未满足的条件
     */
    String restore(Player player, Campus campus) {
        if (stage == Stage.RESTORED || stage == Stage.COMPLETE) {
            return "The data is already restored.";
        }
        if (stage != Stage.LOCATED) {
            return stage == Stage.NEW ? "Talk to the professor first." : "Check with the librarian first.";
        }
        if (!player.carries("usb")) {
            return "Take the USB drive first.";
        }
        if (player.room() != campus.room("server")) {
            return "Use the USB drive in the server room.";
        }
        if (!campus.holds("fuse")) {
            return "Repair the server first. Use toolkit with the fuse and cable.";
        }
        stage = Stage.RESTORED;
        return "Data restored. Return to the lab and talk professor.";
    }

    /**
     * 根据现场状态重新计算提示，物品被移走后仍能继续调查。
     * @param player 玩家
     * @param campus 当前地图
     * @return 任务目标和线索
     */
    String hint(Player player, Campus campus) {
        String target;
        String action;
        switch (stage) {
            case NEW, RESTORED -> {
                target = "lab";
                action = "talk professor";
            }
            case ACCEPTED -> {
                target = "library";
                action = "talk librarian";
            }
            case LOCATED -> {
                boolean locked = campus.locked(campus.room("server"));
                if (campus.holds("usb")) {
                    return "Cabinet: combine the theater hour and garden minutes (24-hour HHMM)."
                            + (player.hasVisited(campus.room("theater")) ? " Hour: six in the evening." : "")
                            + (player.hasVisited(campus.room("garden")) ? " Minutes: seven times six." : "");
                }
                if (locked && campus.holds("card") && player.carries("usb")) {
                    return player.carries("whistle") ? "Return the whistle to the guard at the gate."
                            : "The guard lost a whistle. Look in " + campus.locate("whistle") + ".";
                }
                if (!player.carries("usb") || (locked && !player.carries("card"))) {
                    String item = player.carries("usb") ? "card" : "usb";
                    target = campus.locate(item);
                    action = "take " + item;
                    if (player.remainingCapacity() < campus.room(target).floor().find(item).weight()) {
                        return "Bag full. Make room for " + item + " in " + target
                                + ". Consider: " + player.lightenLoad();
                    }
                } else {
                    target = locked ? "office" : "server";
                    action = locked ? "use card" : "use usb";
                    if (!locked && !campus.holds("fuse")) {
                        for (String id : new String[]{"toolkit", "fuse", "cable"}) {
                            if (!player.carries(id)) {
                                return "Server offline. Find " + id + " in " + campus.locate(id) + ".";
                            }
                        }
                        action = "use toolkit";
                    }
                }
            }
            case COMPLETE -> {
                return "Complete: the experiment data is safe. Explore or type quit.";
            }
            default -> throw new IllegalStateException("Unexpected stage: " + stage);
        }
        return "Goal: " + action + " in " + target + ".\nHint: "
                + campus.nextStep(player.room(), target, action);
    }

    /**
     * 查询任务进度。
     * @return 当前阶段
     */
    Stage stage() {
        return stage;
    }

    /**
     * 直接恢复阶段，避免重新触发对话。
     * @param saved 已保存的阶段
     */
    void resume(Stage saved) {
        stage = saved;
    }
}
