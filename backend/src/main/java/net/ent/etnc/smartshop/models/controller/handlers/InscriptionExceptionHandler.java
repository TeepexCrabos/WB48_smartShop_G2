package net.ent.etnc.smartshop.models.controller.handlers;

import net.ent.etnc.smartshop.models.services.exception.EmailDejaUtiliseException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * E-mail déjà pris : 409. Traité AVANT le GlobalExceptionHandler du kit (Order),
 * qui répondrait 400 comme pour toute ServiceException. Fichier à part : le handler du kit ne change pas.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class InscriptionExceptionHandler {

    @ExceptionHandler(EmailDejaUtiliseException.class)
    public ResponseEntity<String> handleEmailDejaUtilise(EmailDejaUtiliseException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
    }
}
