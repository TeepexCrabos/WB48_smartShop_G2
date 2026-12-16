package net.ent.etnc.smartshop.models.repository;

import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.repository.commons.BaseRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Acces aux Utilisateur en base.
 */
@Repository
public interface UtilisateurRepository extends BaseRepository<Utilisateur> {

    /**
     * @param login login cherche
     * @return l'utilisateur (non supprime), ou vide
     */
    Optional<Utilisateur> findByLogin(String login);
}
