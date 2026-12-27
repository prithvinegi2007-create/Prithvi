package com.localservicesfinder.common.config;

import com.localservicesfinder.auth.service.AuthService;
import com.localservicesfinder.auth.service.CustomUserPrincipal;
import org.springframework.beans.factory.ObjectProvider;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;
import java.util.Locale;
import java.time.Duration;
import org.springframework.core.env.Environment;

@Configuration
public class LocaleConfig implements WebMvcConfigurer {
    private final HandlerInterceptor userLanguagePreferenceInterceptor;
    private final Environment environment;
    public LocaleConfig(ObjectProvider<AuthService> authServices, Environment environment) {
        this.environment=environment;
        this.userLanguagePreferenceInterceptor = new HandlerInterceptor() {
            @Override public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                String lang=request.getParameter("lang");
                if(lang==null) return true;
                if(!lang.equals("en")&&!lang.equals("hi")) { response.setStatus(HttpServletResponse.SC_BAD_REQUEST); return false; }
                Authentication auth=SecurityContextHolder.getContext().getAuthentication();
                if(auth!=null && auth.isAuthenticated() && auth.getPrincipal() instanceof CustomUserPrincipal user) authServices.getObject().updateLanguage(user.getId(),lang);
                return true;
            }
        };
    }
    @Bean public LocaleResolver localeResolver() {
        CookieLocaleResolver resolver=new CookieLocaleResolver("SERVICEKART_LANG");
        resolver.setDefaultLocale(Locale.ENGLISH);
        resolver.setCookiePath("/");
        resolver.setCookieMaxAge(Duration.ofDays(365));
        resolver.setCookieHttpOnly(true);
        resolver.setCookieSameSite("Lax");
        resolver.setCookieSecure(environment.matchesProfiles("prod"));
        return resolver;
    }
    @Bean public LocaleChangeInterceptor localeChangeInterceptor() { LocaleChangeInterceptor interceptor=new LocaleChangeInterceptor(); interceptor.setParamName("lang"); return interceptor; }
    @Override public void addInterceptors(InterceptorRegistry registry) { registry.addInterceptor(localeChangeInterceptor()); registry.addInterceptor(userLanguagePreferenceInterceptor); }
}


