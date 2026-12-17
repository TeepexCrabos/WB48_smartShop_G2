package net.ent.etnc.smartshop.dtos;

import lombok.*;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Pièce affichée dans la fiche d'une configuration.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PieceDto {

    /** Id technique. */
    private Long id;

    /** Type de pièce. */
    private TypePiece type;

    /** Nom commercial. */
    private String nom;

    /** Nom de la marque. */
    private String marque;

    /** Prix en euros. */
    private BigDecimal prix;

    /** Caractéristiques prêtes à afficher : libellé -> valeur, ex. "Socket": "AM5". */
    private Map<String, String> caracteristiques;
}
