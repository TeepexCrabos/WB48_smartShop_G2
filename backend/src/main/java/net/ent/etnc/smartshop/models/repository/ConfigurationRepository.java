package net.ent.etnc.smartshop.models.repository;

import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.repository.commons.BaseRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Accès aux configurations en base.
 * EntityGraph : charge les 8 pièces dans la même requête, au lieu d'une requête par pièce.
 */
@Repository
public interface ConfigurationRepository extends BaseRepository<Configuration> {

    /**
     * @return les configurations non supprimées, toujours dans le même ordre (nécessaire pour paginer)
     */
    @EntityGraph(attributePaths = {"processeur", "carteMere", "memoire", "carteGraphique", "alimentation", "boitier",
            "refroidissement", "stockage"}, type = EntityGraph.EntityGraphType.LOAD)
    List<Configuration> findBySupprimeFalseOrderById();

    /**
     * @param id id cherché
     * @return la configuration, ou vide si elle n'existe pas ou si elle est supprimée
     */
    @EntityGraph(attributePaths = {"processeur", "carteMere", "memoire", "carteGraphique", "alimentation", "boitier",
            "refroidissement", "stockage"}, type = EntityGraph.EntityGraphType.LOAD)
    Optional<Configuration> findByIdAndSupprimeFalse(Long id);

    /**
     * RG15 : ventes d'une configuration.
     *
     * @param id id de la configuration
     * @return nombre de lignes de commande validées
     */
    @Query("""
            select count(l) from LigneCommande l
            where l.configuration.id = :id
              and l.commande.statut = net.ent.etnc.smartshop.models.entities.references.StatutCommande.VALIDEE
            """)
    long compterVentes(@Param("id") Long id);

    /**
     * RG15 : ventes de toutes les configurations, en une seule requête.
     *
     * @return une ligne par configuration déjà vendue ; celles jamais vendues sont absentes
     */
    @Query("""
            select l.configuration.id as idConfiguration, count(l) as nbVentes from LigneCommande l
            where l.commande.statut = net.ent.etnc.smartshop.models.entities.references.StatutCommande.VALIDEE
            group by l.configuration.id
            """)
    List<Ventes> compterVentesParConfiguration();

    /** Résultat de compterVentesParConfiguration. */
    interface Ventes {

        /**
         * @return id de la configuration
         */
        Long getIdConfiguration();

        /**
         * @return nombre de ventes
         */
        long getNbVentes();
    }
}
