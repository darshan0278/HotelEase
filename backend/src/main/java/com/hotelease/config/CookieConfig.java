package com.hotelease.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "cookie")
@Data
public class CookieConfig {
    private boolean secure = false;
    private String sameSite = "Lax";
    private boolean httpOnly = true;
}