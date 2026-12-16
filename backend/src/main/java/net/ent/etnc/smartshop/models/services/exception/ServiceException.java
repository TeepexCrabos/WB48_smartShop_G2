package net.ent.etnc.smartshop.models.services.exception;

/**
 * Erreur METIER de la couche service : introuvable, regle metier non respectee (cle deja prise...).
 * Jamais pour envelopper une erreur technique (base, reseau) : celle-ci remonte telle quelle.
 * Le GlobalExceptionHandler la renvoie au client en 400 avec son message.
 * RuntimeException comme dans le cours (v3) : Transactional annule la transaction quand elle est levee,
 * et un appelant n'est pas oblige de la declarer (les throws ServiceException restent comme documentation).
 */
public class ServiceException extends RuntimeException {

    /**
     * @param message message destine au client
     */
    public ServiceException(String message) {
        super(message);
    }

    /**
     * @param message message destine au client
     * @param cause   erreur metier d'origine (ex. EntitiesException)
     */
    public ServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
