/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.config;

import com.badak.laboratory.service.ActivityLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.Principal;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class ActivityLogInterceptor
implements HandlerInterceptor {
    private final ActivityLogService logService;

    public ActivityLogInterceptor(ActivityLogService logService) {
        this.logService = logService;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        String action;
        Principal principal = request.getUserPrincipal();
        if (principal == null) {
            return;
        }
        String method = request.getMethod();
        String uri = request.getRequestURI();
        String query = request.getQueryString();
        if (uri.startsWith("/css/") || uri.startsWith("/js/") || uri.startsWith("/img/") || uri.startsWith("/webjars/") || uri.startsWith("/h2-console/") || uri.startsWith("/ws-chat") || uri.startsWith("/favicon")) {
            return;
        }
        if ("GET".equals(method) && !uri.contains("/api/")) {
            this.logService.log(principal.getName(), "PAGE_VIEW", null, request.getRemoteAddr(), uri + (String)(query != null ? "?" + query : ""));
        } else if ("POST".equals(method) && (action = this.mapAction(uri)) != null) {
            this.logService.log(principal.getName(), action, null, request.getRemoteAddr(), uri);
        }
    }

    private String mapAction(String uri) {
        if (uri.contains("/stock/in")) {
            return "STOCK_IN";
        }
        if (uri.contains("/stock/out")) {
            return "STOCK_OUT";
        }
        if (uri.contains("/items/add") || uri.contains("/items/edit")) {
            return "ITEM_SAVE";
        }
        if (uri.contains("/items/delete")) {
            return "ITEM_DELETE";
        }
        if (uri.contains("/lhu/create") || uri.contains("/lhu/") && uri.contains("/edit")) {
            return "LHU_SAVE";
        }
        if (uri.contains("/lhu/") && uri.contains("/submit")) {
            return "LHU_SUBMIT";
        }
        if (uri.contains("/lhu/") && uri.contains("/review")) {
            return "LHU_REVIEW";
        }
        if (uri.contains("/lhu/") && uri.contains("/delete")) {
            return "LHU_DELETE";
        }
        if (uri.contains("/admin/users/add") || uri.contains("/admin/users/edit")) {
            return "USER_SAVE";
        }
        if (uri.contains("/admin/users/delete")) {
            return "USER_DELETE";
        }
        if (uri.contains("/categories/add")) {
            return "CATEGORY_ADD";
        }
        if (uri.contains("/racks/add")) {
            return "RACK_ADD";
        }
        if (uri.contains("/suppliers/add")) {
            return "SUPPLIER_ADD";
        }
        return null;
    }
}
