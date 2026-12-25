package com.puch.autopunchapp.feature.heybox.api;

import com.puch.autopunchapp.core.util.AppLogger;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 小黑盒设备令牌获取辅助类
 * 通过 WebView 加载并执行官方设备指纹 SDK，获取设备令牌 x_xhh_tokenid
 * 参考：heybox-daily 中 device-token.ts 的实现思路
 */
public class HeyboxDeviceTokenHelper {

    private static final String TAG = "HeyboxDeviceTokenHelper";
    private static final String SDK_URL = "https://static.portal101.cn/dist/web/v3.0.0/fp.min.js";
    private static final int TIMEOUT_MS = 15000;

    /**
     * 设备令牌回调接口
     */
    public interface TokenCallback {
        void onSuccess(String deviceToken);
        void onFailure(String error);
    }

    /**
     * 异步获取设备令牌
     */
    @SuppressLint("SetJavaScriptEnabled")
    public static void fetchDeviceToken(Context context, TokenCallback callback) {
        new Handler(Looper.getMainLooper()).post(() -> {
            try {
                WebView webView = new WebView(context.getApplicationContext());
                WebView.setWebContentsDebuggingEnabled(false);

                webView.getSettings().setJavaScriptEnabled(true);
                webView.getSettings().setDomStorageEnabled(true);
                webView.getSettings().setUserAgentString(
                        "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                );

                JsBridge bridge = new JsBridge(callback, webView);
                webView.addJavascriptInterface(bridge, "AndroidBridge");

                webView.setWebChromeClient(new WebChromeClient());
                webView.setWebViewClient(new WebViewClient() {
                    @Override
                    public void onPageFinished(android.webkit.WebView view, String url) {
                        AppLogger.log(TAG + ": WebView 页面加载完成");
                    }
                });

                String html = buildSdkHtml();
                webView.loadDataWithBaseURL("https://www.xiaoheihe.cn/", html, "text/html", "UTF-8", null);

                // 超时处理
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    if (!bridge.isCompleted()) {
                        bridge.timeout();
                        webView.destroy();
                    }
                }, TIMEOUT_MS);

            } catch (Exception e) {
                AppLogger.log(TAG + ": 初始化 WebView 失败: " + e.getMessage());
                callback.onFailure("初始化失败: " + e.getMessage());
            }
        });
    }

    /**
     * 同步获取设备令牌（阻塞，最多等待 timeoutMs）
     */
    public static String fetchDeviceTokenSync(Context context, long timeoutMs) {
        AtomicReference<String> result = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);

        fetchDeviceToken(context, new TokenCallback() {
            @Override
            public void onSuccess(String deviceToken) {
                result.set(deviceToken);
                latch.countDown();
            }
            @Override
            public void onFailure(String error) {
                result.set(null);
                latch.countDown();
            }
        });

        try {
            latch.await(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return result.get();
    }

    /**
     * 构建执行 SDK 的 HTML 页面
     */
    private static String buildSdkHtml() {
        return "<!DOCTYPE html>"
                + "<html><head><meta charset=\"UTF-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "</head><body>"
                + "<script>"
                + "window._smConf = {"
                + "  organization: '0yD85BjYvGFAvHaSQ1mc',"
                + "  appId: 'heybox_website',"
                + "  publicKey: 'MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCXj9exmI4nQjmT52iwr+yf7hAQ06bfSZHTAHUfRBYiagCf/whhd8es0R79wBigpiHLd28TKA8b8mGR8OiiI1hV+qfynCWihvp3mdj8MiiH6SU3lhro2hkfYzImZB0RmWr2zE4Xt1+A6Oyp6bf+W7JSxYUXHw3nNv7Td4jw4jEFKQIDAQAB',"
                + "  staticHost: 'static.portal101.cn',"
                + "  protocol: 'https',"
                + "  noNeedRetry: true,"
                + "  onError: function(code) {"
                + "    AndroidBridge.onError('SDK错误: ' + code);"
                + "  }"
                + "};"
                + "window._smReadyFuncs = [function() {"
                + "  var check = function() {"
                + "    try {"
                + "      var token = window.SMSdk && window.SMSdk.getDeviceId ? window.SMSdk.getDeviceId() : null;"
                + "      if (token && typeof token === 'string' && token.length > 10) {"
                + "        AndroidBridge.onToken(token);"
                + "      } else {"
                + "        setTimeout(check, 100);"
                + "      }"
                + "    } catch(e) {"
                + "      AndroidBridge.onError('获取令牌异常: ' + e.message);"
                + "    }"
                + "  };"
                + "  check();"
                + "}];"
                + "</script>"
                + "<script src=\"" + SDK_URL + "\"></script>"
                + "</body></html>";
    }

    /**
     * JSBridge 用于接收 WebView 中的结果
     */
    private static class JsBridge {
        private final TokenCallback callback;
        private final WebView webView;
        private volatile boolean completed = false;

        JsBridge(TokenCallback callback, WebView webView) {
            this.callback = callback;
            this.webView = webView;
        }

        boolean isCompleted() {
            return completed;
        }

        @JavascriptInterface
        public void onToken(String token) {
            if (completed) return;
            completed = true;
            AppLogger.log(TAG + ": 设备令牌获取成功");
            runOnMain(() -> {
                callback.onSuccess(token);
                webView.destroy();
            });
        }

        @JavascriptInterface
        public void onError(String error) {
            if (completed) return;
            completed = true;
            AppLogger.log(TAG + ": 设备令牌获取失败: " + error);
            runOnMain(() -> {
                callback.onFailure(error);
                webView.destroy();
            });
        }

        void timeout() {
            if (completed) return;
            completed = true;
            AppLogger.log(TAG + ": 设备令牌获取超时");
            runOnMain(() -> callback.onFailure("获取设备令牌超时"));
        }

        private void runOnMain(Runnable r) {
            new Handler(Looper.getMainLooper()).post(r);
        }
    }

    /**
     * 生成随机的设备 ID（UUID 格式）
     */
    public static String generateDeviceId() {
        return UUID.randomUUID().toString();
    }
}
