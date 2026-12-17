package net.ent.etnc.smartshop.dtos;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.nio.charset.StandardCharsets;

/**
 * Corps de POST /api/auth/register. Pas de rôle ici : un visiteur ne doit pas pouvoir se créer un compte ADMIN.
 * Pas de @AllArgsConstructor ni de @Builder : Jackson utiliserait ce constructeur et non les setters (voir setEmail).
 */
@Getter
@Setter
@NoArgsConstructor
public class InscriptionDto {

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 50, message = "Le nom fait 50 caractères au plus")
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire")
    @Size(max = 50, message = "Le prénom fait 50 caractères au plus")
    private String prenom;

    @NotBlank(message = "L'e-mail est obligatoire")
    @Email(message = "L'e-mail n'est pas valide")
    @Size(max = 100, message = "L'e-mail fait 100 caractères au plus")
    private String email;

    /** Mot de passe en clair (HTTPS en production), haché par le service. */
    @NotBlank(message = "Le mot de passe est obligatoire")
    @Size(min = 8, message = "Le mot de passe fait 8 caractères au moins")
    private String motDePasse;

    /**
     * Appelé par Jackson à la lecture du JSON : sans ce nettoyage, @Email refuserait un espace tapé par erreur.
     *
     * @param email e-mail saisi
     */
    public void setEmail(String email) {
        this.email = email == null ? null : email.trim();
    }

    /**
     * BCrypt refuse plus de 72 octets (un caractère accentué en prend 2) : sans ce contrôle, l'API répondrait 500.
     *
     * @return vrai si le mot de passe peut être haché
     */
    @AssertTrue(message = "Le mot de passe est trop long (72 caractères au plus, moins avec des accents)")
    public boolean isMotDePasseHachable() {
        return motDePasse == null || motDePasse.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
