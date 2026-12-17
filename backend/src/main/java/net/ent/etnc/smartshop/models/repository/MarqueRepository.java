package net.ent.etnc.smartshop.models.repository;

import net.ent.etnc.smartshop.models.entities.Marque;
import net.ent.etnc.smartshop.models.repository.commons.BaseRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Accès aux marques en base.
 */
@Repository
public interface MarqueRepository extends BaseRepository<Marque> {

    /**
     * @param nom nom cherché
     * @return l'élément, ou vide
     */
    Optional<Marque> findByNom(String nom);
}
