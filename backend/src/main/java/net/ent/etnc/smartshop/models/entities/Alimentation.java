package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Alimentation.
 */
@Entity
@Table(name = "alimentation")
@DiscriminatorValue("ALIMENTATION")
@NoArgsConstructor
public class Alimentation extends Piece {

    /** Puissance en watts (R7). */
    @Getter
    @Setter
    @NotNull(message = "La puissance est obligatoire")
    @Positive(message = "La puissance doit être supérieure à zéro")
    @Column(name = "puissance_w", nullable = false)
    private Integer puissanceW;

    /** Certification, ex. 80+ Gold. */
    @Getter
    @Setter
    @NotBlank(message = "La certification est obligatoire")
    @Size(max = 50, message = "La certification : 50 caractères au plus")
    @Column(name = "certification", nullable = false, length = 50)
    private String certification;

    @Override
    public TypePiece getTypePiece() {
        return TypePiece.ALIMENTATION;
    }

    @Override
    public Map<String, String> getCaracteristiques() {
        Map<String, String> c = new LinkedHashMap<>();
        c.put("Puissance", puissanceW + " W");
        c.put("Certification", certification);
        return c;
    }
}
