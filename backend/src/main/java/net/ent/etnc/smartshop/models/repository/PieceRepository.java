package net.ent.etnc.smartshop.models.repository;

import net.ent.etnc.smartshop.models.entities.Piece;
import net.ent.etnc.smartshop.models.repository.commons.BaseRepository;
import org.springframework.stereotype.Repository;

/**
 * Accès aux pièces (les 8 types) en base.
 */
@Repository
public interface PieceRepository extends BaseRepository<Piece> {
}
