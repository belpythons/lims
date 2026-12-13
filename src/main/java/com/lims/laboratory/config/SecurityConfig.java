package com.lims.laboratory.config;

import com.lims.laboratory.config.LdapAuthenticationProvider;
import com.lims.laboratory.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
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

    /**
     * Catatan perubahan keamanan 30 Juli 2026 -- JANGAN dikembalikan tanpa alasan:
     *
     *  - "/h2-console/**" DIKELUARKAN dari daftar permitAll dan digabung ke aturan
     *    ROLE_ADMIN. Sebelumnya konsol database yang berisi data client asli bisa
     *    dibuka siapa saja di jaringan tanpa login. Konsolnya TIDAK dimatikan,
     *    hanya perlu login sebagai admin lebih dulu.
     *
     *  - frameOptions: disable() -> sameOrigin(). Pratinjau dokumen QMS memakai
     *    <iframe> ke "/qms/docs/file/..." yang same-origin, dan konsol H2
     *    juga memakai frame, jadi keduanya tetap jalan; yang ditutup adalah
     *    kemungkinan situs lain membungkus aplikasi ini (clickjacking).
     *
     * csrf().disable() SENGAJA masih dibiarkan di sini. Menyalakannya membuat
     * setiap POST tanpa token gagal, dan aplikasi ini punya ratusan form; itu
     * dikerjakan terpisah setelah semua POST diinventarisasi.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, DaoAuthenticationProvider daoAuthenticationProvider, LdapAuthenticationProvider ldapAuthenticationProvider) throws Exception {
        // Fase C: antMatchers dicocokkan Spring Security RELATIF terhadap context-path
        // (context-path otomatis dibuang sebelum dicocokkan) -- jadi "/media-file/**"
        // dan "/media-slot/**" di sini TIDAK diawali "" lagi (context-path yang
        // menyediakannya). Pola lain di bawah (/, /login, /admin/**, /h2-console/**,
        // dst) memang sudah tidak pernah berawalan /lims, tidak ikut berubah.
        http.authenticationProvider(daoAuthenticationProvider).authenticationProvider(ldapAuthenticationProvider).authorizeHttpRequests(auth -> ((AuthorizeHttpRequestsConfigurer.AuthorizedUrl)((AuthorizeHttpRequestsConfigurer.AuthorizedUrl)((AuthorizeHttpRequestsConfigurer.AuthorizedUrl)((AuthorizeHttpRequestsConfigurer.AuthorizedUrl)((AuthorizeHttpRequestsConfigurer.AuthorizedUrl)((AuthorizeHttpRequestsConfigurer.AuthorizedUrl)auth.antMatchers("/css/**", "/js/**", "/img/**", "/webjars/**")).permitAll().antMatchers("/", "/login", "/feedback", "/wet-laboratory", "/lng-laboratory", "/gas-laboratory", "/oil-laboratory", "/media-file/**", "/media-slot/**", "/api/gate/**")).permitAll().antMatchers("/admin/**", "/h2-console/**")).hasRole("ADMIN").antMatchers("/lab-data/shift-routine", "/lab-data/shift-routine/**")).hasAnyRole("ADMIN", "MANAGER", "SUPERVISOR", "REVIEWER").antMatchers("/lhu/review/**")).hasAnyRole("ADMIN", "REVIEWER", "MANAGER").anyRequest()).authenticated()).formLogin(form -> ((FormLoginConfigurer)((FormLoginConfigurer)((FormLoginConfigurer)form.loginPage("/login").loginProcessingUrl("/login")).defaultSuccessUrl(this.loginSuccessUrl, true)).failureUrl("/login?error=true")).permitAll()).logout(logout -> logout.logoutUrl("/logout").logoutSuccessUrl("/login?logout=true").invalidateHttpSession(true).deleteCookies("JSESSIONID").permitAll()).headers(headers -> headers.frameOptions(frame -> frame.sameOrigin())).csrf(csrf -> csrf.disable());
        return (SecurityFilterChain)http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
