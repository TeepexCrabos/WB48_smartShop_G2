package net.ent.etnc.smartshop.dtos;

import net.ent.etnc.smartshop.models.entities.references.Role;
import lombok.*;

/**
 * Reponse de POST /api/auth/login : le jeton a renvoyer dans "Authorization: Bearer <token>".
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TokenDto {

    /** Jeton JWT. */
    private String token;

    /** Type du jeton. */
    @Builder.Default
    private String type = "Bearer";

    /** Duree de validite du jeton, en secondes. */
    private long expireDans;

    /** Login de l'utilisateur connecte. */
    private String login;

    /** Role de l'utilisateur connecte. */
    private Role role;
}
