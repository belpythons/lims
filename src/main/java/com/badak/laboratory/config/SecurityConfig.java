/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.config;

import com.badak.laboratory.config.LdapAuthenticationProvider;
import com.badak.laboratory.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.annotation.web.configurers.FormLoginConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Value(value="${app.login-success-url:/home}")
    private String loginSuccessUrl;

    @Bean
    public DaoAuthenticationProvider daoAuthenticationProvider(UserService userService, PasswordEncoder encoder) {
        DaoAuthenticationProvider p = new DaoAuthenticationProvider();
        p.setUserDetailsService(userService);
        p.setPasswordEncoder(encoder);
        p.setHideUserNotFoundExceptions(false);
        return p;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, DaoAuthenticationProvider daoAuthenticationProvider, LdapAuthenticationProvider ldapAuthenticationProvider) throws Exception {
        http.authenticationProvider(daoAuthenticationProvider).authenticationProvider(ldapAuthenticationProvider).authorizeHttpRequests(auth -> ((AuthorizeHttpRequestsConfigurer.AuthorizedUrl)((AuthorizeHttpRequestsConfigurer.AuthorizedUrl)((AuthorizeHttpRequestsConfigurer.AuthorizedUrl)((AuthorizeHttpRequestsConfigurer.AuthorizedUrl)((AuthorizeHttpRequestsConfigurer.AuthorizedUrl)((AuthorizeHttpRequestsConfigurer.AuthorizedUrl)auth.requestMatchers("/css/**", "/js/**", "/img/**", "/webjars/**")).permitAll().requestMatchers("/", "/login", "/feedback", "/h2-console/**", "/wet-laboratory", "/lng-laboratory", "/gas-laboratory", "/oil-laboratory")).permitAll().requestMatchers("/admin/**")).hasRole("ADMIN").requestMatchers("/lab-data/shift-routine", "/lab-data/shift-routine/**")).hasAnyRole("ADMIN", "MANAGER", "SUPERVISOR", "REVIEWER").requestMatchers("/lhu/review/**")).hasAnyRole("ADMIN", "REVIEWER", "MANAGER").anyRequest()).authenticated()).formLogin(form -> ((FormLoginConfigurer)((FormLoginConfigurer)((FormLoginConfigurer)form.loginPage("/login").loginProcessingUrl("/login")).defaultSuccessUrl(this.loginSuccessUrl, true)).failureUrl("/login?error=true")).permitAll()).logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login?logout=true").invalidateHttpSession(true).deleteCookies("JSESSIONID").permitAll()).headers(headers -> headers.frameOptions(frame -> frame.disable())).csrf(csrf -> csrf.disable());
        return (SecurityFilterChain)http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
