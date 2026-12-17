package net.ent.etnc.smartshop.models.ia;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.ent.etnc.smartshop.dtos.AnalyseDto;
import net.ent.etnc.smartshop.dtos.DemandePropositionDto;
import net.ent.etnc.smartshop.dtos.PropositionDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Proposition de configurations et analyse d'une configuration décrite, par le chatbot. Route publique (SecurityConfig : /api/chat/**) : pas de RoleRequis.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/chat")
public class ControllerProposition {

    private final ServiceProposition serviceProposition;
    private final ServiceAnalyse serviceAnalyse;

    /**
     * POST /api/chat/proposer/ : à appeler quand le client a décrit son besoin. Peut durer plusieurs dizaines de secondes.
     *
     * @param dto conversationId, le même que pour POST /api/chat
     * @return 200, 1 à 3 miniatures et une explication ; 400 si la conversation est vide ou inconnue
     */
    @PostMapping({"/proposer", "/proposer/"})
    public ResponseEntity<PropositionDto> proposer(@Valid @RequestBody DemandePropositionDto dto) {
        return ResponseEntity.ok(serviceProposition.proposer(dto.getConversationId()));
    }

    /**
     * POST /api/chat/analyser/ : à appeler en mode libre quand le client décrit un PC. Deux appels au modèle : plus long que proposer.
     *
     * @param dto conversationId, le même que pour POST /api/chat
     * @return 200, problèmes, pièces manquantes ou non vérifiables, et configurations ; 400 si la conversation est vide ou inconnue
     */
    @PostMapping({"/analyser", "/analyser/"})
    public ResponseEntity<AnalyseDto> analyser(@Valid @RequestBody DemandePropositionDto dto) {
        return ResponseEntity.ok(serviceAnalyse.analyser(dto.getConversationId()));
    }
}
