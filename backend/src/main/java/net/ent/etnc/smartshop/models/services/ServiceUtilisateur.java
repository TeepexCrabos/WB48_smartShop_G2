package net.ent.etnc.smartshop.models.services;

import net.ent.etnc.smartshop.models.entities.Utilisateur;
import net.ent.etnc.smartshop.models.services.commons.Service;

import java.util.Optional;

/**
 * Service des utilisateurs : CRUD commun + recherche par login.
 */
public interface ServiceUtilisateur extends Service<Utilisateur, Long> {

    /**
     * @param login login cherche
     * @return l'utilisateur, ou vide
     */
    Optional<Utilisateur> findByLogin(String login);
}
