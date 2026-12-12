package com.example.decisionevaluator.config;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

/**
 * UI languages: Finnish (default), English and Swedish. {@code ?lang=fi|en|sv} switches the language
 * and stores it in the {@code lang} cookie; other values are ignored. The browser's Accept-Language is
 * not used, so the UI is Finnish until the user picks another language. Texts are in
 * messages.properties (Finnish), messages_en.properties and messages_sv.properties.
 */
@Configuration
public class LocaleConfig implements WebMvcConfigurer {

    public static final Locale DEFAULT_LOCALE = Locale.of("fi");
    public static final List<Locale> SUPPORTED_LOCALES = List.of(DEFAULT_LOCALE, Locale.of("en"), Locale.of("sv"));
    static final String PARAMETER_AND_COOKIE_NAME = "lang";

    @Bean
    public LocaleResolver localeResolver() {
        return new SupportedLocaleCookieResolver();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        LocaleChangeInterceptor interceptor = new LocaleChangeInterceptor();
        interceptor.setParamName(PARAMETER_AND_COOKIE_NAME);
        interceptor.setIgnoreInvalidLocale(true);
        registry.addInterceptor(interceptor);
    }

    static boolean isSupported(Locale locale) {
        return locale != null && SUPPORTED_LOCALES.stream().anyMatch(l -> l.getLanguage().equals(locale.getLanguage()));
    }

    /** Cookie-based, limited to the supported languages; anything else falls back to Finnish. */
    static class SupportedLocaleCookieResolver extends CookieLocaleResolver {

        SupportedLocaleCookieResolver() {
            super(PARAMETER_AND_COOKIE_NAME);
            setDefaultLocale(DEFAULT_LOCALE);
            setCookieMaxAge(Duration.ofDays(365));
        }

        @Override
        public Locale resolveLocale(HttpServletRequest request) {
            Locale locale = super.resolveLocale(request);
            return isSupported(locale) ? Locale.of(locale.getLanguage()) : DEFAULT_LOCALE;
        }

        @Override
        public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
            if (locale == null || isSupported(locale)) {
                super.setLocale(request, response, locale == null ? null : Locale.of(locale.getLanguage()));
            }
        }
    }
}
