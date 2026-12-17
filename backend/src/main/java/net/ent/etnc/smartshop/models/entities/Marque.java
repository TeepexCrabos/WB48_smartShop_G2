package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.common.AbstractPersistableWithIdSetter;

/**
 * Marque d'une pièce (AMD, Intel, Corsair...) : liste fermée, remplie par les données de test.
 */
@Entity
@Table(name = "marque", uniqueConstraints = @UniqueConstraint(name = "uk___marque___nom", columnNames = {"nom"}))
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false, of = {"nom"})
@ToString(onlyExplicitlyIncluded = true)
public class Marque extends AbstractPersistableWithIdSetter<Long> {

    /** Le nom de la marque, unique. */
    @Getter
    @Setter
    @NotBlank(message = "Le nom de la marque est obligatoire")
    @Size(max = 50, message = "Le nom de la marque : 50 caractères au plus")
    @Column(name = "nom", nullable = false, length = 50)
    @ToString.Include
    private String nom;
}
