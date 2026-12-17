
package net.ent.etnc.smartshop.models.controller;

import net.ent.etnc.smartshop.dtos.CommandeDto;
import net.ent.etnc.smartshop.models.entities.references.Role;
import net.ent.etnc.smartshop.security.RoleRequis;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * Historique des commandes du client connecté.
 */
@RequestMapping("/api/commandes")
@RoleRequis(Role.CLIENT)
public interface ControllerCommande {

    /**
     * GET /api/commandes
     *
     * @param authentication utilisateur authentifié par JWT
     * @return historique personnel des commandes validées
     */
    @GetMapping({"", "/"})
    ResponseEntity<List<CommandeDto>> historique(
        Authentication authentication
    );
}
