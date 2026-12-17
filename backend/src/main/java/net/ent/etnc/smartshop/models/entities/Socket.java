package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import net.ent.etnc.smartshop.models.entities.common.AbstractPersistableWithIdSetter;

/**
 * Socket de processeur (AM4, AM5, LGA1700...) : liste fermée, remplie par les données de test (RG6).
 */
@Entity
@Table(name = "socket", uniqueConstraints = @UniqueConstraint(name = "uk___socket___libelle", columnNames = {"libelle"}))
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false, of = {"libelle"})
@ToString(onlyExplicitlyIncluded = true)
public class Socket extends AbstractPersistableWithIdSetter<Long> {

    /** Le libellé du socket, unique. */
    @Getter
    @Setter
    @NotBlank(message = "Le libellé du socket est obligatoire")
    @Size(max = 50, message = "Le libellé du socket : 50 caractères au plus")
    @Column(name = "libelle", nullable = false, length = 50)
    @ToString.Include
    private String libelle;
}
