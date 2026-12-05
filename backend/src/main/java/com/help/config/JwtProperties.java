package com.help.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "help.jwt")
public class JwtProperties {
    private String secret;
    private long accessTokenExpirationSeconds = 7200;
    private long refreshTokenExpirationSeconds = 604800;
}
