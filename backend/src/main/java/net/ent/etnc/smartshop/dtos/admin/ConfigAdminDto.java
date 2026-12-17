package net.ent.etnc.smartshop.dtos.admin;

import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.references.UsagePrincipal;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Configuration vue et saisie par l'administrateur (POST, PUT et GET de /api/admin/configs).
 * Le prix n'est jamais saisi (RG13) : l'administrateur saisit seulement les frais de montage.
 */
// Les champs vides ne sont pas envoyés : réponse plus lisible
@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
@Builder
@NoArgsConstructor
// Constructeur complet privé : il sert seulement au builder. Public, Jackson 3 le prendrait pour lire le JSON
// (au lieu du constructeur vide et des setters) et refuserait les champs absents.
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class ConfigAdminDto {

    /** Identifiant (ignoré en POST ; en PUT, c'est celui de l'URL qui compte). */
    private Long id;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 100, message = "Le nom fait 100 caractères au plus")
    private String nom;

    @Size(max = 2000, message = "La description fait 2000 caractères au plus")
    private String description;

    @NotNull(message = "L'usage principal est obligatoire")
    private UsagePrincipal usagePrincipal;

    /** Chemin de l'image, facultatif. */
    @Size(max = 255, message = "L'image : 255 caractères au plus")
    private String image;

    @NotNull(message = "Les frais de montage sont obligatoires")
    @DecimalMin(value = "0", message = "Les frais de montage ne peuvent pas être négatifs")
    // Mêmes limites que la colonne de l'entité : sinon la base refuserait la valeur avec une erreur 500
    @Digits(integer = 8, fraction = 2, message = "Les frais de montage ont 2 décimales au plus")
    private BigDecimal fraisMontage;

    @DecimalMin(value = "0", message = "La note est comprise entre 0 et 5")
    @DecimalMax(value = "5", message = "La note est comprise entre 0 et 5")
    @Digits(integer = 1, fraction = 1, message = "La note a une décimale au plus (exemple : 4.5)")
    private BigDecimal note;

    /** Promotion : les trois champs sont tous remplis ou tous vides, avec début ≤ fin. */
    @Min(value = 0, message = "La promotion est comprise entre 0 et 100 %")
    @Max(value = 100, message = "La promotion est comprise entre 0 et 100 %")
    private Integer promoPourcentage;
    private LocalDate promoDebut;
    private LocalDate promoFin;

    // ----- Les 8 pièces (RG11) : seule la carte graphique est facultative

    @NotNull(message = "Le processeur est obligatoire")
    private Long idProcesseur;
    @NotNull(message = "La carte mère est obligatoire")
    private Long idCarteMere;
    @NotNull(message = "La mémoire est obligatoire")
    private Long idMemoire;
    /** Facultatif si le processeur a une partie graphique (R6). */
    private Long idCarteGraphique;
    @NotNull(message = "L'alimentation est obligatoire")
    private Long idAlimentation;
    @NotNull(message = "Le boîtier est obligatoire")
    private Long idBoitier;
    @NotNull(message = "Le refroidissement est obligatoire")
    private Long idRefroidissement;
    @NotNull(message = "Le stockage est obligatoire")
    private Long idStockage;

    // ----- Réponse seulement

    /** Prix calculé : somme des pièces + frais de montage (RG13). */
    private BigDecimal prixTotal;

    /** Vrai si une de ses pièces est supprimée (RG16). */
    private boolean incomplete;

    /** Vrai si la configuration est supprimée. */
    private boolean supprime;
}
