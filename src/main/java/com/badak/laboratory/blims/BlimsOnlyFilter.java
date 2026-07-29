/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.blims;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@ConditionalOnProperty(name={"app.blims-only"}, havingValue="true")
public class BlimsOnlyFilter
extends OncePerRequestFilter {
    private static final String[] ALLOWED_PREFIXES = new String[]{"/blims", "/css/", "/js/", "/img/", "/webjars/", "/error", "/favicon", "/logout", "/h2-console", "/wet-laboratory", "/lng-laboratory", "/gas-laboratory", "/oil-laboratory"};
    private static final String[] ANONYMOUS_ALLOWED = new String[]{"/", "/login", "/feedback"};

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!this.isAllowed(path)) {
            response.sendRedirect(request.getContextPath() + "/blims");
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean isAllowed(String path) {
        for (String p : ALLOWED_PREFIXES) {
            if (!path.startsWith(p)) continue;
            return true;
        }
        if (!this.isAuthenticated()) {
            for (String p : ANONYMOUS_ALLOWED) {
                if (!path.equals(p)) continue;
                return true;
            }
        }
        return false;
    }

    private boolean isAuthenticated() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.isAuthenticated() && !(a instanceof AnonymousAuthenticationToken);
    }
}

