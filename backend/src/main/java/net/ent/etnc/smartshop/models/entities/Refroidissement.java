package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;
import net.ent.etnc.smartshop.models.entities.references.TypeRefroidissement;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Refroidissement du processeur.
 */
@Entity
@Table(name = "refroidissement")
@DiscriminatorValue("REFROIDISSEMENT")
@NoArgsConstructor
public class Refroidissement extends Piece {

    /** Ventirad ou watercooling. */
    @Getter
    @Setter
    @NotNull(message = "Le type de refroidissement est obligatoire")
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private TypeRefroidissement typeRefroidissement;

    /** Hauteur en mm, vide pour un watercooling (R8). */
    @Getter
    @Setter
    @Positive(message = "La hauteur du ventirad doit être supérieure à zéro")
    @Column(name = "hauteur_mm")
    private Integer hauteurMm;

    /** Taille du radiateur en mm, vide pour un ventirad (R8). */
    @Getter
    @Setter
    @Positive(message = "La taille du radiateur doit être supérieure à zéro")
    @Column(name = "taille_radiateur_mm")
    private Integer tailleRadiateurMm;

    /** Sockets compatibles (RG8). EAGER : il y en a peu, et la règle R8 les lit aussi hors transaction. */
    @NotEmpty(message = "Le refroidissement doit être compatible avec au moins un socket")
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "refroidissement_socket",
            joinColumns = @JoinColumn(name = "id_refroidissement"),
            inverseJoinColumns = @JoinColumn(name = "id_socket"),
            foreignKey = @ForeignKey(name = "fk___refroidissement_socket___refroidissement"),
            inverseForeignKey = @ForeignKey(name = "fk___refroidissement_socket___socket"))
    private Set<Socket> sockets = new HashSet<>();

    @Override
    public TypePiece getTypePiece() {
        return TypePiece.REFROIDISSEMENT;
    }

    /**
     * @return sockets compatibles, en lecture seule (modifier avec ajouterSocket)
     */
    public Set<Socket> getSockets() {
        return Collections.unmodifiableSet(sockets);
    }

    /**
     * @param socket socket compatible à ajouter
     */
    public void ajouterSocket(Socket socket) {
        sockets.add(socket);
    }

    /**
     * Retire tous les sockets (modification par l'administrateur : on remet ensuite ceux du formulaire).
     */
    public void viderSockets() {
        sockets.clear();
    }

    @Override
    public Map<String, String> getCaracteristiques() {
        Map<String, String> c = new LinkedHashMap<>();
        c.put("Type", typeRefroidissement.getLibelle());
        if (hauteurMm != null) {
            c.put("Hauteur", hauteurMm + " mm");
        }
        if (tailleRadiateurMm != null) {
            c.put("Radiateur", tailleRadiateurMm + " mm");
        }
        c.put("Sockets", sockets.stream().map(Socket::getLibelle).sorted().collect(Collectors.joining(", ")));
        return c;
    }
}
