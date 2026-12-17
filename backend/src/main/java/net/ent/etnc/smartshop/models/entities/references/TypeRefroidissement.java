package net.ent.etnc.smartshop.models.entities.references;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Type de refroidissement du processeur (R8).
 */
@Getter
@RequiredArgsConstructor
public enum TypeRefroidissement {
    /** Ventirad : sa hauteur doit tenir dans le boîtier. */
    AIR("Ventirad"),
    /** Watercooling : son radiateur doit tenir dans le boîtier. */
    WATERCOOLING("Watercooling"),
    ;

    /** Libellé affiché au client. */
    private final String libelle;
}
