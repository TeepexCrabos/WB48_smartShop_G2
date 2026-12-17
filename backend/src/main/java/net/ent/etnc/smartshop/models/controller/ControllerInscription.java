package net.ent.etnc.smartshop.models.controller;

import jakarta.validation.Valid;
import net.ent.etnc.smartshop.dtos.InscriptionDto;
import net.ent.etnc.smartshop.dtos.UtilisateurConnecteDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Inscription d'un client : la seule route de /api/auth que le kit ne fournit pas.
 */
@RequestMapping("/api/auth")
public interface ControllerInscription {

    /**
     * POST /api/auth/register, public : crée un compte CLIENT actif. Il faut ensuite appeler /login pour avoir un jeton.
     *
     * @param dto nom, prénom, e-mail et mot de passe
     * @return 201, login, prénom et rôle ; 400 si un champ est invalide ; 409 si l'e-mail a déjà un compte
     */
    @PostMapping({"/register", "/register/"})
    ResponseEntity<UtilisateurConnecteDto> register(@Valid @RequestBody InscriptionDto dto);
}
