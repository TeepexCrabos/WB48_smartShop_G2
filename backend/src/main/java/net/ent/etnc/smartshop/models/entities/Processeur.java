package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Processeur.
 */
@Entity
@Table(name = "processeur")
@DiscriminatorValue("PROCESSEUR")
@Check(name = "ck___processeur___memoire", constraints = "supporte_ddr4 or supporte_ddr5")
@NoArgsConstructor
public class Processeur extends Piece {

    /** Socket, le même que celui de la carte mère (R1). */
    @Getter
    @Setter
    @NotNull(message = "Le socket du processeur est obligatoire")
    @ManyToOne
    @JoinColumn(name = "id_socket", nullable = false, foreignKey = @ForeignKey(name = "fk___processeur___socket"))
    private Socket socket;

    /** Vrai si la DDR4 est supportée (R2). */
    @Getter
    @Setter
    @Column(name = "supporte_ddr4", nullable = false)
    private boolean supporteDdr4;

    /** Vrai si la DDR5 est supportée (R2). */
    @Getter
    @Setter
    @Column(name = "supporte_ddr5", nullable = false)
    private boolean supporteDdr5;

    /** Consommation en watts (R7). */
    @Getter
    @Setter
    @NotNull(message = "Le TDP du processeur est obligatoire")
    @Positive(message = "Le TDP du processeur doit être supérieur à zéro")
    @Column(name = "tdp_w", nullable = false)
    private Integer tdpW;

    /** Vrai si le processeur affiche une image sans carte graphique (R6). */
    @Getter
    @Setter
    @Column(name = "graphique_integre", nullable = false)
    private boolean graphiqueIntegre;

    /** Nombre de cœurs. */
    @Getter
    @Setter
    @NotNull(message = "Le nombre de cœurs est obligatoire")
    @Positive(message = "Le nombre de cœurs doit être supérieur à zéro")
    @Column(name = "nb_coeurs", nullable = false)
    private Integer nbCoeurs;

    /** Fréquence en GHz. */
    @Getter
    @Setter
    @NotNull(message = "La fréquence du processeur est obligatoire")
    @Positive(message = "La fréquence du processeur doit être supérieure à zéro")
    @Column(name = "frequence_ghz", nullable = false, precision = 4, scale = 2)
    private BigDecimal frequenceGhz;

    @Override
    public TypePiece getTypePiece() {
        return TypePiece.PROCESSEUR;
    }

    /**
     * RG9 : DDR4, DDR5 ou les deux, mais pas aucune.
     *
     * @return vrai si au moins un type de mémoire est supporté
     */
    @AssertTrue(message = "Le processeur doit supporter la DDR4, la DDR5 ou les deux")
    public boolean isMemoireSupportee() {
        return supporteDdr4 || supporteDdr5;
    }

    @Override
    public Map<String, String> getCaracteristiques() {
        Map<String, String> c = new LinkedHashMap<>();
        c.put("Socket", socket.getLibelle());
        c.put("Cœurs", String.valueOf(nbCoeurs));
        c.put("Fréquence", frequenceGhz.stripTrailingZeros().toPlainString() + " GHz");
        c.put("Mémoire", supporteDdr4 && supporteDdr5 ? "DDR4 et DDR5" : supporteDdr5 ? "DDR5" : "DDR4");
        c.put("Graphique intégré", graphiqueIntegre ? "Oui" : "Non");
        c.put("TDP", tdpW + " W");
        return c;
    }
}
