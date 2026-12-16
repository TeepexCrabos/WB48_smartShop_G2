package net.ent.etnc.smartshop.models.repository.commons;


import net.ent.etnc.smartshop.models.entities.common.AbstractPersistableWithIdSetter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.Optional;

/**
 * Contrat commun des repositories : CRUD et pagination (JpaRepository), recherches multicriteres (Specification),
 * restauration d'une entite supprimee (soft delete). Implemente par BaseRepositoryImpl.
 *
 * @param <T> type d'entite
 */
@NoRepositoryBean
public interface BaseRepository<T extends AbstractPersistableWithIdSetter<Long>> extends JpaRepository<T, Long>, JpaSpecificationExecutor<T> {

    /**
     * Restaure une entite supprimee (soft delete).
     *
     * @param id identifiant de l'entite
     * @return l'entite restauree, ou vide si aucune ligne ne porte cet id
     */
    Optional<T> restoreSoftDelete(Long id);
}
