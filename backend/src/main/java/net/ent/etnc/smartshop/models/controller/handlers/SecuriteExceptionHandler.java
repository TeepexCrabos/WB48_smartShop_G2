package net.ent.etnc.smartshop.models.controller.handlers;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Refus de Spring Security leves dans un controller, traites AVANT le GlobalExceptionHandler
 * (Order : sinon son handler de Exception renverrait une 500).
 * Fichier a part : le GlobalExceptionHandler du socle reste valable sans Spring Security.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SecuriteExceptionHandler {

    /**
     * Refus d'un RoleRequis. Comme dans le cours (circuit 2, @PreAuthorize) : personne de connecte
     * (jeton absent ou expire) = 401, pour que le front tente un refresh ; connecte mais role trop faible = 403.
     *
     * @param e refus d'acces
     * @return 401 ou 403 et un message
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<String> handleAccessDenied(AccessDeniedException e) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth instanceof AnonymousAuthenticationToken || !auth.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Session expiree : veuillez vous reconnecter");
        }
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Acces refuse : role insuffisant");
    }

    /**
     * Compte désactivé par un administrateur (RG3) : message à part, sinon le client croirait s'être trompé de mot de passe.
     *
     * @param e refus de connexion
     * @return 401 et un message
     */
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<String> handleCompteDesactive(DisabledException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Ce compte est désactivé : contactez l'administrateur");
    }

    /**
     * Login ou mot de passe faux sur /api/auth/login : meme message dans tous les cas
     * (ne pas dire lequel des deux est faux).
     *
     * @param e echec d'authentification
     * @return 401 et un message
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<String> handleAuthentication(AuthenticationException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Identifiants invalides");
    }
}
