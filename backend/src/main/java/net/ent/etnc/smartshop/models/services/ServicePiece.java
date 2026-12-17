package net.ent.etnc.smartshop.models.services;

import net.ent.etnc.smartshop.models.entities.Piece;
import net.ent.etnc.smartshop.models.services.commons.Service;

/**
 * Service des pièces, les 8 types ensemble : CRUD commun, avec une suppression qui remplit la colonne supprime.
 */
public interface ServicePiece extends Service<Piece, Long> {
}
