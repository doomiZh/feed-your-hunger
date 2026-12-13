package com.feedyourhunger.backend.config;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ImageResourcesConfig implements WebMvcConfigurer {

    private final Path imagesDirectory;

    public ImageResourcesConfig(@Value("${app.images.dir}") String imagesDirectory) {
        this.imagesDirectory = Path.of(imagesDirectory).toAbsolutePath().normalize();
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/img/**")
                .addResourceLocations(imagesDirectory.toUri().toString());
    }
}
