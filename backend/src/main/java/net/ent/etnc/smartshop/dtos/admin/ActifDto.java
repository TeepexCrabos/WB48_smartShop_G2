package net.ent.etnc.smartshop.dtos.admin;

import jakarta.validation.constraints.NotNull;
import lombok.*;

/**
 * Corps de PATCH /api/admin/utilisateurs/{id}/actif.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActifDto {

    /** Vrai pour réactiver le compte, faux pour le désactiver. Boolean et non boolean : un oubli donne 400, pas « faux ». */
    @NotNull(message = "Le champ actif est obligatoire (true ou false)")
    private Boolean actif;
}
