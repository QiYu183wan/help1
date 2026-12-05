package com.help.security;

import com.help.config.JwtProperties;
import com.help.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * JWT 生成与解析。sub 存用户ID，同时保留 username 便于过滤器加载用户。
 */
@Component
public class JwtTokenProvider {

    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_REFRESH = "refresh";

    private final JwtProperties properties;
    private SecretKey key;

    public JwtTokenProvider(JwtProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        if (properties.getSecret() == null || properties.getSecret().isBlank()) {
            throw new IllegalStateException("JWT_SECRET 未配置");
        }
        byte[] keyBytes = Decoders.BASE64.decode(properties.getSecret());
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET 解码后至少需要 32 字节");
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(User user, List<String> roles) {
        return generateToken(user, roles, TYPE_ACCESS, properties.getAccessTokenExpirationSeconds());
    }

    public String generateRefreshToken(User user, List<String> roles) {
        return generateToken(user, roles, TYPE_REFRESH, properties.getRefreshTokenExpirationSeconds());
    }

    private String generateToken(User user, List<String> roles, String type, long expiresInSeconds) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expiresInSeconds * 1000L);
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("username", user.getUsername())
                .claim("roles", roles)
                .claim("type", type)
                .id(UUID.randomUUID().toString())
                .issuedAt(now)
                .expiration(expiration)
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String getUsername(Claims claims) {
        return claims.get("username", String.class);
    }

    public String getType(Claims claims) {
        return claims.get("type", String.class);
    }

    public long getAccessTokenExpirationSeconds() {
        return properties.getAccessTokenExpirationSeconds();
    }
}
