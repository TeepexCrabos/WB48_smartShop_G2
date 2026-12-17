package net.ent.etnc.smartshop.models.repository;

import net.ent.etnc.smartshop.models.entities.ListeSouhait;
import net.ent.etnc.smartshop.models.entities.ListeSouhaitId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * Accès aux listes de souhaits en base.
 * JpaRepository, et non le BaseRepository du kit : la clé est un couple d'ids, et un souhait retiré est vraiment effacé.
 */
@Repository
public interface ListeSouhaitRepository extends JpaRepository<ListeSouhait, ListeSouhaitId> {

    /**
     * Récupère les souhaits d'un utilisateur avec les pièces des configurations, par ordre de nom :
     * sans tri, PostgreSQL peut changer l'ordre d'un appel à l'autre. Les configurations supprimées sont écartées.
     * Cela permet de construire les ConfigResumeDto sans multiplier les requêtes.
     */
    @EntityGraph(attributePaths = {
        "configuration.processeur",
        "configuration.carteMere",
        "configuration.memoire",
        "configuration.carteGraphique",
        "configuration.alimentation",
        "configuration.boitier",
        "configuration.refroidissement",
        "configuration.stockage"
    })
    List<ListeSouhait> findByUtilisateur_IdAndConfiguration_SupprimeFalseOrderByConfiguration_NomAsc(
        Long idUtilisateur);

    /**
     * Vérifie si une configuration est déjà dans la liste d'un utilisateur.
     */
    boolean existsByUtilisateur_IdAndConfiguration_Id(
        Long idUtilisateur,
        Long idConfiguration
    );

    /**
     * Retire une configuration précise de la liste d'un utilisateur.
     */
    void deleteByUtilisateur_IdAndConfiguration_Id(
        Long idUtilisateur,
        Long idConfiguration
    );

    /**
     * Retire plusieurs configurations de la liste d'un utilisateur.
     * Utilisé notamment lors de la validation du panier.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from ListeSouhait ls
            where ls.utilisateur.id = :idUtilisateur
              and ls.configuration.id in :idsConfigurations
            """)
    int supprimerConfigurations(
        @Param("idUtilisateur") Long idUtilisateur,
        @Param("idsConfigurations") Collection<Long> idsConfigurations
    );
}
