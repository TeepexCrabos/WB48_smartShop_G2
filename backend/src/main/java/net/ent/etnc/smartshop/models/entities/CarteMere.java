package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.references.FormatCarteMere;
import net.ent.etnc.smartshop.models.entities.references.TypeMemoire;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Carte mère.
 */
@Entity
@Table(name = "carte_mere")
@DiscriminatorValue("CARTE_MERE")
@NoArgsConstructor
public class CarteMere extends Piece {

    /** Socket (R1). */
    @Getter
    @Setter
    @NotNull(message = "Le socket de la carte mère est obligatoire")
    @ManyToOne
    @JoinColumn(name = "id_socket", nullable = false, foreignKey = @ForeignKey(name = "fk___carte_mere___socket"))
    private Socket socket;

    /** Type de mémoire accepté (R2). */
    @Getter
    @Setter
    @NotNull(message = "Le type de mémoire est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(name = "type_memoire", nullable = false, length = 30)
    private TypeMemoire typeMemoire;

    /** Format (R4). */
    @Getter
    @Setter
    @NotNull(message = "Le format de la carte mère est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false, length = 30)
    private FormatCarteMere format;

    /** Nombre d'emplacements mémoire (R3). */
    @Getter
    @Setter
    @NotNull(message = "Le nombre d'emplacements mémoire est obligatoire")
    @Positive(message = "Le nombre d'emplacements mémoire doit être supérieur à zéro")
    @Column(name = "nb_slots_ram", nullable = false)
    private Integer nbSlotsRam;

    /** Mémoire maximale en Go (R3). */
    @Getter
    @Setter
    @NotNull(message = "La mémoire maximale est obligatoire")
    @Positive(message = "La mémoire maximale doit être supérieure à zéro")
    @Column(name = "ram_max_go", nullable = false)
    private Integer ramMaxGo;

    /** Chipset, ex. B650. */
    @Getter
    @Setter
    @NotBlank(message = "Le chipset est obligatoire")
    @Size(max = 50, message = "Le chipset : 50 caractères au plus")
    @Column(name = "chipset", nullable = false, length = 50)
    private String chipset;

    @Override
    public TypePiece getTypePiece() {
        return TypePiece.CARTE_MERE;
    }

    @Override
    public Map<String, String> getCaracteristiques() {
        Map<String, String> c = new LinkedHashMap<>();
        c.put("Socket", socket.getLibelle());
        c.put("Chipset", chipset);
        c.put("Format", format.getLibelle());
        c.put("Mémoire", typeMemoire.getLibelle() + ", " + ramMaxGo + " Go au maximum");
        c.put("Emplacements mémoire", String.valueOf(nbSlotsRam));
        return c;
    }
}
