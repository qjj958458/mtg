package com.mt.grabber;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public class AntiDetect {

    private static final String[] FAKE_PATHS = {
        "/system/framework/XposedBridge.jar",
        "/system/lib/libxposed_art.so",
        "/system/lib64/libxposed_art.so",
        "/data/data/de.robv.android.xposed.installer",
        "/data/adb/lspd",
        "/system/bin/app_process.orig"
    };

    private static final String[] BLACK_PKG = {
        "de.robv.android.xposed.installer",
        "org.lsposed.manager",
        "org.lsposed.daemon",
        "io.github.lsposedmanager",
        "com.topjohnwu.magisk"
    };

    public static void patch(ClassLoader cl) {
        if (!Config.ANTI_DETECT) return;

        // 1. 堆栈清洗
        try {
            XposedHelpers.findAndHookMethod(Thread.class, "getStackTrace", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    StackTraceElement[] st = (StackTraceElement[]) param.getResult();
                    List<StackTraceElement> out = new ArrayList<>();
                    for (StackTraceElement e : st) {
                        String c = e.getClassName();
                        if (c.startsWith("de.robv.android.xposed")) continue;
                        if (c.startsWith("org.lsposed")) continue;
                        if (c.contains("XposedBridge")) continue;
                        out.add(e);
                    }
                    param.setResult(out.toArray(new StackTraceElement[0]));
                }
            });
        } catch (Throwable ignored) {}

        // 2. 文件存在性伪装
        try {
            XposedHelpers.findAndHookMethod(File.class, "exists", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    File f = (File) param.thisObject;
                    String abs = f.getAbsolutePath();
                    for (String fp : FAKE_PATHS) {
                        if (abs.equals(fp)) { param.setResult(false); return; }
                    }
                }
            });
        } catch (Throwable ignored) {}

        // 3. PackageManager 黑名单过滤
        try {
            Class<?> pmCl = XposedHelpers.findClass("android.app.ApplicationPackageManager", cl);
            Method getInstalled = pmCl.getDeclaredMethod("getInstalledPackages", int.class);
            XposedBridge.hookMethod(getInstalled, new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    List<?> list = (List<?>) param.getResult();
                    List<Object> out = new ArrayList<>();
                    for (Object pi : list) {
                        String pn = (String) XposedHelpers.callMethod(pi, "getPackageName");
                        boolean hit = false;
                        for (String b : BLACK_PKG) if (pn.equals(b)) { hit = true; break; }
                        if (!hit) out.add(pi);
                    }
                    param.setResult(out);
                }
            });
        } catch (Throwable ignored) {}
    }
}
