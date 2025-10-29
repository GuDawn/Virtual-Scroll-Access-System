package com.vsas.controller;

import org.junit.jupiter.api.Test;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.servlet.error.ErrorAttributes;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CustomErrorControllerTest {

    static class SimpleErrorAttributes implements ErrorAttributes {
        private final Map<String, Object> attrs;
        SimpleErrorAttributes(int status) {
            attrs = new HashMap<>();
            attrs.put("status", status);
        }
        @Override public Map<String, Object> getErrorAttributes(org.springframework.web.context.request.WebRequest webRequest, ErrorAttributeOptions options) { return attrs; }
        @Override public Throwable getError(org.springframework.web.context.request.WebRequest webRequest) { return null; }
    }

    @Test
    void handleError_forwardsBasedOnStatus() {
        CustomErrorController c404 = new CustomErrorController(new SimpleErrorAttributes(404));
        CustomErrorController c500 = new CustomErrorController(new SimpleErrorAttributes(500));
        CustomErrorController cOther = new CustomErrorController(new SimpleErrorAttributes(418));

        var req = new ServletWebRequest(new MockHttpServletRequest());
        assertEquals("forward:/error-404.html", c404.handleError(req));
        assertEquals("forward:/error-500.html", c500.handleError(req));
        assertEquals("forward:/error.html", cOther.handleError(req));
    }

    @Test
    void handleError_withoutStatusFallsBackToDefault() {
        ErrorAttributes attrs = new ErrorAttributes() {
            @Override
            public Map<String, Object> getErrorAttributes(org.springframework.web.context.request.WebRequest webRequest, ErrorAttributeOptions options) {
                return java.util.Collections.emptyMap();
            }
            @Override
            public Throwable getError(org.springframework.web.context.request.WebRequest webRequest) { return null; }
        };
        CustomErrorController controller = new CustomErrorController(attrs);
        var req = new ServletWebRequest(new MockHttpServletRequest());
        assertEquals("forward:/error.html", controller.handleError(req));
    }
}
