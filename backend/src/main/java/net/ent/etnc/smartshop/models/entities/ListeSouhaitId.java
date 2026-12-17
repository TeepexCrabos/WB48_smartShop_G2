
package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@Embeddable
public class ListeSouhaitId implements Serializable {

    @Column(name = "id_utilisateur")
    private Long idUtilisateur;

    @Column(name = "id_configuration")
    private Long idConfiguration;
}
