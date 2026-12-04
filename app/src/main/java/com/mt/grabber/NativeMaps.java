package com.mt.grabber;

import de.robv.android.xposed.XposedBridge;

public class NativeMaps {
    static {
        try {
            System.loadLibrary("mtg_native");
        } catch (Throwable t) {
            XposedBridge.log("[MTG] native lib load err: " + t);
        }
    }

    public static void install(String packageName) {
        try {
            nativeInit(packageName);
            XposedBridge.log("[MTG] native maps filter installed");
        } catch (Throwable t) {
            XposedBridge.log("[MTG] native init err: " + t);
        }
    }

    private static native void nativeInit(String packageName);
}
