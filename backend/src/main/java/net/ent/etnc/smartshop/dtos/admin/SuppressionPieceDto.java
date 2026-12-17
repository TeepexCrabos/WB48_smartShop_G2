package net.ent.etnc.smartshop.dtos.admin;

import lombok.*;

/**
 * Réponse de DELETE /api/admin/pieces/{id} : le front prévient l'administrateur des configurations touchées (RG16).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SuppressionPieceDto {

    /** Pièce supprimée. */
    private Long idPiece;

    /** Nombre de configurations (non supprimées) qui utilisent la pièce et deviennent incomplètes. */
    private long nbConfigurationsIncompletes;
}
