package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;
import net.ent.etnc.smartshop.models.entities.references.TypeStockage;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Stockage.
 */
@Entity
@Table(name = "stockage")
@DiscriminatorValue("STOCKAGE")
@NoArgsConstructor
public class Stockage extends Piece {

    /** NVMe, SATA ou disque dur. */
    @Getter
    @Setter
    @NotNull(message = "Le type de stockage est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private TypeStockage typeStockage;

    /** Capacité en Go. */
    @Getter
    @Setter
    @NotNull(message = "La capacité est obligatoire")
    @Positive(message = "La capacité doit être supérieure à zéro")
    @Column(name = "capacite_go", nullable = false)
    private Integer capaciteGo;

    @Override
    public TypePiece getTypePiece() {
        return TypePiece.STOCKAGE;
    }

    @Override
    public Map<String, String> getCaracteristiques() {
        Map<String, String> c = new LinkedHashMap<>();
        c.put("Type", typeStockage.getLibelle());
        c.put("Capacité", capaciteGo + " Go");
        return c;
    }
}
