package net.ent.etnc.smartshop.models.ia;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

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
}
