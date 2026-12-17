package net.ent.etnc.smartshop.models.repository;

import jakarta.persistence.LockModeType;
import net.ent.etnc.smartshop.models.entities.Commande;
import net.ent.etnc.smartshop.models.entities.references.StatutCommande;
import net.ent.etnc.smartshop.models.repository.commons.BaseRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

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

    /**
     * Panier d'un client, pour le lire.
     *
     * @param idUtilisateur id du client connecté
     * @param statut        PANIER : un client en a un au plus (RG18)
     * @return son panier, avec ses lignes, ou vide
     */
    @EntityGraph(attributePaths = {"lignes", "lignes.configuration"})
    Optional<Commande> findByUtilisateur_IdAndStatut(Long idUtilisateur, StatutCommande statut);

    /**
     * Panier d'un client, pour le modifier. Le verrou fait attendre une deuxième demande du même client (double clic,
     * deux onglets) : sans lui, une ligne sans prix pourrait entrer dans une commande en cours de validation.
     *
     * @param idUtilisateur id du client connecté
     * @return son panier, ou vide
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select c from Commande c
            where c.utilisateur.id = :idUtilisateur
              and c.statut = net.ent.etnc.smartshop.models.entities.references.StatutCommande.PANIER
            """)
    Optional<Commande> verrouillerPanier(@Param("idUtilisateur") Long idUtilisateur);

    /**
     * Crée le panier d'un client ; sans effet s'il en a déjà un (RG18).
     * Au tout premier ajout, il n'y a encore rien à verrouiller : deux clics en même temps créeraient chacun un panier.
     * « on conflict do nothing » fait attendre le deuxième, qui retrouve ensuite le panier du premier, sans erreur.
     * Requête SQL (native) : cette écriture de PostgreSQL n'existe pas en JPQL.
     *
     * @param idUtilisateur id du client connecté
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into commande (id_utilisateur, statut, date_create, last_update, version)
            values (:idUtilisateur, 'PANIER', current_date, current_date, 0)
            on conflict (id_utilisateur) where statut = 'PANIER' do nothing
            """)
    void creerPanierSiAbsent(@Param("idUtilisateur") Long idUtilisateur);
}
