package net.ent.etnc.smartshop.dtos.admin;

import lombok.*;
import net.ent.etnc.smartshop.models.entities.references.Role;

/**
 * Utilisateur vu par l'administrateur (GET /api/admin/utilisateurs), jamais avec son mot de passe.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UtilisateurAdminDto {

    private Long id;

    private String nom;

    private String prenom;

    private String email;

    private Role role;

    /** Faux si le compte est désactivé (RG3). */
    private boolean actif;
}
