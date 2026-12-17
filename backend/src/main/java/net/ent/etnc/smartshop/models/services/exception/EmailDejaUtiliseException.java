package net.ent.etnc.smartshop.models.services.exception;

/**
 * Inscription avec un e-mail qui a déjà un compte (RG1).
 * Exception à part pour répondre 409 (conflit), et non 400 comme les autres ServiceException.
 */
public class EmailDejaUtiliseException extends ServiceException {

    public EmailDejaUtiliseException() {
        super("Cet e-mail est déjà utilisé");
    }
}
