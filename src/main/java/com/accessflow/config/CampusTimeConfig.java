package com.accessflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.DateTimeException;
import java.time.ZoneId;

@Component
@ConfigurationProperties(prefix = "accessflow.campus")
public class CampusTimeConfig {

    private String timeZone = "Asia/Kolkata";

    public String getTimeZone() {
        return timeZone;
    }

    public void setTimeZone(String timeZone) {
        if (timeZone == null || timeZone.isBlank()) {
            throw new IllegalArgumentException("Campus time zone must not be blank");
        }

        try {
            ZoneId.of(timeZone);
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("Invalid campus time zone: " + timeZone, ex);
        }

        this.timeZone = timeZone;
    }

    public ZoneId getZoneId() {
        return ZoneId.of(timeZone);
    }
}
