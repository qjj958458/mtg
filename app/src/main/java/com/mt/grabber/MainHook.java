package com.mt.grabber;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public class MainHook implements IXposedHookLoadPackage {
    private static final String TARGET_PKG = Config.PKG;

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpp) {
        if (!lpp.packageName.equals(TARGET_PKG)) return;

        AntiDetect.patch(lpp.classLoader);

        try {
            new OrderHooker(lpp.classLoader).hook();
            new LocationSpoof(lpp.classLoader).hook();
            new NetInterceptor(lpp.classLoader).hook();
            NativeMaps.install(lpp.packageName);
            XposedBridge.log("[MTG] all modules loaded");
        } catch (Throwable t) {
            XposedBridge.log("[MTG] init error: " + t);
        }
    }
}
