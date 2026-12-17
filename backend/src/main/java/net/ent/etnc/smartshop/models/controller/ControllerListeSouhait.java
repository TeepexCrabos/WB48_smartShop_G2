
package net.ent.etnc.smartshop.models.controller;

import net.ent.etnc.smartshop.dtos.ConfigResumeDto;
import net.ent.etnc.smartshop.models.entities.references.Role;
import net.ent.etnc.smartshop.security.RoleRequis;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API de gestion de la liste de souhaits : /api/liste-souhaits.
 */
@RequestMapping("/api/liste-souhaits")
@RoleRequis(Role.CLIENT)
public interface ControllerListeSouhait {

    /**
     * GET /api/liste-souhaits
     *
     * @param authentication utilisateur authentifié par le JWT
     * @return liste des configurations souhaitées
     */
    @GetMapping({"", "/"})
    ResponseEntity<List<ConfigResumeDto>> findAll(Authentication authentication);

    /**
     * POST /api/liste-souhaits/{idConfiguration}
     *
     * @param idConfiguration configuration à ajouter
     * @param authentication utilisateur authentifié par le JWT
     * @return 200 si l'ajout est effectué ou si le souhait existe déjà
     */
    @PostMapping({"/{idConfiguration}", "/{idConfiguration}/"})
    ResponseEntity<Void> ajouter(
        @PathVariable Long idConfiguration,
        Authentication authentication);

    /**
     * DELETE /api/liste-souhaits/{idConfiguration}
     *
     * @param idConfiguration configuration à retirer
     * @param authentication utilisateur authentifié par le JWT
     * @return 204 si la suppression est effectuée
     */
    @DeleteMapping({"/{idConfiguration}", "/{idConfiguration}/"})
    ResponseEntity<Void> retirer(
        @PathVariable Long idConfiguration,
        Authentication authentication);
}
