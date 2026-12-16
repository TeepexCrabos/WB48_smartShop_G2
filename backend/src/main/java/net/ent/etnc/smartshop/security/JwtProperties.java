package net.ent.etnc.smartshop.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Parametres JWT lus dans application.yaml (app.jwt.*, abreviation ymljwt).
 *
 * @param secret     cle de signature HMAC-SHA256, encodee en Base64 (32 octets minimum)
 * @param expiration duree de validite d'un jeton (ex. 1h, 30m)
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, Duration expiration) {
}
