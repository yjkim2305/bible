package io.life.bible.infrastructure.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class BibleAuditWebConfig implements WebMvcConfigurer {

    private final BibleAuditInterceptor bibleAuditInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(bibleAuditInterceptor).addPathPatterns("/api/bible/**");
    }
}
