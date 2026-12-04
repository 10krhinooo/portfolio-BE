package com.kimangaVictor.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitServiceTest {

    @Test
    void xRealIp_winsOverForwardedFor() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Real-IP", "203.0.113.7");
        request.addHeader("X-Forwarded-For", "198.51.100.1, 203.0.113.9");

        assertThat(RateLimitService.clientKey(request)).isEqualTo("203.0.113.7");
    }

    @Test
    void spoofedForwardedFor_usesRightMostEntryAppendedByProxy() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "1.2.3.4, 5.6.7.8 , 203.0.113.9");

        assertThat(RateLimitService.clientKey(request)).isEqualTo("203.0.113.9");
    }

    @Test
    void noProxyHeaders_fallsBackToRemoteAddr() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("192.0.2.44");

        assertThat(RateLimitService.clientKey(request)).isEqualTo("192.0.2.44");
    }

    @Test
    void blankProxyHeaders_fallBackToRemoteAddr() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Real-IP", " ");
        request.addHeader("X-Forwarded-For", " , ");
        request.setRemoteAddr("192.0.2.44");

        assertThat(RateLimitService.clientKey(request)).isEqualTo("192.0.2.44");
    }
}
