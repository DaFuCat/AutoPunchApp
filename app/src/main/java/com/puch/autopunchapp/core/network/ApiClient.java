package com.puch.autopunchapp.core.network;

import com.puch.autopunchapp.core.config.AppConfig;
import com.puch.autopunchapp.core.util.RequestSignUtil;

import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * 统一 HTTP 请求执行器
 * 封装 OkHttp 的通用执行逻辑，提供简洁的同步请求接口
 */
public class ApiClient {

    private final OkHttpClient httpClient;

    public ApiClient() {
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(AppConfig.HTTP_CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(AppConfig.HTTP_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build();
    }

    public ApiClient(OkHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    /**
     * 同步执行请求并返回响应字符串
     *
     * @param request 已构建好的 OkHttp Request
     * @return 响应体字符串，失败返回空字符串
     */
    public String execute(Request request) throws Exception {
        try (Response response = httpClient.newCall(request).execute()) {
            return response.body() != null ? response.body().string() : "";
        }
    }

    /**
     * 同步执行请求并自动添加 X-Request-Sign 签名头
     * 用于模拟官方APP的请求签名机制
     */
    public String signAndExecute(Request request) throws Exception {
        String url = request.url().toString();
        String sign = RequestSignUtil.buildRequestSign(url);
        Request signedRequest = request.newBuilder()
                .header(RequestSignUtil.getHeaderName(), sign)
                .build();
        return execute(signedRequest);
    }

    /**
     * 从响应字符串中提取业务 code
     * 兼容打卡系统的 JSON 响应格式
     */
    public static int parseBusinessCode(String body) {
        if (body == null) return -1;
        if (body.contains("\"code\":401")) return 401;
        if (body.contains("\"code\":200")) return 200;
        return -1;
    }

    public OkHttpClient getHttpClient() {
        return httpClient;
    }

    /**
     * 从 JSON 字符串中提取指定字段的值
     * 支持字符串和数字类型，无需引入完整 JSON 库
     */
    public static String extractJsonField(String json, String fieldName) {
        if (json == null || fieldName == null) return null;
        Pattern pattern = Pattern.compile("\"" + fieldName + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return matcher.group(1);
        }
        Pattern numPattern = Pattern.compile("\"" + fieldName + "\"\\s*:\\s*([^,\\}]+)");
        Matcher numMatcher = numPattern.matcher(json);
        if (numMatcher.find()) {
            String val = numMatcher.group(1).trim();
            if (val.startsWith("\"") && val.endsWith("\"")) {
                return val.substring(1, val.length() - 1);
            }
            return val;
        }
        return null;
    }
}
