package net.ent.etnc.smartshop.dtos;

import net.ent.etnc.smartshop.models.entities.references.Role;
import lombok.*;

/**
 * Reponse de GET /api/auth/me et de POST /api/auth/register.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UtilisateurConnecteDto {

    /** Login : l'e-mail. */
    private String login;

    /** Prénom, affiché dans le menu du site. */
    private String prenom;

    /** Role. */
    private Role role;
}
