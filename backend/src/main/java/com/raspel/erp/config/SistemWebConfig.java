package com.raspel.erp.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class SistemWebConfig implements WebMvcConfigurer {
    private final CihazEngelInterceptor cihazEngelInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(cihazEngelInterceptor).addPathPatterns("/api/**");
    }
}
