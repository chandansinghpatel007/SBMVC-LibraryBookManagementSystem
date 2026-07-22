package com.csp.lbms.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;

    SecurityConfig(CustomUserDetailsService userDetailsService) {
        this.userDetailsService = userDetailsService;
    }

    @Bean 
    BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean 
    DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider auth =
            new DaoAuthenticationProvider(userDetailsService);
        auth.setPasswordEncoder(passwordEncoder());
        return auth;
    }

    @Bean 
    SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {
        http
            .authenticationProvider(authenticationProvider())
            .authorizeHttpRequests(auth -> auth

                // ── Public ──────────────────────────────────────────────
                .requestMatchers(
                    "/login", "/register",
                    "/css/**", "/js/**", "/images/**"
                ).permitAll()

                // ── ADMIN only ───────────────────────────────────────────
                .requestMatchers(
                    "/showNewBookForm",
                    "/saveBook",
                    "/showFormForUpdate/**",
                    "/deleteBook/**",
                    "/admin/**",
                    "/returnBook/**"
                ).hasRole("ADMIN")

                // ── Authenticated USER or ADMIN ──────────────────────────
                .requestMatchers(
                    "/",
                    "/myBooks",
                    "/profile",
                    "/changePassword",
                    "/reserveBook/**",
                    "/cancelReservation/**",
                    "/review/**",
                    "/api/charts/**"
                ).hasAnyRole("USER", "ADMIN")

                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/", true)
                .permitAll()
            )
            // ✅ Remember Me — 7-day cookie
            .rememberMe(remember -> remember
                .key("libraVaultSecretKey2025")
                .tokenValiditySeconds(7 * 24 * 60 * 60)
            )
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            );

        return http.build();
    }
}