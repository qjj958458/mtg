package com.mt.grabber;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import java.lang.reflect.Method;

public class OrderHooker {
    private final ClassLoader cl;

    public OrderHooker(ClassLoader cl) { this.cl = cl; }

    public void hook() {
        // 方案 A：Hook 抢单入口，前置触发
        try {
            Class<?> grabCl = XposedHelpers.findClass(Config.GRAB_CLASS, cl);
            for (Method m : grabCl.getDeclaredMethods()) {
                if (m.getName().equals(Config.GRAB_METHOD)) {
                    XposedBridge.hookMethod(m, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                            if (!Config.ENABLED) return;
                            Thread.sleep(Math.max(0, Config.PRE_DELAY_MS));
                        }
                    });
                    XposedBridge.log("[MTG] hooked method: " + m.getName());
                }
            }
        } catch (Throwable t) {
            XposedBridge.log("[MTG] hookA err: " + t);
        }
    }
}
