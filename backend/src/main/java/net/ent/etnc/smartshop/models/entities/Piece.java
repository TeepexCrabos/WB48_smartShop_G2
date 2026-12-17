package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.common.AbstractPersistableWithIdSetter;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Pièce d'un PC : la partie commune aux 8 types (RG5).
 * Héritage JOINED : une table piece, plus une table par type, liées par le même id.
 * La colonne type_piece est remplie par Hibernate avec le @DiscriminatorValue de chaque classe fille.
 */
@Entity
@Table(name = "piece")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "type_piece", length = 30)
@Check(name = "ck___piece___prix", constraints = "prix >= 0")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EqualsAndHashCode(callSuper = false, of = {"nom"})
@ToString(onlyExplicitlyIncluded = true)
public abstract class Piece extends AbstractPersistableWithIdSetter<Long> {

    /** Nom commercial, ex. Ryzen 7 7700. */
    @Getter
    @Setter
    @NotBlank(message = "Le nom de la pièce est obligatoire")
    @Size(max = 100, message = "Le nom de la pièce : 100 caractères au plus")
    @Column(name = "nom", nullable = false, length = 100)
    @ToString.Include
    private String nom;

    /** Prix en euros. */
    @Getter
    @Setter
    @NotNull(message = "Le prix est obligatoire")
    @PositiveOrZero(message = "Le prix ne peut pas être négatif")
    @Digits(integer = 8, fraction = 2, message = "Le prix a 2 décimales au plus")
    @Column(name = "prix", nullable = false, precision = 10, scale = 2)
    private BigDecimal prix;

    /** Adresse de l'image, facultative. */
    @Getter
    @Setter
    @Size(max = 255, message = "L'image : 255 caractères au plus")
    @Column(name = "image")
    private String image;

    /**
     * Suppression logique (RG10). On n'utilise pas date_archive, la suppression du socle : Hibernate cacherait
     * la pièce, et sa configuration ne pourrait plus être affichée « incomplète » (voir CHOIX.md).
     */
    @Getter
    @Setter
    @Column(name = "supprime", nullable = false)
    private boolean supprime;

    /** Marque. */
    @Getter
    @Setter
    @NotNull(message = "La marque est obligatoire")
    @ManyToOne
    @JoinColumn(name = "id_marque", nullable = false, foreignKey = @ForeignKey(name = "fk___piece___marque"))
    private Marque marque;

    /**
     * @return type de la pièce
     */
    public abstract TypePiece getTypePiece();

    /**
     * Caractéristiques à afficher sur la fiche, dans l'ordre : libellé -> valeur avec son unité.
     *
     * @return ex. {Socket=AM5, Cœurs=8}
     */
    public abstract Map<String, String> getCaracteristiques();
}
