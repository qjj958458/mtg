package com.mt.grabber;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;

public class NetInterceptor {
    private final ClassLoader cl;

    public NetInterceptor(ClassLoader cl) { this.cl = cl; }

    public void hook() {
        try {
            Class<?> realCallCl = XposedHelpers.findClass("okhttp3.RealCall", cl);

            // 同步请求
            XposedHelpers.findAndHookMethod(realCallCl, "execute", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) throws Throwable {
                    Object response = param.getResult();
                    if (response == null) return;
                    handleResponse(param, response);
                }
            });
        } catch (Throwable t) {
            XposedBridge.log("[MTG] okhttp execute hook err: " + t);
        }
    }

    private void handleResponse(XC_MethodHook.MethodHookParam param, Object response) {
        try {
            Object req = XposedHelpers.callMethod(param.thisObject, "request");
            String url = XposedHelpers.callMethod(XposedHelpers.callMethod(req, "url"), "toString").toString();

            // 自动记录所有订单相关 URL 到 LSPosed 日志，便于定位抢单端点
            if (looksLikeOrderEndpoint(url)) {
                XposedBridge.log("[MTG][URL] " + url);
            }

            if (!Config.NET_RETRY_ENABLED) return;
            if (!url.contains(Config.GRAB_ENDPOINT_KEYWORD)) return;

            int code = (int) XposedHelpers.callMethod(response, "code");
            if (code != 200) {
                retryWithBackoff(param, Config.RETRY_COUNT);
            } else {
                Object body = XposedHelpers.callMethod(response, "body");
                if (body != null) {
                    String str = XposedHelpers.callMethod(body, "string").toString();
                    if (str.contains("\"code\":-1") || str.contains("\"success\":false")) {
                        retryWithBackoff(param, Config.RETRY_COUNT);
                    }
                }
            }
        } catch (Throwable t) {
            XposedBridge.log("[MTG] handleResponse err: " + t);
        }
    }

    // 粗过滤：命中订单/抢单语义的 URL 才记录，避免日志爆炸
    private boolean looksLikeOrderEndpoint(String url) {
        if (url == null) return false;
        String u = url.toLowerCase();
        String[] keys = {"order", "grab", "rush", "dispatch", "accept", "delivery", "takeout"};
        for (String k : keys) {
            if (u.contains(k)) return true;
        }
        return false;
    }

    private void retryWithBackoff(XC_MethodHook.MethodHookParam param, int maxRetry) {
        for (int i = 0; i < maxRetry; i++) {
            try {
                Thread.sleep(Config.RETRY_BASE_MS * (1L << i));
                XposedHelpers.callMethod(param.thisObject, "execute");
                XposedBridge.log("[MTG] retry #" + (i + 1));
            } catch (Throwable t) {
                break;
            }
        }
    }
}
