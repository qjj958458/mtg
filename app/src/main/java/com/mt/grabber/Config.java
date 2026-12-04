package com.mt.grabber;

public class Config {
    // 真实抢单入口：美团众包骑手 App（已确认装在目标机上）
    public static final String PKG = "com.sankuai.meituan.dispatch.crowdsource";

    // jadx 定位后填：抢单管理类与方法名
    public static final String GRAB_CLASS = "com.meituan.takeoutnew.order.GrabOrderManager";
    public static final String GRAB_METHOD = "submitGrab";

    public static final boolean ENABLED = true;

    // 提前量：抢在常规响应前发起
    public static final int PRE_DELAY_MS = 150;

    // 抢单失败重试（指数退避）
    public static final int RETRY_COUNT = 3;
    public static final int RETRY_BASE_MS = 200;

    // 定位漂移
    public static final boolean SPOOF_LOC = true;
    public static final double FAKE_LAT = 31.2304;
    public static final double FAKE_LNG = 121.4737;

    // 网络层拦截：抢单接口端点关键字（抓包确认后填）
    public static final String GRAB_ENDPOINT_KEYWORD = "/order/grab";
    public static final boolean NET_RETRY_ENABLED = true;

    // 反检测总开关
    public static final boolean ANTI_DETECT = true;
}
