package net.ent.etnc.smartshop.models.entities.references;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Génération de mémoire vive (RG6, RG9).
 */
@Getter
@RequiredArgsConstructor
public enum TypeMemoire {
    /** DDR4. */
    DDR4("DDR4"),
    /** DDR5. */
    DDR5("DDR5"),
    ;

    /** Libellé affiché au client. */
    private final String libelle;
}
