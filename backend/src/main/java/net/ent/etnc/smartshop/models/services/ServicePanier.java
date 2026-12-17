package net.ent.etnc.smartshop.models.services;

import net.ent.etnc.smartshop.dtos.CommandeDto;
import net.ent.etnc.smartshop.dtos.PanierDto;

/**
 * Panier d'un client et validation de sa commande (RG18 à RG22).
 * Le panier est une commande au statut PANIER. Le login vient toujours du jeton, jamais du front.
 */
public interface ServicePanier {

    /**
     * @param login login du client connecté
     * @return son panier, vide s'il n'en a pas encore
     */
    PanierDto lire(String login);

    /**
     * Ajoute une configuration ; sans effet si elle y est déjà (RG19). Crée le panier au premier ajout.
     * Réponse 404 si la configuration n'existe pas, 409 si elle est incomplète (RG16).
     *
     * @param login           login du client connecté
     * @param idConfiguration configuration à ajouter
     * @return le panier à jour
     */
    PanierDto ajouter(String login, Long idConfiguration);

    /**
     * Retire une configuration ; sans effet si elle n'y est pas.
     *
     * @param login           login du client connecté
     * @param idConfiguration configuration à retirer
     * @return le panier à jour
     */
    PanierDto retirer(String login, Long idConfiguration);

    /**
     * Valide le panier : prix figés, statut VALIDEE, configurations retirées de la liste de souhaits.
     * Réponse 409 si le panier est vide ou si une de ses configurations n'est plus disponible (RG21).
     *
     * @param login login du client connecté
     * @return la commande validée
     */
    CommandeDto valider(String login);
}
