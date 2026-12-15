package com.feedyourhunger.backend.ingredientmap;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(MapSettings.class)
public class MapSettingsConfig {
}
