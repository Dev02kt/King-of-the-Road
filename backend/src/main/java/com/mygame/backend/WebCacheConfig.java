package com.mygame.backend;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebCacheConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        // Always retrieve the latest GWT application loader
        registry.addResourceHandler("/html/*.nocache.js")
            .addResourceLocations("classpath:/static/html/")
            .setCacheControl(CacheControl.noStore())
            .setUseLastModified(false);
    }
}
