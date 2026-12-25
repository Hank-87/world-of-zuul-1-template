package cn.edu.whut.sept.zuul;

import java.util.Random;

/** 使用低通噪声、短促敲击与扫频合成校园环境声。 */
final class Soundscape {
    /** 静态采样工具。 */
    private Soundscape() { }

    /**
     * 生成可循环的八秒单声道环境声，首尾淡入淡出。
     * @param room 地点
     * @param rate 每秒采样数
     * @return 小端序十六位 PCM
     */
    static byte[] render(String room, int rate) {
        Random noise = new Random(room.hashCode());
        byte[] data = new byte[rate*16];
        double air = 0;
        for (int i=0; i<rate*8; i++) {
            double t = (double)i/rate;
            double grain = noise.nextDouble()*2-1;
            air += (grain-air)*0.035;
            double wind = air*(2200+900*Math.sin(t*1.8));
            double value = switch (room) {
                case "outside" -> wind + strike(t-2,1340,3)*1000 + strike(t-2.16,1740,4)*850;
                case "garden" -> wind + chirp(t-1.4) + chirp(t-1.72) + chirp(t-5.3);
                case "gym" -> wind*0.35 + bounce(t-2) + bounce(t-2.62)*0.8 + bounce(t-3.12)*0.6;
                case "library" -> wind*0.14 + grain*1500*envelope(t-3.4,0.46)
                        + strike(t%1,1050,100)*550;
                case "archive" -> air*520 + tone(100,t)*135 + grain*900*envelope(t-5,0.18);
                case "server" -> air*2500 + grain*170 + tone(94,t)*335 + tone(188.3,t)*140;
                case "lab" -> air*1400 + tone(120,t)*165 + strike(t-4,784,8)*470;
                case "office" -> air*540 + (t>2 && t<3.6 ? strike(t%0.17,465,55)*800 : 0);
                case "dorm" -> wind*0.6 + tone(76,t)*90 + strike(t-5.4,620,6)*380;
                case "pub" -> wind*0.7 + strike(t-1.8,998,5)*740 + strike(t-1.95,1392,6)*590;
                case "theater" -> air*950 + tone(87,t)*185 + strike(t%0.42,230,90)*310;
                case "portal" -> tone(176,t)*390 + tone(265,t)*230;
                default -> throw new IllegalArgumentException(room);
            };
            double fade = Math.min(1, Math.min(i, rate*8-1-i)/(rate*0.18));
            int sample = (int)(value*fade);
            data[i*2] = (byte)sample;
            data[i*2+1] = (byte)(sample >> 8);
        }
        return data;
    }

    /** 正弦振荡。
     * @param hz 频率
     * @param t 时间
     * @return 振幅
     */
    private static double tone(double hz, double t) {
        return Math.sin(2*Math.PI*hz*t);
    }

    /** 短音包络。
     * @param t 局部时间
     * @param duration 时长
     * @return 淡入淡出系数
     */
    private static double envelope(double t, double duration) {
        return t<0 || t>duration ? 0 : Math.sin(Math.PI*t/duration);
    }

    /** 鸟鸣扫频。
     * @param t 局部时间
     * @return 当前采样
     */
    private static double chirp(double t) {
        return envelope(t,0.23)*640*tone(1830+1670*t,t);
    }

    /** 带一次回声的球场落地声。
     * @param t 局部时间
     * @return 当前采样
     */
    private static double bounce(double t) {
        return 2300*strike(t,102,20)+600*strike(t-0.105,96,14);
    }

    /** 指数衰减打击声。
     * @param t 局部时间
     * @param hz 频率
     * @param decay 衰减速率
     * @return 当前采样
     */
    private static double strike(double t, double hz, double decay) {
        return t<0 || t>2 ? 0 : tone(hz,t)*Math.exp(-decay*t);
    }
}
