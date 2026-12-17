
package net.ent.etnc.smartshop.dtos;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Historique d'une commande pour le client connecté.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommandeDto {

    private Long id;

    private LocalDate dateValidation;

    private List<Ligne> lignes;

    /** Total réellement payé pour cette commande. */
    private BigDecimal total;

    /**
     * Configuration achetée et prix payé lors de la validation.
     */
    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Ligne {

        private Long idConfiguration;

        private String nomConfiguration;

        private BigDecimal prixUnitairePaye;
    }
}
