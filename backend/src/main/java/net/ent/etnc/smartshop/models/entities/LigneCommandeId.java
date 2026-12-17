package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

/**
 * Clé composée d'une ligne de commande : une configuration est au plus une fois dans une commande (RG19).
 */
@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class LigneCommandeId implements Serializable {

    /** Id de la commande. */
    @Column(name = "id_commande")
    private Long idCommande;

    /** Id de la configuration. */
    @Column(name = "id_configuration")
    private Long idConfiguration;
}
