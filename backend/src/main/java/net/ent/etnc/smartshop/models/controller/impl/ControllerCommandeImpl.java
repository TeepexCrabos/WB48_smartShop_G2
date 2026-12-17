
package net.ent.etnc.smartshop.models.controller.impl;

import lombok.RequiredArgsConstructor;
import net.ent.etnc.smartshop.dtos.CommandeDto;
import net.ent.etnc.smartshop.models.controller.ControllerCommande;
import net.ent.etnc.smartshop.models.services.ServiceCommande;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Implémentation du contrôleur d'historique.
 */
@RestController
@RequiredArgsConstructor
public class ControllerCommandeImpl implements ControllerCommande {

    private final ServiceCommande serviceCommande;

    @Override
    public ResponseEntity<List<CommandeDto>> historique(
        Authentication authentication
    ) {
        return ResponseEntity.ok(
            serviceCommande.historique(authentication.getName())
        );
    }
}
