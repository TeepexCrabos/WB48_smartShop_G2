package net.ent.etnc.smartshop.models.controller.impl;

import net.ent.etnc.smartshop.dtos.LoginDto;
import net.ent.etnc.smartshop.dtos.TokenDto;
import net.ent.etnc.smartshop.dtos.UtilisateurConnecteDto;
import net.ent.etnc.smartshop.security.ComplementLogin;
import net.ent.etnc.smartshop.security.JwtService;
import net.ent.etnc.smartshop.models.controller.ControllerAuth;
import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.services.ServiceUtilisateur;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Implementation de {@link ControllerAuth}.
 */
@RestController
@RequiredArgsConstructor
public class ControllerAuthImpl implements ControllerAuth {

    /** Verification du login et du mot de passe. */
    private final AuthenticationManager authenticationManager;

    /** Acces aux utilisateurs. */
    private final ServiceUtilisateur serviceUtilisateur;

    /** Fabrication du jeton. */
    private final JwtService jwtService;

    /** Ce qu'un autre modele ajoute au login (Refresh Token ETNC : le cookie) ; liste vide sinon. */
    private final List<ComplementLogin> complements;

    @Override
    public ResponseEntity<TokenDto> login(LoginDto dto, HttpServletResponse response) {
        // verifie le mot de passe contre le hash BCrypt en base : BadCredentialsException (401) sinon
        authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(dto.getLogin(), dto.getMotDePasse()));
        Utilisateur utilisateur = serviceUtilisateur.findByLogin(dto.getLogin())
                .orElseThrow(() -> new BadCredentialsException("Identifiants invalides"));
        String jeton = jwtService.genererToken(utilisateur);
        complements.forEach(c -> c.completer(utilisateur, response));
        return ResponseEntity.ok()
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + jeton)
                .body(TokenDto.builder()
                .token(jeton)
                .expireDans(jwtService.getExpiration().toSeconds())
                .login(utilisateur.getLogin())
                .prenom(utilisateur.getPrenom())
                .role(utilisateur.getRole())
                .build());
    }

    @Override
    public ResponseEntity<UtilisateurConnecteDto> me(Authentication authentication) {
        return serviceUtilisateur.findByLogin(authentication.getName())
                .map(u -> ResponseEntity.ok(new UtilisateurConnecteDto(u.getLogin(), u.getPrenom(), u.getRole())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
