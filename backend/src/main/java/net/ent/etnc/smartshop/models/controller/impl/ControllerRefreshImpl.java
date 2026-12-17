package net.ent.etnc.smartshop.models.controller.impl;

import net.ent.etnc.smartshop.dtos.TokenDto;
import net.ent.etnc.smartshop.security.CookieRefresh;
import net.ent.etnc.smartshop.security.JwtService;
import net.ent.etnc.smartshop.models.controller.ControllerRefresh;
import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.services.ServiceRefreshToken;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implementation de {@link ControllerRefresh}.
 */
@RestController
@RequiredArgsConstructor
public class ControllerRefreshImpl implements ControllerRefresh {

    /** Rotation et revocation des refresh tokens. */
    private final ServiceRefreshToken serviceRefreshToken;

    /** Fabrication du jeton JWT. */
    private final JwtService jwtService;

    /** Fabrication du cookie. */
    private final CookieRefresh cookieRefresh;

    /** Message du 401 : le client doit refaire un login. */
    private static final String SESSION_EXPIREE = "Session expiree : veuillez vous reconnecter";

    @Override
    public ResponseEntity<?> refresh(String brut) {
        if (brut == null || brut.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(SESSION_EXPIREE);
        }
        try {
            ServiceRefreshToken.Rotation rotation = serviceRefreshToken.tourner(brut);
            Utilisateur utilisateur = rotation.utilisateur();
            String jeton = jwtService.genererToken(utilisateur);
            return ResponseEntity.ok()
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + jeton)
                    .header(HttpHeaders.SET_COOKIE, cookieRefresh.creer(rotation.nouveauBrut()).toString())
                    .body(TokenDto.builder()
                            .token(jeton)
                            .expireDans(jwtService.getExpiration().toSeconds())
                            .login(utilisateur.getLogin())
                            .prenom(utilisateur.getPrenom())
                            .role(utilisateur.getRole())
                            .build());
        } catch (ServiceRefreshToken.SessionInvalideException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .header(HttpHeaders.SET_COOKIE, cookieRefresh.effacer().toString())
                    .body(SESSION_EXPIREE);
        }
    }

    @Override
    public ResponseEntity<Void> logout(String brut) {
        if (brut != null && !brut.isBlank()) {
            serviceRefreshToken.revoquer(brut);
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieRefresh.effacer().toString())
                .build();
    }
}
