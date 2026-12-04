package com.mt.grabber;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;

public class LocationSpoof {
    private final ClassLoader cl;

    public LocationSpoof(ClassLoader cl) { this.cl = cl; }

    public void hook() {
        if (!Config.SPOOF_LOC) return;

        try {
            Class<?> locCl = XposedHelpers.findClass("android.location.Location", cl);
            XposedHelpers.findAndHookMethod(locCl, "getLatitude", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    param.setResult(Config.FAKE_LAT);
                }
            });
            XposedHelpers.findAndHookMethod(locCl, "getLongitude", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    param.setResult(Config.FAKE_LNG);
                }
            });
        } catch (Throwable ignored) {}

        // 高德定位 SDK
        try {
            Class<?> amapCl = XposedHelpers.findClass("com.amap.api.location.AMapLocation", cl);
            XposedHelpers.findAndHookMethod(amapCl, "getLatitude", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    param.setResult(Config.FAKE_LAT);
                }
            });
            XposedHelpers.findAndHookMethod(amapCl, "getLongitude", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    param.setResult(Config.FAKE_LNG);
                }
            });
        } catch (Throwable ignored) {}

        // 腾讯定位 SDK
        try {
            Class<?> tencentCl = XposedHelpers.findClass("com.tencent.map.geolocation.TencentLocation", cl);
            XposedHelpers.findAndHookMethod(tencentCl, "getLatitude", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    param.setResult(Config.FAKE_LAT);
                }
            });
            XposedHelpers.findAndHookMethod(tencentCl, "getLongitude", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    param.setResult(Config.FAKE_LNG);
                }
            });
        } catch (Throwable ignored) {}
    }
}
