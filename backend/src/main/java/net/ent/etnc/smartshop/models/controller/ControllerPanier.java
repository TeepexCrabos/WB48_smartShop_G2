package net.ent.etnc.smartshop.models.controller;

import net.ent.etnc.smartshop.dtos.CommandeDto;
import net.ent.etnc.smartshop.dtos.PanierDto;
import net.ent.etnc.smartshop.models.entities.references.Role;
import net.ent.etnc.smartshop.security.RoleRequis;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * Panier du client connecté (CLIENT et ADMIN). Le client est toujours lu dans le jeton.
 */
@RequestMapping("/api/panier")
@RoleRequis(Role.CLIENT)
public interface ControllerPanier {

    /**
     * GET /api/panier/
     *
     * @param authentication utilisateur du jeton
     * @return 200 et son panier, vide s'il n'en a pas
     */
    @GetMapping({"", "/"})
    ResponseEntity<PanierDto> lire(Authentication authentication);

    /**
     * POST /api/panier/{idConfiguration}/
     *
     * @param idConfiguration configuration à ajouter
     * @param authentication  utilisateur du jeton
     * @return 200 et le panier à jour, 404 si elle n'existe pas, 409 si elle est incomplète
     */
    @PostMapping({"/{idConfiguration}", "/{idConfiguration}/"})
    ResponseEntity<PanierDto> ajouter(@PathVariable Long idConfiguration, Authentication authentication);

    /**
     * DELETE /api/panier/{idConfiguration}/
     *
     * @param idConfiguration configuration à retirer
     * @param authentication  utilisateur du jeton
     * @return 200 et le panier à jour, même si elle n'y était pas
     */
    @DeleteMapping({"/{idConfiguration}", "/{idConfiguration}/"})
    ResponseEntity<PanierDto> retirer(@PathVariable Long idConfiguration, Authentication authentication);

    /**
     * POST /api/panier/valider/ : achat simulé, sans paiement.
     *
     * @param authentication utilisateur du jeton
     * @return 200 et la commande validée, 409 si le panier est vide ou si une configuration n'est plus disponible
     */
    @PostMapping({"/valider", "/valider/"})
    ResponseEntity<CommandeDto> valider(Authentication authentication);
}
