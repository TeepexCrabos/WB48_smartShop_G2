package net.ent.etnc.smartshop.models.ia;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Corps de la requête POST /api/chat.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DemandeChatDto {

    @NotBlank(message = "L'identifiant de conversation est obligatoire")
    private String conversationId;

    @NotNull(message = "Le mode de conversation est obligatoire")
    private ModeChat mode;

    @NotBlank(message = "Le message est obligatoire")
    private String message;
}
