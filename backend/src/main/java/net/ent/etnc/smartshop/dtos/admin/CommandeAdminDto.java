package net.ent.etnc.smartshop.dtos.admin;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Commande validée, vue par l'administrateur (GET /api/admin/commandes).
 */
// Les champs vides (ceux des autres types de pièce) ne sont pas envoyés : réponse plus lisible
@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommandeAdminDto {

    private Long id;

    /** Login du client (son e-mail une fois l'inscription en place). */
    private String client;

    private LocalDate dateValidation;

    private List<Ligne> lignes;

    /** Total payé : somme des prix figés des lignes (calculé, jamais stocké). */
    private BigDecimal total;

    /**
     * Une configuration achetée et son prix figé à la validation (RG22).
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
