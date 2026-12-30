package com.puch.autopunchapp.core.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class LogSanitizerTest {

    @Test
    public void headersAndQueryParameters_areMasked() {
        assertEquals("请求失败: Cookie: ***",
                LogSanitizer.sanitize("请求失败: Cookie: a=1; b=2"));
        assertEquals("Authorization: ***",
                LogSanitizer.sanitize("Authorization: Bearer secret-token"));
        assertEquals("GET /api?access_token=***&uid=1",
                LogSanitizer.sanitize("GET /api?access_token=real-token&uid=1"));
        assertEquals("password=***&ok=1",
                LogSanitizer.sanitize("password=hunter2&ok=1"));
    }

    @Test
    public void jsonCredentials_areMaskedWithoutDroppingOtherFields() {
        String input = "响应: {\"cookie\":\"SESSDATA=abc\",\"baidu_secret_key\":\"xyz\","
                + "\"pkey\":\"p1\",\"ok\":1}";
        String expected = "响应: {\"cookie\":\"***\",\"baidu_secret_key\":\"***\","
                + "\"pkey\":\"***\",\"ok\":1}";

        assertEquals(expected, LogSanitizer.sanitize(input));
    }

    @Test
    public void ordinaryStatusMessages_areNotCorrupted() {
        String message = "登录成功，Token 已更新；Cookie未配置；Authorization 为空；username=ok";
        assertEquals(message, LogSanitizer.sanitize(message));
        assertEquals(null, LogSanitizer.sanitize(null));
        assertEquals("", LogSanitizer.sanitize(""));
    }
}
