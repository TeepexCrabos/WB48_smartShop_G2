package net.ent.etnc.smartshop.models.services;

import net.ent.etnc.smartshop.models.entities.Utilisateur;

/**
 * Refresh tokens : creation au login, rotation, revocation.
 * Un token absent, expire, revoque ou d'un utilisateur supprime leve SessionInvalideException (401).
 */
public interface ServiceRefreshToken {

    /**
     * Resultat d'une rotation.
     *
     * @param utilisateur proprietaire, pour fabriquer le nouveau jeton JWT
     * @param nouveauBrut nouveau refresh token brut, a renvoyer dans le cookie
     */
    record Rotation(Utilisateur utilisateur, String nouveauBrut) {
    }

    /**
     * Refus d'un refresh token : le client doit se reconnecter.
     */
    class SessionInvalideException extends RuntimeException {

        /**
         * @param message raison, pour les logs
         */
        public SessionInvalideException(String message) {
            super(message);
        }
    }

    /**
     * Cree le premier refresh token d'une nouvelle famille (login).
     *
     * @param utilisateur utilisateur connecte
     * @return token brut, a mettre dans le cookie
     */
    String creer(Utilisateur utilisateur);

    /**
     * Revoque le token presente et en cree un nouveau de la meme famille.
     *
     * @param brut token brut lu dans le cookie
     * @return utilisateur et nouveau token brut
     * @throws SessionInvalideException token inconnu, expire, revoque (toute la famille est alors revoquee) ou utilisateur supprime
     */
    Rotation tourner(String brut) throws SessionInvalideException;

    /**
     * Revoque la famille du token (logout). Un token inconnu est ignore.
     *
     * @param brut token brut lu dans le cookie
     */
    void revoquer(String brut);
}
