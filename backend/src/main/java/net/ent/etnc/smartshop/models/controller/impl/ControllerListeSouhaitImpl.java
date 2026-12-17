
package net.ent.etnc.smartshop.models.controller.impl;

import lombok.RequiredArgsConstructor;
import net.ent.etnc.smartshop.dtos.ConfigResumeDto;
import net.ent.etnc.smartshop.models.controller.ControllerListeSouhait;
import net.ent.etnc.smartshop.models.services.ServiceListeSouhait;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Implémentation de {@link ControllerListeSouhait}.
 */
@RestController
@RequiredArgsConstructor
public class ControllerListeSouhaitImpl implements ControllerListeSouhait {

    private final ServiceListeSouhait serviceListeSouhait;

    @Override
    public ResponseEntity<List<ConfigResumeDto>> findAll(
        Authentication authentication) {

        return ResponseEntity.ok(
            serviceListeSouhait.findByUtilisateurLogin(authentication.getName())
        );
    }

    @Override
    public ResponseEntity<Void> ajouter(
        Long idConfiguration,
        Authentication authentication) {

        serviceListeSouhait.ajouter(
            authentication.getName(),
            idConfiguration
        );

        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<Void> retirer(
        Long idConfiguration,
        Authentication authentication) {

        serviceListeSouhait.retirer(
            authentication.getName(),
            idConfiguration
        );

        return ResponseEntity.noContent().build();
    }
}
