package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.*;

import java.math.BigDecimal;

/**
 * Une configuration dans une commande, sans quantité (RG19).
 */
@Entity
@Table(name = "ligne_commande")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LigneCommande {

    /** Clé composée, remplie par Hibernate à partir de commande et configuration (@MapsId). */
    @Getter
    @EmbeddedId
    private LigneCommandeId id = new LigneCommandeId();

    /** Commande. */
    @Getter
    @MapsId("idCommande")
    @ManyToOne
    @JoinColumn(name = "id_commande", foreignKey = @ForeignKey(name = "fk___ligne_commande___commande"))
    private Commande commande;

    /** Configuration commandée. */
    @Getter
    @MapsId("idConfiguration")
    @ManyToOne
    @JoinColumn(name = "id_configuration", foreignKey = @ForeignKey(name = "fk___ligne_commande___configuration"))
    private Configuration configuration;

    /** Prix payé, figé à la validation ; vide tant que c'est un panier (RG20, RG22). */
    @Getter
    @Setter
    @PositiveOrZero(message = "Le prix payé ne peut pas être négatif")
    @Column(name = "prix_unitaire_paye", precision = 10, scale = 2)
    private BigDecimal prixUnitairePaye;

    /**
     * Créée par Commande.ajouterConfiguration seulement.
     *
     * @param commande      commande
     * @param configuration configuration
     */
    LigneCommande(Commande commande, Configuration configuration) {
        this.commande = commande;
        this.configuration = configuration;
    }
}
