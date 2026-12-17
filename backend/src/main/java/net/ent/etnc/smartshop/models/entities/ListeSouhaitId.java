package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * Clé composée d'un souhait : une configuration est au plus une fois dans la liste d'un client (RG17).
 * Serializable, equals et hashCode : obligatoires pour une clé composée en JPA.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@Embeddable
public class ListeSouhaitId implements Serializable {

    /** Id du client. */
    @Column(name = "id_utilisateur")
    private Long idUtilisateur;

    /** Id de la configuration. */
    @Column(name = "id_configuration")
    private Long idConfiguration;
}
