package net.ent.etnc.smartshop.models.services.commons;


import net.ent.etnc.smartshop.models.services.exception.ServiceException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Contrat CRUD commun a tous les services.
 * ServiceException est reservee aux regles metier : une erreur technique remonte telle quelle.
 *
 * @param <T>  type d'entite
 * @param <ID> type de l'identifiant
 */
public interface Service<T, ID> {

    /**
     * @param entity entite a creer (son id est ignore)
     * @return l'entite enregistree, avec son id
     * @throws ServiceException si une regle metier refuse la creation (ex. cle deja prise)
     */
    T create(T entity) throws ServiceException;

    /**
     * @param entity nouvel etat de l'entite, avec son id (le controller y met celui de l'URL)
     * @return l'entite enregistree
     * @throws ServiceException si aucune entite n'a cet id, ou si une regle metier refuse la modification
     */
    T update(T entity) throws ServiceException;

    /**
     * Enregistre plusieurs entites d'un coup (InitData), sans controle metier.
     *
     * @param entities entites a enregistrer
     * @return les entites enregistrees, avec leur id
     */
    List<T> saveAll(Collection<T> entities);

    /**
     * @param id id cherche
     * @return l'entite, ou vide
     */
    Optional<T> findById(ID id);

    /**
     * @param pageable page demandee (Pageable.unpaged() pour tout)
     * @return une page d'entites
     */
    Page<T> findAll(Pageable pageable);

    /**
     * @param spec     criteres (null = aucun)
     * @param pageable page demandee
     * @return une page d'entites
     */
    Page<T> findAll(Specification<T> spec, Pageable pageable);

    /**
     * Suppression logique (soft delete) : la ligne reste en base, archivee, et peut etre restauree.
     *
     * @param id id de l'entite a supprimer
     */
    void deleteById(ID id);

    /**
     * @param entity entite a supprimer (seul son id compte)
     */
    void delete(T entity);

    /**
     * @return le nombre d'entites
     */
    long count();

    /**
     * @param id id cherche
     * @return vrai si une entite a cet id
     */
    boolean existsById(ID id);

    /**
     * Restaure une entite supprimee (soft delete) : elle revient avec ses collections et ses liens.
     *
     * @param id id de l'entite supprimee
     * @return l'entite restauree, ou vide si aucune entite n'a jamais porte cet id
     */
    Optional<T> restoreSoftDelete(ID id);
}
