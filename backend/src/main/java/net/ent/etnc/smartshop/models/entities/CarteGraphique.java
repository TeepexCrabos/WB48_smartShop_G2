package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Carte graphique : la seule pièce facultative d'une configuration (RG11).
 */
@Entity
@Table(name = "carte_graphique")
@DiscriminatorValue("CARTE_GRAPHIQUE")
@NoArgsConstructor
public class CarteGraphique extends Piece {

    /** Longueur en mm (R5). */
    @Getter
    @Setter
    @NotNull(message = "La longueur de la carte graphique est obligatoire")
    @Positive(message = "La longueur de la carte graphique doit être supérieure à zéro")
    @Column(name = "longueur_mm", nullable = false)
    private Integer longueurMm;

    /** Consommation en watts (R7). */
    @Getter
    @Setter
    @NotNull(message = "Le TDP de la carte graphique est obligatoire")
    @Positive(message = "Le TDP de la carte graphique doit être supérieur à zéro")
    @Column(name = "tdp_w", nullable = false)
    private Integer tdpW;

    /** Puissance d'alimentation conseillée par le fabricant, en watts (R7). */
    @Getter
    @Setter
    @NotNull(message = "L'alimentation recommandée est obligatoire")
    @Positive(message = "L'alimentation recommandée doit être supérieure à zéro")
    @Column(name = "alim_recommandee_w", nullable = false)
    private Integer alimRecommandeeW;

    /** Mémoire vidéo en Go. */
    @Getter
    @Setter
    @NotNull(message = "La mémoire vidéo est obligatoire")
    @Positive(message = "La mémoire vidéo doit être supérieure à zéro")
    @Column(name = "vram_go", nullable = false)
    private Integer vramGo;

    @Override
    public TypePiece getTypePiece() {
        return TypePiece.CARTE_GRAPHIQUE;
    }

    @Override
    public Map<String, String> getCaracteristiques() {
        Map<String, String> c = new LinkedHashMap<>();
        c.put("Mémoire vidéo", vramGo + " Go");
        c.put("Longueur", longueurMm + " mm");
        c.put("TDP", tdpW + " W");
        c.put("Alimentation recommandée", alimRecommandeeW + " W");
        return c;
    }
}
