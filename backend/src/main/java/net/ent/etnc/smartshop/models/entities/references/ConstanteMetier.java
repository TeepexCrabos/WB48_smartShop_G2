package net.ent.etnc.smartshop.models.entities.references;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.format.DateTimeFormatter;

/**
 * Constantes du metier : formats, expressions regulieres, bornes.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ConstanteMetier {

    /** Format des dates affichees ou lues (jour/mois/annee). */
    public static final DateTimeFormatter DATE_FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // TODO constantes du sujet, ex. public static final String REGEX_MAC = "^[0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){5}$";
}
