package net.ent.etnc.smartshop.models.repository;

import net.ent.etnc.smartshop.models.entities.Commande;
import net.ent.etnc.smartshop.models.entities.references.StatutCommande;
import net.ent.etnc.smartshop.models.repository.commons.BaseRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Accès aux commandes en base (le panier est une commande au statut PANIER).
 * Les lignes de commande sont enregistrées avec leur commande (cascade sur Commande.lignes).
 */
@Repository
public interface CommandeRepository extends BaseRepository<Commande> {

    /**
     * Commandes d'un statut, les plus récentes d'abord, avec leurs lignes et leur client chargés
     * en une seule requête (EntityGraph : évite une requête par commande).
     *
     * @param statut statut voulu (VALIDEE pour l'administration)
     * @return les commandes trouvées
     */
    @EntityGraph(attributePaths = {"utilisateur", "lignes", "lignes.configuration"})
    List<Commande> findByStatutOrderByDateValidationDescIdDesc(StatutCommande statut);


    /**
     * Commandes validées d'un utilisateur, les plus récentes d'abord.
     *
     * @param idUtilisateur identifiant du client connecté
     * @param statut statut recherché (VALIDEE)
     * @return historique des commandes du client
     */
    @EntityGraph(attributePaths = {"lignes", "lignes.configuration"})
    List<Commande> findByUtilisateur_IdAndStatutOrderByDateValidationDescIdDesc(
        Long idUtilisateur,
        StatutCommande statut
    );

}
