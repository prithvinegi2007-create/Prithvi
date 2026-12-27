package com.localservicesfinder.common.config;

import com.localservicesfinder.auth.service.AuthFailureHandler;
import com.localservicesfinder.auth.service.AuthSuccessHandler;
import com.localservicesfinder.auth.service.BlockedAccountFilter;
import com.localservicesfinder.auth.service.LoginRateLimitFilter;
import com.localservicesfinder.auth.service.RegistrationRateLimitFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final LoginRateLimitFilter loginRateLimitFilter;
    private final RegistrationRateLimitFilter registrationRateLimitFilter;
    private final BlockedAccountFilter blockedAccountFilter;
    private final AuthSuccessHandler authSuccessHandler;
    private final AuthFailureHandler authFailureHandler;

    public SecurityConfig(
        LoginRateLimitFilter loginRateLimitFilter,
        RegistrationRateLimitFilter registrationRateLimitFilter,
        BlockedAccountFilter blockedAccountFilter,
        AuthSuccessHandler authSuccessHandler,
        AuthFailureHandler authFailureHandler
    ) {
        this.loginRateLimitFilter = loginRateLimitFilter;
        this.registrationRateLimitFilter = registrationRateLimitFilter;
        this.blockedAccountFilter = blockedAccountFilter;
        this.authSuccessHandler = authSuccessHandler;
        this.authFailureHandler = authFailureHandler;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        HttpSessionRequestCache requestCache = new HttpSessionRequestCache();
        requestCache.setMatchingRequestParameterName(null);
        requestCache.setRequestMatcher(new AndRequestMatcher(
            new NegatedRequestMatcher(PathPatternRequestMatcher.pathPattern("/favicon.ico")),
            new NegatedRequestMatcher(PathPatternRequestMatcher.pathPattern("/error")),
            new NegatedRequestMatcher(PathPatternRequestMatcher.pathPattern("/css/**")),
            new NegatedRequestMatcher(PathPatternRequestMatcher.pathPattern("/js/**")),
            new NegatedRequestMatcher(PathPatternRequestMatcher.pathPattern("/images/**"))
        ));

        http
            .requestCache(cache -> cache.requestCache(requestCache))
            .addFilterBefore(loginRateLimitFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(registrationRateLimitFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(blockedAccountFilter, UsernamePasswordAuthenticationFilter.class)
            .exceptionHandling(errors -> errors.accessDeniedHandler((request, response, denied) -> {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                request.getRequestDispatcher("/errors/403").forward(request, response);
            }))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/",
                    "/search",
                    "/register",
                    "/login",
                    "/forgot-password",
                    "/reset-password",
                    "/privacy",
                    "/actuator/health",
                    "/favicon.ico",
                    "/css/**",
                    "/js/**",
                    "/images/**",
                    "/fonts/**",
                    "/media/**",
                    "/error",
                    "/errors/**"
                ).permitAll()
                .requestMatchers(HttpMethod.GET, "/providers/*").permitAll()
                .requestMatchers(HttpMethod.POST, "/providers/*/message").hasRole("CUSTOMER")
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/account/**", "/inbox", "/chat/**").authenticated()
                .requestMatchers("/providers/*/recommend").hasRole("CUSTOMER")
                .requestMatchers("/recommendations/**").hasRole("CUSTOMER")
                .requestMatchers("/provider/**").hasRole("PROVIDER")
                .anyRequest().denyAll()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .successHandler(authSuccessHandler)
                .failureHandler(authFailureHandler)
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
            )
            .sessionManagement(session -> session
                .sessionFixation(fixation -> fixation.changeSessionId())
            )
            .csrf(Customizer.withDefaults());
        http.headers(headers -> headers
            .contentTypeOptions(Customizer.withDefaults())
            .referrerPolicy(policy -> policy.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
            .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'; script-src 'self' https://cdn.jsdelivr.net; style-src 'self' 'unsafe-inline' https://cdn.jsdelivr.net; font-src 'self' https://cdn.jsdelivr.net; img-src 'self' data: https://res.cloudinary.com; connect-src 'self'; frame-ancestors 'self'; base-uri 'self'; form-action 'self'"))
        );
        return http.build();
    }
}
