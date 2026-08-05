/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.config;

import com.badak.laboratory.config.ActivityLogInterceptor;
import com.badak.laboratory.config.PageAccessInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig
implements WebMvcConfigurer {
    private final ActivityLogInterceptor logInterceptor;
    private final PageAccessInterceptor pageAccessInterceptor;

    public WebMvcConfig(ActivityLogInterceptor logInterceptor, PageAccessInterceptor pageAccessInterceptor) {
        this.logInterceptor = logInterceptor;
        this.pageAccessInterceptor = pageAccessInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this.logInterceptor);
        // Tahap 2c: hak akses halaman module dibaca dari app_role_page.
        // Dipasang SETELAH logInterceptor supaya percobaan akses yang ditolak
        // tetap tercatat di activity log.
        registry.addInterceptor(this.pageAccessInterceptor).addPathPatterns("/blims/**");
    }
}
