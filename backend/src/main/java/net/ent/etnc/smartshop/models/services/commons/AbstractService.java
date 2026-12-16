package net.ent.etnc.smartshop.models.services.commons;


import net.ent.etnc.smartshop.models.entities.common.AbstractPersistableWithIdSetter;
import net.ent.etnc.smartshop.models.repository.commons.BaseRepository;
import net.ent.etnc.smartshop.models.services.exception.ServiceException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Implementation commune de {@link Service}, appuyee sur un repository Spring Data.
 * Un service concret redefinit create / update pour ajouter ses regles metier (cle unique...).
 *
 * @param <T> type d'entite
 * @param <R> repository de l'entite
 */
public abstract class AbstractService<T extends AbstractPersistableWithIdSetter<Long>, R extends BaseRepository<T>> implements Service<T, Long> {

    /** Repository de l'entite. */
    protected final R repository;

    /**
     * @param repository repository de l'entite
     */
    protected AbstractService(R repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public T create(T entity) throws ServiceException {
        // un id ou une version envoyes par le client ne doivent pas ecraser une ligne existante
        entity.setId(null);
        entity.setVersion(null);
        return repository.save(entity);
    }

    @Override
    @Transactional
    public T update(T entity) throws ServiceException {
        if (entity.getId() == null) {
            throw new ServiceException("Identifiant manquant");
        }
        T existant = repository.findById(entity.getId())
                .orElseThrow(() -> new ServiceException("Aucun element ne porte l'identifiant " + entity.getId()));
        // sans version, Spring Data prendrait l'entite pour une nouvelle et tenterait un INSERT
        if (entity.getVersion() == null) {
            entity.setVersion(existant.getVersion());
        }
        return repository.save(entity);
    }

    @Override
    @Transactional
    public List<T> saveAll(Collection<T> entities) {
        return repository.saveAll(entities);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<T> findById(Long id) {
        return repository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<T> findAll(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<T> findAll(Specification<T> spec, Pageable pageable) {
        return spec == null ? repository.findAll(pageable) : repository.findAll(spec, pageable);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        repository.deleteById(id);
    }

    @Override
    @Transactional
    public void delete(T entity) {
        repository.deleteById(entity.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return repository.count();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(Long id) {
        return repository.existsById(id);
    }

    @Override
    @Transactional
    public Optional<T> restoreSoftDelete(Long id) {
        return repository.restoreSoftDelete(id);
    }
}
