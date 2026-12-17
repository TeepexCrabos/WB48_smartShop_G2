
package net.ent.etnc.smartshop.models.services;

import net.ent.etnc.smartshop.dtos.CommandeDto;

import java.util.List;

/**
 * Consultation de l'historique des commandes d'un client.
 */
public interface ServiceCommande {

    /**
     * Retourne les commandes validées du client identifié par son login.
     *
     * @param login login issu du JWT
     * @return historique des commandes
     */
    List<CommandeDto> historique(String login);
}
