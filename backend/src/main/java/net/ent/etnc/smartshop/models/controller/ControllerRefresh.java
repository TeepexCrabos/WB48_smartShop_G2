package net.ent.etnc.smartshop.models.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Renouvellement et fin de session : /api/auth/refresh et /api/auth/logout (publics : ils lisent le cookie).
 */
@RequestMapping("/api/auth")
public interface ControllerRefresh {

    /**
     * POST /api/auth/refresh : nouveau jeton JWT a partir du cookie du refresh token, puis rotation du cookie.
     *
     * @param brut cookie du refresh token
     * @return 200, TokenDto et nouveau cookie ; 401, message "Session expiree" et cookie efface si le token est absent, expire, deja utilise
     */
    @PostMapping({"/refresh", "/refresh/"})
    ResponseEntity<?> refresh(@CookieValue(name = "refresh_token", required = false) String brut);

    /**
     * POST /api/auth/logout : revoque le refresh token et efface le cookie. Le jeton JWT reste valable jusqu'a son expiration.
     *
     * @param brut cookie du refresh token
     * @return 204 et cookie efface
     */
    @PostMapping({"/logout", "/logout/"})
    ResponseEntity<Void> logout(@CookieValue(name = "refresh_token", required = false) String brut);
}
