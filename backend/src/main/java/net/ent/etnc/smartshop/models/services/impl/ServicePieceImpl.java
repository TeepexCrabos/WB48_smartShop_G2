package net.ent.etnc.smartshop.models.services.impl;

import net.ent.etnc.smartshop.models.entities.Piece;
import net.ent.etnc.smartshop.models.repository.PieceRepository;
import net.ent.etnc.smartshop.models.services.ServicePiece;
import net.ent.etnc.smartshop.models.services.commons.AbstractService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Implémentation de {@link ServicePiece}.
 */
@Service
public class ServicePieceImpl extends AbstractService<Piece, PieceRepository> implements ServicePiece {

    /**
     * @param repository accès aux pièces
     */
    public ServicePieceImpl(PieceRepository repository) {
        super(repository);
    }

    /**
     * Suppression logique par la colonne supprime (RG10), et non par date_archive comme dans le socle :
     * la pièce doit rester lisible depuis ses configurations, qui deviennent incomplètes (voir CHOIX.md).
     *
     * @param id id à supprimer
     */
    @Override
    @Transactional
    public void deleteById(Long id) {
        // pas de save : dans une transaction, Hibernate enregistre seul la modification
        repository.findById(id).ifPresent(e -> e.setSupprime(true));
    }

    @Override
    @Transactional
    public void delete(Piece entity) {
        deleteById(entity.getId());
    }

    @Override
    @Transactional
    public Optional<Piece> restoreSoftDelete(Long id) {
        Optional<Piece> entity = repository.findById(id);
        entity.ifPresent(e -> e.setSupprime(false));
        return entity;
    }
}
