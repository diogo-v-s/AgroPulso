package com.agropulso.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Component
public class RequestInfo {

    public String ip() {
        try {
            HttpServletRequest request = current();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        } catch (Exception e) {
            return null;
        }
    }

    public String userAgent() {
        try {
            String ua = current().getHeader("User-Agent");
            return ua == null ? null : ua.substring(0, Math.min(ua.length(), 255));
        } catch (Exception e) {
            return null;
        }
    }

    private HttpServletRequest current() {
        return ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest();
    }
}
