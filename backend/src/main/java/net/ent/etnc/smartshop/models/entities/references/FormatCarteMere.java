package net.ent.etnc.smartshop.models.entities.references;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Formats de carte mère, du plus petit au plus grand (RG7).
 * L'ordre compte : la règle R4 compare les ordinal(). Ne pas le changer.
 */
@Getter
@RequiredArgsConstructor
public enum FormatCarteMere {
    /** Le plus petit. */
    ITX("ITX"),
    /** Micro-ATX. */
    MATX("mATX"),
    /** Le plus grand. */
    ATX("ATX"),
    ;

    /** Libellé affiché au client. */
    private final String libelle;
}
