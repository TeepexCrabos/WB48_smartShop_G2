package net.ent.etnc.smartshop.models.controller;

import net.ent.etnc.smartshop.dtos.LoginDto;
import net.ent.etnc.smartshop.dtos.TokenDto;
import net.ent.etnc.smartshop.dtos.UtilisateurConnecteDto;
import net.ent.etnc.smartshop.security.RoleRequis;
import net.ent.etnc.smartshop.models.entities.references.Role;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Connexion a l'API : /api/auth.
 */
@RequestMapping("/api/auth")
public interface ControllerAuth {

    /**
     * POST /api/auth/login, public : verifie login et mot de passe.
     * Le jeton est dans le corps (TokenDto) et dans l'en-tete Authorization de la reponse (facon prof).
     *
     * @param dto      login et mot de passe
     * @param response reponse HTTP, completee par chaque ComplementLogin (cookie du refresh token)
     * @return 200 et le jeton JWT ; 401 si les identifiants sont faux
     */
    @PostMapping({"/login", "/login/"})
    ResponseEntity<TokenDto> login(@Valid @RequestBody LoginDto dto, HttpServletResponse response);

    /**
     * GET /api/auth/me : utilisateur du jeton envoye.
     *
     * @param authentication utilisateur connecte (fourni par Spring Security)
     * @return 200, login (l'e-mail), prénom et rôle
     */
    @RoleRequis(Role.CLIENT)
    @GetMapping({"/me", "/me/"})
    ResponseEntity<UtilisateurConnecteDto> me(Authentication authentication);
}
