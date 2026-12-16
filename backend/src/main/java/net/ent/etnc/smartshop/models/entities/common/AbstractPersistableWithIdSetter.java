package net.ent.etnc.smartshop.models.entities.common;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import jakarta.persistence.Column;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SoftDelete;
import org.hibernate.annotations.SoftDeleteType;
import org.hibernate.annotations.UpdateTimestamp;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Classe mere des entites d'une API REST : id technique avec setter (le controller le fixe sur un PUT),
 * version pour le verrouillage optimiste (deux modifications simultanees ne s'ecrasent pas),
 * dates de creation et de derniere modification.
 * Suppression logique (soft delete, cours v4) : un DELETE remplit date_archive au lieu d'effacer la ligne ;
 * Hibernate cache alors la ligne a toutes les requetes, et PATCH /{id}/restore la fait revenir.
 *
 * @param <ID> type de l'identifiant
 */
@MappedSuperclass
@SoftDelete(columnName = "date_archive", strategy = SoftDeleteType.TIMESTAMP)
public abstract class AbstractPersistableWithIdSetter<ID extends Serializable> {

    /** Identifiant technique, genere par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Getter
    @Setter
    private ID id;

    /** Version, incrementee a chaque modification. */
    @Version
    @Getter
    @Setter
    private Long version;

    /** Date de creation, remplie par Hibernate ; jamais reecrite (un PUT n'en porte pas). */
    @Getter
    @CreationTimestamp
    @Column(name = "date_create", updatable = false)
    private LocalDate dateCreate;

    /** Date de la derniere modification, remplie par Hibernate. */
    @Getter
    @UpdateTimestamp
    @Column(name = "last_update")
    private LocalDate lastUpdate;
}
