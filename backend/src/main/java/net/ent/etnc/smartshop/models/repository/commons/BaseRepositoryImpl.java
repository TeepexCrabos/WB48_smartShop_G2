package net.ent.etnc.smartshop.models.repository.commons;


import net.ent.etnc.smartshop.models.entities.common.AbstractPersistableWithIdSetter;
import jakarta.persistence.EntityManager;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.metamodel.mapping.SoftDeleteMapping;
import org.hibernate.persister.entity.EntityPersister;
import org.springframework.data.jpa.repository.support.JpaEntityInformation;
import org.springframework.data.jpa.repository.support.SimpleJpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Implementation commune a tous les repositories (declaree par RepositoryConfig :
 * {@code @EnableJpaRepositories(repositoryBaseClass = BaseRepositoryImpl.class)}), reprise du cours v4.
 * <p>
 * Le soft delete d'Hibernate ({@code @SoftDelete}) cache les lignes archivees a toutes les requetes JPQL :
 * la restauration passe donc par une requete SQL native, construite a partir du metamodele d'Hibernate
 * (table, colonne d'archivage, colonne d'id) pour fonctionner sur toute entite.
 *
 * @param <T> type d'entite
 */
public class BaseRepositoryImpl<T extends AbstractPersistableWithIdSetter<Long>>
        extends SimpleJpaRepository<T, Long> implements BaseRepository<T> {

    /** Acces JPA. */
    private final EntityManager entityManager;

    /** Classe de l'entite geree. */
    private final Class<T> domainClass;

    /**
     * Appele par Spring Data pour chaque repository.
     *
     * @param entityInformation description de l'entite
     * @param entityManager     acces JPA
     */
    public BaseRepositoryImpl(JpaEntityInformation<T, ?> entityInformation, EntityManager entityManager) {
        super(entityInformation, entityManager);
        this.entityManager = entityManager;
        this.domainClass = entityInformation.getJavaType();
    }

    /**
     * Archive l'entite sans toucher a ses collections.
     * Le soft delete natif d'Hibernate efface les lignes des collections (ex. pc_ram) : une entite restauree
     * reviendrait vide. On ne marque que la ligne principale, la restauration est donc complete.
     *
     * @param id id de l'entite a archiver (null : rien)
     */
    @Override
    @Transactional
    public void deleteById(Long id) {
        if (id == null) {
            return;
        }
        SoftDeleteMapping softDelete = softDeleteMapping();
        String archive = switch (softDelete.getSoftDeleteStrategy()) {
            case TIMESTAMP -> "CURRENT_TIMESTAMP";
            case DELETED -> "TRUE";
            case ACTIVE -> "FALSE";
        };
        String active = switch (softDelete.getSoftDeleteStrategy()) {
            case TIMESTAMP -> "IS NULL";
            case DELETED -> "= FALSE";
            case ACTIVE -> "= TRUE";
        };
        String sql = "UPDATE " + softDelete.getTableName()
                + " SET " + softDelete.getColumnName() + " = " + archive
                + " WHERE " + idColumn() + " = :id AND " + softDelete.getColumnName() + " " + active;
        entityManager.flush();
        entityManager.createNativeQuery(sql).setParameter("id", id).executeUpdate();
        entityManager.clear();
    }

    /**
     * @param entity entite a archiver (seul son id compte)
     */
    @Override
    @Transactional
    public void delete(T entity) {
        if (entity != null) {
            deleteById(entity.getId());
        }
    }

    @Override
    @Transactional
    public Optional<T> restoreSoftDelete(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        SoftDeleteMapping softDelete = softDeleteMapping();
        String restauree = switch (softDelete.getSoftDeleteStrategy()) {
            case TIMESTAMP -> "NULL";
            case DELETED -> "FALSE";
            case ACTIVE -> "TRUE";
        };
        String sql = "UPDATE " + softDelete.getTableName()
                + " SET " + softDelete.getColumnName() + " = " + restauree
                + " WHERE " + idColumn() + " = :id";
        entityManager.flush();
        int lignes = entityManager.createNativeQuery(sql).setParameter("id", id).executeUpdate();
        if (lignes == 0) {
            return Optional.empty();
        }
        entityManager.clear();
        return findById(id);
    }

    /**
     * @return la description Hibernate de l'entite
     */
    private EntityPersister persister() {
        return entityManager.getEntityManagerFactory()
                .unwrap(SessionFactoryImplementor.class)
                .getMappingMetamodel()
                .getEntityDescriptor(domainClass);
    }

    /**
     * @return la colonne et la strategie du soft delete de l'entite
     */
    private SoftDeleteMapping softDeleteMapping() {
        SoftDeleteMapping softDelete = persister().getSoftDeleteMapping();
        if (softDelete == null) {
            throw new UnsupportedOperationException(domainClass.getSimpleName() + " n'est pas en soft delete");
        }
        return softDelete;
    }

    /**
     * @return le nom de la colonne d'id
     */
    private String idColumn() {
        return persister().getIdentifierColumnNames()[0];
    }
}
