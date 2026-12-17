package net.ent.etnc.smartshop.models.controller.impl;

import lombok.RequiredArgsConstructor;
import net.ent.etnc.smartshop.dtos.CommandeDto;
import net.ent.etnc.smartshop.dtos.PanierDto;
import net.ent.etnc.smartshop.models.controller.ControllerPanier;
import net.ent.etnc.smartshop.models.services.ServicePanier;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RestController;

/**
 * Implémentation de {@link ControllerPanier}.
 */
@RestController
@RequiredArgsConstructor
public class ControllerPanierImpl implements ControllerPanier {

    private final ServicePanier servicePanier;

    @Override
    public ResponseEntity<PanierDto> lire(Authentication authentication) {
        return ResponseEntity.ok(servicePanier.lire(authentication.getName()));
    }

    @Override
    public ResponseEntity<PanierDto> ajouter(Long idConfiguration, Authentication authentication) {
        return ResponseEntity.ok(servicePanier.ajouter(authentication.getName(), idConfiguration));
    }

    @Override
    public ResponseEntity<PanierDto> retirer(Long idConfiguration, Authentication authentication) {
        return ResponseEntity.ok(servicePanier.retirer(authentication.getName(), idConfiguration));
    }

    @Override
    public ResponseEntity<CommandeDto> valider(Authentication authentication) {
        return ResponseEntity.ok(servicePanier.valider(authentication.getName()));
    }
}
