package cn.edu.whut.sept.zuul;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.sound.sampled.*;

/** 在后台合成简短的钟琴旋律与交互音效。 */
final class CampusSound implements AutoCloseable {
    /** 创建播放器，首次播放时才申请音频设备。 */
    CampusSound() { }

    /** 单声道小端序采样。 */
    private static final int RATE = 22050;
    /** 音频设备只由一个线程操作。 */
    private final ExecutorService worker = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("campus-audio").factory());
    /** 房间环境声与音乐使用独立线路。 */
    private Clip background;
    /** 最近一次请求播放的房间，快速移动时忽略中间的过时请求。 */
    private volatile String requested = "";
    /** 环境声开关。 */
    boolean surroundings = true;
    /** 已打开的循环音乐。 */
    private Clip music;
    /** 最近播放的短音。 */
    private Clip effect;
    /** 当前音乐开关。 */
    boolean ambient;
    /** 当前反馈音开关。 */
    boolean effects;

    /**
     * 以半音为单位生成带起落包络的正弦叠音。
     * @param duration 单音毫秒数
     * @param notes MIDI 音高，零表示休止
     * @return 有符号 16 位 PCM
     */
    static byte[] melody(int duration, int... notes) {
        int samples = RATE*duration/1000;
        byte[] data = new byte[samples*notes.length*2];
        for (int i=0; i<notes.length; i++) {
            if (notes[i] == 0) continue;
            double step = Math.PI*2*440*Math.pow(2, (notes[i]-69)/12.0)/RATE;
            for (int j=0; j<samples; j++) {
                double t = (double)j/samples;
                double envelope = Math.min(1, t*24)*(1-t)*(1-t);
                double phase = j*step;
                int value = (int)(envelope*(Math.sin(phase)+0.22*Math.sin(phase*2))*3200);
                int pos = (i*samples+j)*2;
                data[pos] = (byte)value;
                data[pos+1] = (byte)(value >> 8);
            }
        }
        return data;
    }

    /**
     * 没有可用混音设备时保持静音。
     * @param data 采样
     * @param loop 是否循环
     * @return 已启动的音频线路或空值
     */
    private Clip play(byte[] data, boolean loop) {
        Clip clip = null;
        try {
            clip = AudioSystem.getClip();
            clip.open(new AudioFormat(RATE,16,1,true,false),data,0,data.length);
            if (loop) clip.loop(Clip.LOOP_CONTINUOUSLY);
            else clip.start();
            return clip;
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException ex) {
            if (clip != null) clip.close();
            return null;
        }
    }

    /**
     * 切换房间前释放上一个循环声，避免叠加。
     * @param room 当前房间，空串表示静音
     */
    void enter(String room) {
        String next = surroundings ? room : "";
        if (requested.equals(next)) return;
        requested = next;
        worker.execute(() -> {
            if (!requested.equals(next)) return;
            if (background != null) {
                background.close();
                background = null;
            }
            if (!next.isEmpty()) {
                byte[] data = Soundscape.render(next,RATE);
                if (requested.equals(next)) background = play(data,true);
            }
        });
    }

    /**
     * 应用用户偏好。
     * @param background 背景音乐
     * @param cues 交互反馈
     */
    void configure(boolean background, boolean cues) {
        ambient = background;
        effects = cues;
        worker.execute(() -> {
            if (!cues && effect != null) {
                effect.close();
                effect = null;
            }
            if (background && music == null) {
                music = play(melody(850, 50,57,65,0,64,60,57,0,46,53,62,0,60,57,53,0,
                        48,55,64,0,67,64,60,0,45,52,60,0,59,55,52,0),true);
            } else if (!background && music != null) {
                music.close();
                music = null;
            }
        });
    }

    /**
     * 仅在操作改变进度时提示。
     * @param key 成功执行的操作
     */
    void cue(String key) {
        if (!effects) return;
        worker.execute(() -> {
            int[] notes = key.startsWith("take ") ? new int[]{76,81}
                    : key.startsWith("open ") || key.startsWith("device:") || key.startsWith("use ")
                    ? new int[]{62,69,76} : new int[]{50};
            if (effect != null) effect.close();
            effect = play(melody(105, notes),false);
        });
    }

    @Override public void close() {
        enter("");
        configure(false,false);
        worker.shutdown();
    }
}
