package net.ent.etnc.smartshop.security;

import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.services.ServiceRefreshToken;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Cookie du refresh token : httpOnly (illisible par le JavaScript d'une page), SameSite=Strict,
 * envoye seulement vers /api/auth. Pose au login (ComplementLogin de Securite JWT ETNC), renouvele par /refresh.
 */
@Component
@RequiredArgsConstructor
public class CookieRefresh implements ComplementLogin {

    /** Nom du cookie. */
    public static final String NOM = "refresh_token";

    /** Creation des refresh tokens. */
    private final ServiceRefreshToken serviceRefreshToken;

    /** Duree de vie du cookie = celle du refresh token. */
    @Value("${app.jwt.refresh-expiration:7d}")
    private Duration duree;

    /** Cookie reserve a HTTPS : true en production (app.jwt.cookie-secure). */
    @Value("${app.jwt.cookie-secure:false}")
    private boolean secure;

    @Override
    public void completer(Utilisateur utilisateur, HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, creer(serviceRefreshToken.creer(utilisateur)).toString());
    }

    /**
     * @param brut token brut
     * @return cookie qui le porte
     */
    public ResponseCookie creer(String brut) {
        return ResponseCookie.from(NOM, brut).httpOnly(true).secure(secure).sameSite("Strict")
                .path("/api/auth").maxAge(duree).build();
    }

    /**
     * @return cookie vide qui efface celui du navigateur (meme nom, meme chemin)
     */
    public ResponseCookie effacer() {
        return ResponseCookie.from(NOM, "").httpOnly(true).secure(secure).sameSite("Strict")
                .path("/api/auth").maxAge(0).build();
    }
}
