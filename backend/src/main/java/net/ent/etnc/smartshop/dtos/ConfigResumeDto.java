package net.ent.etnc.smartshop.dtos;

import lombok.*;
import lombok.experimental.SuperBuilder;
import net.ent.etnc.smartshop.models.entities.references.UsagePrincipal;

import java.math.BigDecimal;

/**
 * Miniature d'une configuration : boutique, accueil, liste de souhaits et panier.
 * SuperBuilder (et non Builder comme dans le kit) : ConfigDetailDto hérite de cette classe.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class ConfigResumeDto {

    /** Id technique. */
    private Long id;

    /** Nom commercial. */
    private String nom;

    /** Adresse de l'image. */
    private String image;

    /** Usage principal. */
    private UsagePrincipal usagePrincipal;

    /** Nom de la carte graphique, ou « Graphique intégré ». */
    private String nomCarteGraphique;

    /** Prix normal : pièces + frais de montage. */
    private BigDecimal prixTotal;

    /** Prix avec la promotion, null sans promotion en cours. */
    private BigDecimal prixRemise;

    /** Pourcentage de la promotion, null sans promotion en cours. */
    private Integer promoPourcentage;

    /** Note sur 5, null si elle n'est pas notée. */
    private BigDecimal note;

    /** Vrai si une pièce n'est plus disponible : le front affiche un badge et désactive ses boutons. */
    private boolean incomplete;
}
