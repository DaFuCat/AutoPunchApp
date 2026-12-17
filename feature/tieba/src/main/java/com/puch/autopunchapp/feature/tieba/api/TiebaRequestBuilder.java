package com.puch.autopunchapp.feature.tieba.api;

import com.puch.autopunchapp.core.util.CryptoUtil;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public class TiebaRequestBuilder {
    private static final String SIGN_KEY = "36770b1f34c9bbf2e7d1a99d2b82fa9e";

    private final LinkedHashMap<String, String> params = new LinkedHashMap<>();

    public TiebaRequestBuilder addParam(String key, String value) {
        params.put(key, value != null ? value : "");
        return this;
    }

    public String buildBody() {
        StringBuilder signBuilder = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            signBuilder.append(entry.getKey()).append("=").append(entry.getValue());
        }
        signBuilder.append(SIGN_KEY);
        String sign = CryptoUtil.md5(signBuilder.toString());

        StringBuilder bodyBuilder = new StringBuilder();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (bodyBuilder.length() > 0) {
                bodyBuilder.append("&");
            }
            bodyBuilder.append(entry.getKey()).append("=");
            try {
                bodyBuilder.append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8.name()));
            } catch (UnsupportedEncodingException e) {
                bodyBuilder.append(entry.getValue());
            }
        }
        bodyBuilder.append("&sign=").append(sign);
        return bodyBuilder.toString();
    }

    public static String buildLikeParams(String portrait, String pageNum, String pageSize) {
        return new TiebaRequestBuilder()
                .addParam("_client_type", "20")
                .addParam("pn", pageNum)
                .addParam("portrait", portrait)
                .addParam("rn", pageSize)
                .addParam("subapp_type", "pc")
                .buildBody();
    }

    public static String buildSignParams(String fid, String kw, String tbs) {
        return new TiebaRequestBuilder()
                .addParam("_client_type", "20")
                .addParam("fid", fid)
                .addParam("kw", kw)
                .addParam("sample_id", "")
                .addParam("sign_from", "frs")
                .addParam("subapp_type", "pc")
                .addParam("tbs", tbs)
                .buildBody();
    }

    public static String buildTbsParams() {
        return new TiebaRequestBuilder()
                .buildBody();
    }
}
