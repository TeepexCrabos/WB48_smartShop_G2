package net.ent.etnc.smartshop.models.ia;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * API publique du chatbot Smart Shop.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/chat")
public class ControllerChat {

    private final ServiceChat serviceChat;

    /**
     * POST /api/chat
     *
     * @param demande message et paramètres de conversation
     * @return réponse progressive au format Server-Sent Events
     */
    @PostMapping(
        value = {"", "/"},
        produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public Flux<String> discuter(@Valid @RequestBody DemandeChatDto demande) {
        return serviceChat.discuter(demande);
    }

    /**
     * Récupère l'historique d'une conversation.
     *
     * @param conversationId identifiant de la conversation
     * @return historique chronologique des messages
     */
    @GetMapping({"/{conversationId}/historique", "/{conversationId}/historique/"})
    public List<MessageHistoriqueDto> historique(
        @PathVariable String conversationId) {
        return serviceChat.historique(conversationId);
    }

    /**
     * Supprime une conversation et son historique.
     *
     * @param conversationId identifiant de la conversation
     * @return réponse HTTP 204
     */
    @DeleteMapping({"/{conversationId}", "/{conversationId}/"})
    public ResponseEntity<Void> supprimerConversation(
        @PathVariable String conversationId) {
        serviceChat.supprimerConversation(conversationId);
        return ResponseEntity.noContent().build();
    }

}
