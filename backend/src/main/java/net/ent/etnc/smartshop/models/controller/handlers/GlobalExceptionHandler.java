package net.ent.etnc.smartshop.models.controller.handlers;


import net.ent.etnc.smartshop.models.services.exception.ServiceException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * Transforme les exceptions des controllers en reponses HTTP, avec un message lisible par le client.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * ServiceException : seulement les contraintes metier, donc la faute du client (400).
     *
     * @param e exception metier
     * @return 400 et le message
     */
    @ExceptionHandler(ServiceException.class)
    public ResponseEntity<String> handleServiceException(ServiceException e) {
        return ResponseEntity.badRequest().body(e.getMessage());
    }

    /**
     * Corps de la requete refuse par la validation (Valid) : 400 et les messages, separes par « ; ».
     *
     * @param e erreurs de validation
     * @return 400 et les messages
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<String> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getAllErrors().stream()
                .map(er -> er.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining(" ; "));
        return ResponseEntity.badRequest().body(message);
    }

    /**
     * JSON illisible ou valeur impossible (ex. une marque qui n'existe pas dans l'enum) : 400.
     *
     * @param e erreur de lecture du corps
     * @return 400 et un message general
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<String> handleIllisible(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body("Requete illisible : verifiez le format et les valeurs envoyees");
    }

    /**
     * Version perimee (quelqu'un a modifie l'element entre-temps) : 409, le client doit recharger.
     *
     * @param e conflit de version
     * @return 409 et un message
     */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<String> handleConflit(OptimisticLockingFailureException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body("Cet element a ete modifie entre-temps : rechargez-le puis recommencez");
    }

    /**
     * Contrainte de la base refusee : element encore utilise (ex. une RAM montee dans un PC qu'on supprime)
     * ou valeur deja prise. 409, sans le texte SQL (il est dans les logs).
     *
     * @param e violation de contrainte
     * @return 409 et un message
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<String> handleContrainte(DataIntegrityViolationException e) {
        log.warn("Contrainte de la base refusee", e);
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body("Operation impossible : cet element est encore utilise, ou une valeur est deja prise");
    }

    /**
     * Parametre de l'URL du mauvais type (ex. /api/pcs/abc pour un id) : 400.
     *
     * @param e erreur de conversion
     * @return 400 et le nom du parametre
     */
    @ExceptionHandler(TypeMismatchException.class)
    public ResponseEntity<String> handleTypeMismatch(TypeMismatchException e) {
        return ResponseEntity.badRequest().body("Parametre invalide : " + e.getPropertyName());
    }

    /**
     * Toute autre erreur est technique : 500, sans detail pour le client (le detail est dans les logs).
     *
     * @param e erreur technique
     * @return 500
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleException(Exception e) {
        if (e instanceof ErrorResponse reponse) {
            // erreurs HTTP de Spring (URL inconnue 404, methode non permise 405...) : on garde leur statut
            return ResponseEntity.status(reponse.getStatusCode()).body(reponse.getBody().getDetail());
        }
        log.error("Erreur technique", e);
        return ResponseEntity.internalServerError().body("Erreur interne du serveur");
    }
}
