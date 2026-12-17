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
     * @param email e-mail cherché, en minuscules
     * @return l'utilisateur (non supprime), ou vide
     */
    Optional<Utilisateur> findByEmail(String email);
}
