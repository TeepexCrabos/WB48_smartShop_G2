package net.ent.etnc.smartshop.dtos.admin;

import jakarta.validation.constraints.*;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.references.*;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Pièce vue et saisie par l'administrateur (POST, PUT et GET de /api/admin/pieces).
 * <p>
 * Un seul DTO pour les 8 types : le formulaire du front affiche seulement les champs du type choisi.
 * Les champs des autres types restent vides (null) ; le back vérifie que ceux du type sont remplis.
 */
// Les champs vides (ceux des autres types de pièce) ne sont pas envoyés : réponse plus lisible
@JsonInclude(JsonInclude.Include.NON_NULL)
@Getter
@Setter
@Builder
@NoArgsConstructor
// Constructeur complet privé : il sert seulement au builder. Public, Jackson 3 le prendrait pour lire le JSON
// (au lieu du constructeur vide et des setters) et refuserait les champs absents.
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PieceAdminDto {

    // ----- Partie commune à toutes les pièces

    /** Identifiant (ignoré en POST ; en PUT, c'est celui de l'URL qui compte). */
    private Long id;

    /** Type de pièce : impossible à changer après la création. */
    @NotNull(message = "Le type de pièce est obligatoire")
    private TypePiece type;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 100, message = "Le nom fait 100 caractères au plus")
    private String nom;

    @NotNull(message = "Le prix est obligatoire")
    @DecimalMin(value = "0", message = "Le prix ne peut pas être négatif")
    // Mêmes limites que la colonne de l'entité : sinon la base refuserait la valeur avec une erreur 500
    @Digits(integer = 8, fraction = 2, message = "Le prix a 2 décimales au plus (et 8 chiffres avant la virgule)")
    private BigDecimal prix;

    /** Chemin de l'image, facultatif. */
    @Size(max = 255, message = "L'image : 255 caractères au plus")
    private String image;

    @NotNull(message = "La marque est obligatoire")
    private Long idMarque;

    /** Nom de la marque (réponse seulement). */
    private String marque;

    /** Vrai si la pièce est supprimée (réponse seulement). */
    private boolean supprime;

    // ----- Processeur et carte mère

    /** Socket (processeur et carte mère). */
    private Long idSocket;

    /** Libellé du socket (réponse seulement). */
    private String socket;

    // ----- Processeur

    private Boolean supporteDdr4;
    private Boolean supporteDdr5;
    /** TDP en watts (processeur et carte graphique). */
    @Positive(message = "Le TDP doit être positif")
    private Integer tdpW;
    private Boolean graphiqueIntegre;
    @Positive(message = "Le nombre de cœurs doit être positif")
    private Integer nbCoeurs;
    @Positive(message = "La fréquence doit être positive")
    @Digits(integer = 2, fraction = 2, message = "La fréquence a 2 décimales au plus (exemple : 4.70)")
    private BigDecimal frequenceGhz;

    // ----- Carte mère et mémoire

    /** DDR4 ou DDR5 (carte mère et mémoire). */
    private TypeMemoire typeMemoire;

    // ----- Carte mère

    private FormatCarteMere format;
    @Positive(message = "Le nombre d'emplacements mémoire doit être positif")
    private Integer nbSlotsRam;
    @Positive(message = "La mémoire maximale doit être positive")
    private Integer ramMaxGo;
    @Size(max = 50, message = "Le chipset : 50 caractères au plus")
    private String chipset;

    // ----- Mémoire

    @Positive(message = "Le nombre de barrettes doit être positif")
    private Integer nbBarrettes;
    @Positive(message = "La capacité doit être positive")
    private Integer capaciteTotaleGo;
    @Positive(message = "La fréquence doit être positive")
    private Integer frequenceMhz;

    // ----- Carte graphique

    @Positive(message = "La longueur doit être positive")
    private Integer longueurMm;
    @Positive(message = "L'alimentation recommandée doit être positive")
    private Integer alimRecommandeeW;
    @Positive(message = "La mémoire vidéo doit être positive")
    private Integer vramGo;

    // ----- Alimentation

    @Positive(message = "La puissance doit être positive")
    private Integer puissanceW;
    @Size(max = 50, message = "La certification : 50 caractères au plus")
    private String certification;

    // ----- Boîtier

    private FormatCarteMere formatMax;
    @Positive(message = "La longueur maximale de carte graphique doit être positive")
    private Integer longueurGpuMaxMm;
    @Positive(message = "La hauteur maximale de ventirad doit être positive")
    private Integer hauteurVentiradMaxMm;
    @Positive(message = "La taille maximale de radiateur doit être positive")
    private Integer radiateurMaxMm;

    // ----- Refroidissement

    private TypeRefroidissement typeRefroidissement;
    /** Hauteur du ventirad (AIR). */
    @Positive(message = "La hauteur doit être positive")
    private Integer hauteurMm;
    /** Taille du radiateur (WATERCOOLING). */
    @Positive(message = "La taille du radiateur doit être positive")
    private Integer tailleRadiateurMm;
    /** Sockets compatibles (RG8). */
    private Set<Long> idsSockets;

    // ----- Stockage

    private TypeStockage typeStockage;
    @Positive(message = "La capacité doit être positive")
    private Integer capaciteGo;
}
