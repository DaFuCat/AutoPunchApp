package com.puch.autopunchapp.feature.checkin.service.helper;

import com.puch.autopunchapp.feature.checkin.ui.activity.CaptchaInputActivity;

import android.content.Context;
import android.content.Intent;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * 验证码手动输入辅助类（单例）
 * 负责在后台线程中弹出验证码输入界面，并同步等待用户输入结果
 */
public class CaptchaInputHelper {

    private static final CaptchaInputHelper INSTANCE = new CaptchaInputHelper();
    private static final long TIMEOUT_MINUTES = 5;

    private final Object lock = new Object();
    private CountDownLatch latch;
    private volatile String result;
    private volatile boolean cancelled;

    private CaptchaInputHelper() {
    }

    public static CaptchaInputHelper getInstance() {
        return INSTANCE;
    }

    /**
     * 请求用户手动输入验证码
     *
     * @param context   上下文
     * @param base64Img 验证码图片 Base64
     * @return 用户输入的验证码，取消或超时返回 null
     */
    public String requestInput(Context context, String base64Img) {
        synchronized (lock) {
            this.result = null;
            this.cancelled = false;
            this.latch = new CountDownLatch(1);
        }

        Intent intent = new Intent(context, CaptchaInputActivity.class);
        intent.putExtra("captcha_img", base64Img);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);

        try {
            latch.await(TIMEOUT_MINUTES, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        return cancelled ? null : result;
    }

    /**
     * 提交用户输入的验证码结果
     */
    public void submit(String result) {
        synchronized (lock) {
            this.result = result;
            this.cancelled = false;
        }
        if (latch != null) {
            latch.countDown();
        }
    }

    /**
     * 取消输入
     */
    public void cancel() {
        synchronized (lock) {
            this.cancelled = true;
            this.result = null;
        }
        if (latch != null) {
            latch.countDown();
        }
    }
}
