package net.ent.etnc.smartshop.models.ia;

import net.ent.etnc.smartshop.models.entities.references.TypePiece;

import java.util.List;

/**
 * Réponse structurée demandée au modèle de chat : les pièces citées par le client.
 * Le modèle recopie seulement des noms. C'est Java qui les cherche dans le catalogue ({@link RapprochementPieces}).
 *
 * @param pieces pièces citées, liste vide si le client n'en cite aucune
 */
public record ConfigDecrite(List<PieceDecrite> pieces) {

    /**
     * @param type un des 8 types de pièces
     * @param nom  nom écrit par le client
     */
    public record PieceDecrite(TypePiece type, String nom) {
    }
}
