package net.ent.etnc.smartshop.dtos;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.List;

/**
 * Fiche complète d'une configuration : la miniature, plus le détail.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ConfigDetailDto extends ConfigResumeDto {

    /** Description. */
    private String description;

    /** Frais de montage, déjà compris dans prixTotal. */
    private BigDecimal fraisMontage;

    /** Nombre de ventes (commandes validées). */
    private long nbVentes;

    /** Pièces, toujours dans le même ordre. */
    private List<PieceDto> pieces;
}
