package net.ent.etnc.smartshop.models.entities.references;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Statut d'une commande (RG18) : le panier est une commande pas encore validée.
 */
@Getter
@RequiredArgsConstructor
public enum StatutCommande {
    /** Panier en cours. */
    PANIER("Panier"),
    /** Commande validée, prix figés. */
    VALIDEE("Validée"),
    ;

    /** Libellé affiché au client. */
    private final String libelle;
}
