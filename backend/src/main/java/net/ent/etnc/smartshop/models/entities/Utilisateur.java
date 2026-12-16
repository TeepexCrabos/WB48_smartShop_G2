package net.ent.etnc.smartshop.models.entities;

import net.ent.etnc.smartshop.models.entities.common.AbstractPersistableWithIdSetter;
import net.ent.etnc.smartshop.models.entities.references.Role;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * Utilisateur de l'API : un login, un mot de passe (stocke hache) et un role.
 * Un utilisateur supprime (soft delete) ne peut plus se connecter.
 */
@Entity
@Table(name = "utilisateur", uniqueConstraints = @UniqueConstraint(name = "uk___utilisateur___login", columnNames = {"login"}))
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false, onlyExplicitlyIncluded = true)
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class Utilisateur extends AbstractPersistableWithIdSetter<Long> {

    /** Login, unique. */
    @Getter
    @Setter
    @NotBlank(message = "Le login est obligatoire")
    @Size(max = 50, message = "Le login fait 50 caracteres au plus")
    @Column(name = "login", nullable = false, length = 50)
    @EqualsAndHashCode.Include
    @ToString.Include
    private String login;

    /** Mot de passe hache (ex. {bcrypt}$2a$10$...), jamais en clair, jamais dans toString. */
    @Getter
    @Setter
    @NotBlank(message = "Le mot de passe est obligatoire")
    @Size(max = 100, message = "Le mot de passe fait 100 caracteres au plus")
    @Column(name = "mot_de_passe", nullable = false, length = 100)
    private String motDePasse;

    /** Role, qui donne les droits. */
    @Getter
    @Setter
    @NotNull(message = "Le role est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    @ToString.Include
    private Role role;

    /**
     * @param login      login
     * @param motDePasse mot de passe en clair (le service le hache)
     * @param role       role
     */
    public Utilisateur(String login, String motDePasse, Role role) {
        this.login = login;
        this.motDePasse = motDePasse;
        this.role = role;
    }
}
