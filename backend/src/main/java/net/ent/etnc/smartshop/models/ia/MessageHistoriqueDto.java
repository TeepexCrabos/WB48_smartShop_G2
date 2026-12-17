package net.ent.etnc.smartshop.models.ia;

/**
 * Message renvoyé dans l'historique d'une conversation.
 *
 * @param role rôle de l'auteur : utilisateur ou assistant
 * @param texte contenu du message
 * @param mode mode utilisé pendant cet échange
 */
public record MessageHistoriqueDto(
    String role,
    String texte,
    ModeChat mode
) {
}
