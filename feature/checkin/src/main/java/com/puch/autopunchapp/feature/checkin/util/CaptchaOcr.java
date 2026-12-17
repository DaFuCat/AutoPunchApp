package com.puch.autopunchapp.feature.checkin.util;

import com.puch.autopunchapp.feature.checkin.R;
import com.puch.autopunchapp.core.util.AppSettings;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class CaptchaOcr {

    private final OkHttpClient httpClient;
    private final AppSettings settings;

    private String baiduAccessToken;
    private Instant baiduTokenExpireTime;

    public CaptchaOcr(OkHttpClient httpClient, AppSettings settings) {
        this.httpClient = httpClient;
        this.settings = settings;
    }

    public String recognizeAndSolve(String base64Img) throws Exception {
        String text = recognizeViaBaiduOcr(base64Img);
        return solveExpression(text);
    }

    public OcrResult recognizeAndSolveWithDetail(String base64Img) throws Exception {
        String text = recognizeViaBaiduOcr(base64Img);
        String result = solveExpression(text);
        return new OcrResult(text, result);
    }

    public static class OcrResult {
        public final String rawText;
        public final String result;

        public OcrResult(String rawText, String result) {
            this.rawText = rawText;
            this.result = result;
        }
    }

    private String solveExpression(String text) {
        Pattern pattern = Pattern.compile("(\\d+)\\s*([+\\-\\u00d7\\u00f7*/])\\s*(\\d+)");
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            int a = Integer.parseInt(matcher.group(1));
            String op = matcher.group(2);
            int b = Integer.parseInt(matcher.group(3));

            int result = switch (op) {
                case "+" -> a + b;
                case "-" -> a - b;
                case "\u00d7", "*" -> a * b;
                case "\u00f7", "/" -> b != 0 ? a / b : 0;
                default -> throw new IllegalArgumentException("未知运算符: " + op);
            };
            return String.valueOf(result);
        }
        throw new IllegalArgumentException("无法解析算式: " + text);
    }

    private void refreshBaiduToken() throws Exception {
        if (baiduAccessToken != null && baiduTokenExpireTime != null
                && Instant.now().isBefore(baiduTokenExpireTime.minusSeconds(300))) {
            return;
        }

        String apiKey = settings.getBaiduApiKey();
        String secretKey = settings.getBaiduSecretKey();
        if (apiKey.isEmpty() || secretKey.isEmpty()) {
            throw new RuntimeException("百度云 OCR 未配置 API Key 和 Secret Key");
        }

        String body = "grant_type=client_credentials"
                + "&client_id=" + URLEncoder.encode(apiKey, "UTF-8")
                + "&client_secret=" + URLEncoder.encode(secretKey, "UTF-8");

        Request request = new Request.Builder()
                .url("https://aip.baidubce.com/oauth/2.0/token")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .post(RequestBody.create(body, okhttp3.MediaType.parse("application/x-www-form-urlencoded")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            String respBody = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new RuntimeException("获取百度云 token 失败: HTTP " + response.code());
            }
            JSONObject json = new JSONObject(respBody);
            baiduAccessToken = json.getString("access_token");
            long expiresIn = json.optLong("expires_in", 2592000);
            baiduTokenExpireTime = Instant.now().plusSeconds(expiresIn);
        }
    }

    private String recognizeViaBaiduOcr(String base64Img) throws Exception {
        refreshBaiduToken();

        String data = base64Img.contains(",") ? base64Img.substring(base64Img.indexOf(",") + 1) : base64Img;
        String body = "image=" + URLEncoder.encode(data, "UTF-8");

        String url = "https://aip.baidubce.com/rest/2.0/ocr/v1/general_basic?access_token=" + baiduAccessToken;

        Request request = new Request.Builder()
                .url(url)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .post(RequestBody.create(body, okhttp3.MediaType.parse("application/x-www-form-urlencoded")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            String respBody = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful()) {
                throw new RuntimeException("百度云 OCR 识别失败: HTTP " + response.code());
            }

            JSONObject json = new JSONObject(respBody);
            if (!json.has("words_result") || json.getJSONArray("words_result").length() == 0) {
                throw new RuntimeException("百度云 OCR 未返回识别结果: " + respBody);
            }

            JSONArray wordsResult = json.getJSONArray("words_result");
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < wordsResult.length(); i++) {
                sb.append(wordsResult.getJSONObject(i).getString("words"));
            }
            return sb.toString().trim().replaceAll("\\s+", "");
        }
    }
}
