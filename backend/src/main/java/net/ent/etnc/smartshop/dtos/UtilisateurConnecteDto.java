package net.ent.etnc.smartshop.dtos;

import net.ent.etnc.smartshop.models.entities.references.Role;
import lombok.*;

/**
 * Reponse de GET /api/auth/me.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UtilisateurConnecteDto {

    /** Login. */
    private String login;

    /** Role. */
    private Role role;
}
