package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.references.FormatCarteMere;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Boîtier.
 */
@Entity
@Table(name = "boitier")
@DiscriminatorValue("BOITIER")
@NoArgsConstructor
public class Boitier extends Piece {

    /** Plus grand format de carte mère accepté : les plus petits le sont aussi (RG7, R4). */
    @Getter
    @Setter
    @NotNull(message = "Le format maximal est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(name = "format_max", nullable = false, length = 30)
    private FormatCarteMere formatMax;

    /** Longueur maximale de carte graphique en mm (R5). */
    @Getter
    @Setter
    @NotNull(message = "La longueur maximale de carte graphique est obligatoire")
    @Positive(message = "La longueur maximale de carte graphique doit être supérieure à zéro")
    @Column(name = "longueur_gpu_max_mm", nullable = false)
    private Integer longueurGpuMaxMm;

    /** Hauteur maximale de ventirad en mm (R8). */
    @Getter
    @Setter
    @NotNull(message = "La hauteur maximale de ventirad est obligatoire")
    @Positive(message = "La hauteur maximale de ventirad doit être supérieure à zéro")
    @Column(name = "hauteur_ventirad_max_mm", nullable = false)
    private Integer hauteurVentiradMaxMm;

    /** Taille maximale de radiateur en mm, 0 si le boîtier n'en accepte pas (R8). */
    @Getter
    @Setter
    @NotNull(message = "La taille maximale de radiateur est obligatoire")
    @PositiveOrZero(message = "La taille maximale de radiateur ne peut pas être négatif")
    @Column(name = "radiateur_max_mm", nullable = false)
    private Integer radiateurMaxMm;

    @Override
    public TypePiece getTypePiece() {
        return TypePiece.BOITIER;
    }

    @Override
    public Map<String, String> getCaracteristiques() {
        Map<String, String> c = new LinkedHashMap<>();
        c.put("Format maximal", formatMax.getLibelle());
        c.put("Carte graphique", longueurGpuMaxMm + " mm au maximum");
        c.put("Ventirad", hauteurVentiradMaxMm + " mm au maximum");
        c.put("Radiateur", radiateurMaxMm == 0 ? "Non" : radiateurMaxMm + " mm au maximum");
        return c;
    }
}
