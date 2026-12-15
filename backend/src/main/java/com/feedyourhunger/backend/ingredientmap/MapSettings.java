package com.feedyourhunger.backend.ingredientmap;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.map")
public record MapSettings(List<Integer> radiosKm, int radioPorDefectoKm) {

    public MapSettings {
        radiosKm = radiosKm == null || radiosKm.isEmpty() ? List.of(3, 5, 7, 10) : List.copyOf(radiosKm);
        if (!radiosKm.contains(radioPorDefectoKm)) {
            radioPorDefectoKm = radiosKm.contains(5) ? 5 : radiosKm.get(0);
        }
    }
}
