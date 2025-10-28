package com.vsas.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/error-404").setViewName("forward:/error-404.html");
        registry.addViewController("/error-500").setViewName("forward:/error-500.html");
        registry.addViewController("/error-general").setViewName("forward:/error.html");
    }
}
