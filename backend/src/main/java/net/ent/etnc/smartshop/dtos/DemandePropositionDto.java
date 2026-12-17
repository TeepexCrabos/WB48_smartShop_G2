package net.ent.etnc.smartshop.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * Corps de POST /api/chat/proposer/ et de POST /api/chat/analyser/.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DemandePropositionDto {

    /** Identifiant de la conversation, le même que celui envoyé à POST /api/chat. */
    @NotBlank(message = "Le conversationId est obligatoire")
    private String conversationId;
}
