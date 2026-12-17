package net.ent.etnc.smartshop.models.entities.references;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Les 8 types de pièces (RG5). Le nom de chaque valeur est celui écrit dans la colonne type_piece.
 */
@Getter
@RequiredArgsConstructor
public enum TypePiece {
    /** Processeur. */
    PROCESSEUR("Processeur"),
    /** Carte mère. */
    CARTE_MERE("Carte mère"),
    /** Kit de mémoire. */
    MEMOIRE("Mémoire"),
    /** Carte graphique. */
    CARTE_GRAPHIQUE("Carte graphique"),
    /** Alimentation. */
    ALIMENTATION("Alimentation"),
    /** Boîtier. */
    BOITIER("Boîtier"),
    /** Refroidissement. */
    REFROIDISSEMENT("Refroidissement"),
    /** Stockage. */
    STOCKAGE("Stockage"),
    ;

    /** Libellé affiché au client. */
    private final String libelle;
}
