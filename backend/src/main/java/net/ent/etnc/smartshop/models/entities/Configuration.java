package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.common.AbstractPersistableWithIdSetter;
import net.ent.etnc.smartshop.models.entities.references.UsagePrincipal;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Configuration du catalogue : une tour complète, faite de 8 pièces (carte graphique facultative, RG11).
 * Le prix, le prix remisé, le nombre de ventes et l'état « incomplète » ne sont pas ici : PrixService les calcule.
 */
@Entity
@Table(name = "configuration")
@Check(name = "ck___configuration___frais_montage", constraints = "frais_montage >= 0")
@Check(name = "ck___configuration___note", constraints = "note between 0 and 5")
@Check(name = "ck___configuration___promo_pourcentage", constraints = "promo_pourcentage between 0 and 100")
@Check(name = "ck___configuration___promo", constraints = "(promo_pourcentage is null and promo_debut is null and promo_fin is null)"
        + " or (promo_pourcentage is not null and promo_debut is not null and promo_fin is not null and promo_debut <= promo_fin)")
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false, of = {"nom"})
@ToString(onlyExplicitlyIncluded = true)
public class Configuration extends AbstractPersistableWithIdSetter<Long> {

    /** Nom commercial, ex. Gamer 1440p. */
    @Getter
    @Setter
    @NotBlank(message = "Le nom de la configuration est obligatoire")
    @Size(max = 100, message = "Le nom de la configuration : 100 caractères au plus")
    @Column(name = "nom", nullable = false, length = 100)
    @ToString.Include
    private String nom;

    /** Description affichée sur la fiche, facultative. */
    @Getter
    @Setter
    @Size(max = 2000, message = "La description : 2000 caractères au plus")
    @Column(name = "description", length = 2000)
    private String description;

    /** Usage principal. */
    @Getter
    @Setter
    @NotNull(message = "L'usage principal est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(name = "usage_principal", nullable = false, length = 30)
    private UsagePrincipal usagePrincipal;

    /** Frais de montage en euros, ajoutés au prix des pièces (RG13). */
    @Getter
    @Setter
    @NotNull(message = "Les frais de montage sont obligatoires")
    @PositiveOrZero(message = "Les frais de montage ne peuvent pas être négatifs")
    @Digits(integer = 8, fraction = 2, message = "Les frais de montage ont 2 décimales au plus")
    @Column(name = "frais_montage", nullable = false, precision = 10, scale = 2)
    private BigDecimal fraisMontage;

    /** Adresse de l'image, facultative. */
    @Getter
    @Setter
    @Size(max = 255, message = "L'image : 255 caractères au plus")
    @Column(name = "image")
    private String image;

    /** Note sur 5, avec une décimale (ex. 4.5). Vide si la configuration n'est pas notée. */
    @Getter
    @Setter
    @DecimalMin(value = "0", message = "La note est comprise entre 0 et 5")
    @DecimalMax(value = "5", message = "La note est comprise entre 0 et 5")
    @Digits(integer = 1, fraction = 1, message = "La note a une décimale au plus")
    @Column(name = "note", precision = 2, scale = 1)
    private BigDecimal note;

    /** Remise en pourcentage, vide sans promotion. */
    @Getter
    @Setter
    @Min(value = 0, message = "La promotion est comprise entre 0 et 100 %")
    @Max(value = 100, message = "La promotion est comprise entre 0 et 100 %")
    @Column(name = "promo_pourcentage")
    private Integer promoPourcentage;

    /** Premier jour de la promotion. */
    @Getter
    @Setter
    @Column(name = "promo_debut")
    private LocalDate promoDebut;

    /** Dernier jour de la promotion (compris). */
    @Getter
    @Setter
    @Column(name = "promo_fin")
    private LocalDate promoFin;

    /** Suppression logique (RG10), même choix que pour Piece. */
    @Getter
    @Setter
    @Column(name = "supprime", nullable = false)
    private boolean supprime;

    /** Processeur. */
    @Getter
    @Setter
    @NotNull(message = "Le processeur est obligatoire")
    @ManyToOne
    @JoinColumn(name = "id_processeur", nullable = false,
            foreignKey = @ForeignKey(name = "fk___configuration___processeur"))
    private Processeur processeur;

    /** Carte mère. */
    @Getter
    @Setter
    @NotNull(message = "La carte mère est obligatoire")
    @ManyToOne
    @JoinColumn(name = "id_carte_mere", nullable = false,
            foreignKey = @ForeignKey(name = "fk___configuration___carte_mere"))
    private CarteMere carteMere;

    /** Kit de mémoire. */
    @Getter
    @Setter
    @NotNull(message = "La mémoire est obligatoire")
    @ManyToOne
    @JoinColumn(name = "id_memoire", nullable = false,
            foreignKey = @ForeignKey(name = "fk___configuration___memoire"))
    private Memoire memoire;

    /** Carte graphique, vide si le processeur gère l'affichage (RG11). */
    @Getter
    @Setter
    @ManyToOne
    @JoinColumn(name = "id_carte_graphique",
            foreignKey = @ForeignKey(name = "fk___configuration___carte_graphique"))
    private CarteGraphique carteGraphique;

    /** Alimentation. */
    @Getter
    @Setter
    @NotNull(message = "L'alimentation est obligatoire")
    @ManyToOne
    @JoinColumn(name = "id_alimentation", nullable = false,
            foreignKey = @ForeignKey(name = "fk___configuration___alimentation"))
    private Alimentation alimentation;

    /** Boîtier. */
    @Getter
    @Setter
    @NotNull(message = "Le boîtier est obligatoire")
    @ManyToOne
    @JoinColumn(name = "id_boitier", nullable = false,
            foreignKey = @ForeignKey(name = "fk___configuration___boitier"))
    private Boitier boitier;

    /** Refroidissement. */
    @Getter
    @Setter
    @NotNull(message = "Le refroidissement est obligatoire")
    @ManyToOne
    @JoinColumn(name = "id_refroidissement", nullable = false,
            foreignKey = @ForeignKey(name = "fk___configuration___refroidissement"))
    private Refroidissement refroidissement;

    /** Stockage. */
    @Getter
    @Setter
    @NotNull(message = "Le stockage est obligatoire")
    @ManyToOne
    @JoinColumn(name = "id_stockage", nullable = false,
            foreignKey = @ForeignKey(name = "fk___configuration___stockage"))
    private Stockage stockage;

    /**
     * @return les pièces de la configuration, sans la carte graphique s'il n'y en a pas
     */
    public List<Piece> getPieces() {
        return Stream.of(processeur, carteMere, memoire, carteGraphique, alimentation, boitier, refroidissement, stockage)
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * RG14 : une promotion a ses trois champs, ou aucun, et elle finit après avoir commencé.
     *
     * @return vrai si la promotion est cohérente
     */
    @AssertTrue(message = "La promotion demande un pourcentage, une date de début et une date de fin, avec le début avant la fin")
    public boolean isPromoCoherente() {
        if (promoPourcentage == null && promoDebut == null && promoFin == null) {
            return true;
        }
        return promoPourcentage != null && promoDebut != null && promoFin != null && !promoDebut.isAfter(promoFin);
    }
}
