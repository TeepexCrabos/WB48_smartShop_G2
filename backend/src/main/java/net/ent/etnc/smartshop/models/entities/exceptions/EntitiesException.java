package net.ent.etnc.smartshop.models.entities.exceptions;

/**
 * Regle metier d'une entite non respectee (ajouterXxx, regle) : son message est lu par le client.
 */
public class EntitiesException extends Exception {

    /**
     * @param message message destine au client
     */
    public EntitiesException(String message) {
        super(message);
    }

    /**
     * @param message message destine au client
     * @param cause   erreur d'origine
     */
    public EntitiesException(String message, Throwable cause) {
        super(message, cause);
    }
}
