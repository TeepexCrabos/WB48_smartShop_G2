package net.ent.etnc.smartshop.models.entities.references;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Usage principal d'une configuration (RG14) : c'est aussi la valeur du filtre usage de la boutique.
 */
@Getter
@RequiredArgsConstructor
public enum UsagePrincipal {
    /** Jeu en 1080p, 1440p ou 4K. */
    JEU("Jeu"),
    /** Jouer et diffuser en même temps. */
    STREAM("Jeu et stream"),
    /** Montage vidéo, rendu 3D. */
    CREATION("Création"),
    /** Travail, études, usage familial. */
    BUREAUTIQUE("Bureautique"),
    /** Petit PC de salon. */
    PETIT_PC("Petit PC"),
    /** Un peu de tout. */
    POLYVALENT("Polyvalent"),
    ;

    /** Libellé affiché au client. */
    private final String libelle;
}
