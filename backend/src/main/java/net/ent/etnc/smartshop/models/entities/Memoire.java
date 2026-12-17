package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.references.TypeMemoire;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Kit de mémoire vive : une ou plusieurs barrettes vendues ensemble.
 */
@Entity
@Table(name = "memoire")
@DiscriminatorValue("MEMOIRE")
@NoArgsConstructor
public class Memoire extends Piece {

    /** Type de mémoire (R2). */
    @Getter
    @Setter
    @NotNull(message = "Le type de mémoire est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(name = "type_memoire", nullable = false, length = 30)
    private TypeMemoire typeMemoire;

    /** Nombre de barrettes du kit (R3). */
    @Getter
    @Setter
    @NotNull(message = "Le nombre de barrettes est obligatoire")
    @Positive(message = "Le nombre de barrettes doit être supérieur à zéro")
    @Column(name = "nb_barrettes", nullable = false)
    private Integer nbBarrettes;

    /** Capacité de tout le kit en Go (R3). */
    @Getter
    @Setter
    @NotNull(message = "La capacité totale est obligatoire")
    @Positive(message = "La capacité totale doit être supérieure à zéro")
    @Column(name = "capacite_totale_go", nullable = false)
    private Integer capaciteTotaleGo;

    /** Fréquence en MHz. */
    @Getter
    @Setter
    @NotNull(message = "La fréquence de la mémoire est obligatoire")
    @Positive(message = "La fréquence de la mémoire doit être supérieure à zéro")
    @Column(name = "frequence_mhz", nullable = false)
    private Integer frequenceMhz;

    @Override
    public TypePiece getTypePiece() {
        return TypePiece.MEMOIRE;
    }

    @Override
    public Map<String, String> getCaracteristiques() {
        Map<String, String> c = new LinkedHashMap<>();
        c.put("Capacité", capaciteTotaleGo + " Go");
        c.put("Barrettes", String.valueOf(nbBarrettes));
        c.put("Type", typeMemoire.getLibelle());
        c.put("Fréquence", frequenceMhz + " MHz");
        return c;
    }
}
