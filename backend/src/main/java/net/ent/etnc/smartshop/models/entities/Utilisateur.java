package net.ent.etnc.smartshop.models.entities;

import net.ent.etnc.smartshop.models.entities.common.AbstractPersistableWithIdSetter;
import net.ent.etnc.smartshop.models.entities.references.Role;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.Locale;

/**
 * Utilisateur du site, client ou administrateur : nom, prénom, e-mail, mot de passe (stocké haché) et rôle.
 * On se connecte avec son e-mail : getLogin() renvoie l'e-mail, pour les classes de sécurité du kit.
 * La date de création du MLD est dateCreate, remplie par le socle.
 * Un utilisateur supprime (soft delete) ne peut plus se connecter.
 */
@Entity
@Table(name = "utilisateur", uniqueConstraints = @UniqueConstraint(name = "uk___utilisateur___email", columnNames = {"email"}))
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false, onlyExplicitlyIncluded = true)
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
public class Utilisateur extends AbstractPersistableWithIdSetter<Long> {

    /** Nom de famille. */
    @Getter
    @Setter
    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 50, message = "Le nom fait 50 caractères au plus")
    @Column(name = "nom", nullable = false, length = 50)
    private String nom;

    /** Prénom, affiché dans le menu du site. */
    @Getter
    @Setter
    @NotBlank(message = "Le prénom est obligatoire")
    @Size(max = 50, message = "Le prénom fait 50 caractères au plus")
    @Column(name = "prenom", nullable = false, length = 50)
    private String prenom;

    /** E-mail, unique (RG1), toujours en minuscules : il sert de login. */
    @Getter
    @NotBlank(message = "L'e-mail est obligatoire")
    @Email(message = "L'e-mail n'est pas valide")
    @Size(max = 100, message = "L'e-mail fait 100 caractères au plus")
    @Column(name = "email", nullable = false, length = 100)
    @EqualsAndHashCode.Include
    @ToString.Include
    private String email;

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

    /** Faux si un administrateur a désactivé le compte : il ne peut plus se connecter (RG3). */
    @Getter
    @Setter
    @Column(name = "actif", nullable = false)
    private boolean actif = true;

    /**
     * Crée un compte actif.
     *
     * @param nom        nom de famille
     * @param prenom     prénom
     * @param email      e-mail, qui sert de login
     * @param motDePasse mot de passe en clair (le service le hache)
     * @param role       role
     */
    public Utilisateur(String nom, String prenom, String email, String motDePasse, Role role) {
        this.nom = nom;
        this.prenom = prenom;
        setEmail(email);
        this.motDePasse = motDePasse;
        this.role = role;
    }

    /**
     * @param email e-mail, enregistré en minuscules : Lea@mail.fr et lea@mail.fr sont le même compte
     */
    public void setEmail(String email) {
        this.email = normaliserEmail(email);
    }

    /**
     * @return login de connexion : l'e-mail
     */
    public String getLogin() {
        return email;
    }

    /**
     * @param email e-mail saisi
     * @return e-mail sans espace autour et en minuscules, ou null
     */
    public static String normaliserEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
