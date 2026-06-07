package com.ofd2pdf.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Value("${ofd.fonts.dir:}")
    private String fontsDir;

    @Bean
    public FontConfig fontConfig() {
        return new FontConfig(fontsDir);
    }
}
