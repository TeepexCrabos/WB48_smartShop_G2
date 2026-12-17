package net.ent.etnc.smartshop.models.entities;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Une configuration dans la liste de souhaits d'un client, sans quantité ni note.
 * La clé primaire est le couple utilisateur + configuration : la base refuse donc les doublons (RG17).
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "liste_souhaits")
public class ListeSouhait {

    /** Clé composée, remplie par Hibernate à partir des deux relations (@MapsId). */
    @EmbeddedId
    private ListeSouhaitId id = new ListeSouhaitId();

    /** Client à qui appartient la liste. */
    @MapsId("idUtilisateur")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "id_utilisateur",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk___liste_souhaits___utilisateur")
    )
    private Utilisateur utilisateur;

    /** Configuration souhaitée. */
    @MapsId("idConfiguration")
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(
        name = "id_configuration",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk___liste_souhaits___configuration")
    )
    private Configuration configuration;

    public ListeSouhait(Utilisateur utilisateur, Configuration configuration) {
        this.utilisateur = utilisateur;
        this.configuration = configuration;
    }
}
