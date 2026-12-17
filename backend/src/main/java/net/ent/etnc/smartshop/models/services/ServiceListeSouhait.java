
package net.ent.etnc.smartshop.models.services;

import net.ent.etnc.smartshop.dtos.ConfigResumeDto;
import net.ent.etnc.smartshop.models.entities.Utilisateur;

import java.util.Collection;
import java.util.List;

/**
 * Gestion de la liste de souhaits d'un utilisateur.
 */
public interface ServiceListeSouhait {

    /**
     * Retourne les configurations présentes dans la liste de l'utilisateur.
     *
     * @param login login issu de l'authentification
     * @return miniatures des configurations
     */
    List<ConfigResumeDto> findByUtilisateurLogin(String login);

    /**
     * Ajoute une configuration à la liste de souhaits.
     *
     * @param login login issu de l'authentification
     * @param idConfiguration identifiant de la configuration
     */
    void ajouter(String login, Long idConfiguration);

    /**
     * Retire une configuration de la liste de souhaits.
     *
     * @param login login issu de l'authentification
     * @param idConfiguration identifiant de la configuration
     */
    void retirer(String login, Long idConfiguration);

    /**
     * Retire plusieurs configurations de la liste d'un utilisateur.
     * Cette méthode est destinée notamment à être appelée lors de la validation du panier.
     *
     * @param utilisateur utilisateur concerné
     * @param idsConfigurations identifiants des configurations à retirer
     */
    void retirerConfigurations(Utilisateur utilisateur, Collection<Long> idsConfigurations);
}
