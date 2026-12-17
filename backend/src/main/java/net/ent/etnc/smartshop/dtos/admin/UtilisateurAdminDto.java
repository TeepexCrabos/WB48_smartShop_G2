package net.ent.etnc.smartshop.dtos.admin;

import lombok.*;
import net.ent.etnc.smartshop.models.entities.references.Role;

/**
 * Utilisateur vu par l'administrateur (GET /api/admin/utilisateurs), jamais avec son mot de passe.
 * À compléter avec nom, prénom, e-mail et actif quand l'inscription sera en place.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UtilisateurAdminDto {

    private Long id;

    private String login;

    private Role role;
}
