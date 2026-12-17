package net.ent.etnc.smartshop.models.controller.impl;

import lombok.RequiredArgsConstructor;
import net.ent.etnc.smartshop.dtos.InscriptionDto;
import net.ent.etnc.smartshop.dtos.UtilisateurConnecteDto;
import net.ent.etnc.smartshop.models.controller.ControllerInscription;
import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.entities.references.Role;
import net.ent.etnc.smartshop.models.services.ServiceUtilisateur;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implémentation de {@link ControllerInscription}.
 */
@RestController
@RequiredArgsConstructor
public class ControllerInscriptionImpl implements ControllerInscription {

    private final ServiceUtilisateur serviceUtilisateur;

    @Override
    public ResponseEntity<UtilisateurConnecteDto> register(InscriptionDto dto) {
        // le rôle est toujours CLIENT ; le service vérifie l'e-mail et hache le mot de passe
        Utilisateur u = serviceUtilisateur.create(new Utilisateur(
                dto.getNom().trim(), dto.getPrenom().trim(), dto.getEmail(), dto.getMotDePasse(), Role.CLIENT));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new UtilisateurConnecteDto(u.getLogin(), u.getPrenom(), u.getRole()));
    }
}
