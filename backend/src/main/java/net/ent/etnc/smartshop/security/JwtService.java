package net.ent.etnc.smartshop.security;

import net.ent.etnc.smartshop.models.entities.Utilisateur;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Generation et verification des jetons JWT (signes en HMAC-SHA256).
 * Le jeton contient le login (subject), le role et une date d'expiration : jamais le mot de passe.
 */
@Service
public class JwtService {

    /** Nom de la donnee du jeton qui porte le role. */
    public static final String CLAIM_ROLE = "role";

    /** Cle de signature. */
    private final SecretKey cle;

    /** Duree de validite d'un jeton. */
    private final Duration expiration;

    /**
     * @param properties parametres app.jwt ; leve WeakKeyException au demarrage si la cle fait moins de 256 bits
     */
    public JwtService(JwtProperties properties) {
        this.cle = Keys.hmacShaKeyFor(Decoders.BASE64.decode(properties.secret()));
        this.expiration = properties.expiration();
    }

    /**
     * @param utilisateur utilisateur qui vient de se connecter
     * @return jeton signe
     */
    public String genererToken(Utilisateur utilisateur) {
        Instant maintenant = Instant.now();
        return Jwts.builder()
                .subject(utilisateur.getLogin())
                .claim(CLAIM_ROLE, utilisateur.getRole().name())
                .issuedAt(Date.from(maintenant))
                .expiration(Date.from(maintenant.plus(expiration)))
                .signWith(cle)
                .compact();
    }

    /**
     * Verifie la signature et l'expiration du jeton.
     *
     * @param token jeton recu
     * @return le login contenu dans le jeton
     * @throws JwtException si le jeton est invalide, modifie ou expire
     */
    public String extraireLogin(String token) throws JwtException {
        Claims claims = Jwts.parser()
                .verifyWith(cle)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claims.getSubject();
    }

    /**
     * @return duree de validite d'un jeton
     */
    public Duration getExpiration() {
        return expiration;
    }
}
