package net.ent.etnc.smartshop.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * Corps de POST /api/auth/login.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginDto {

    /** Login : l'e-mail du compte. */
    @NotBlank(message = "Le login est obligatoire")
    private String login;

    /** Mot de passe en clair (HTTPS en production). */
    @NotBlank(message = "Le mot de passe est obligatoire")
    private String motDePasse;
}
