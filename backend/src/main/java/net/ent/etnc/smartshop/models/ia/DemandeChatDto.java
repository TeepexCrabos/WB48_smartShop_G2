package net.ent.etnc.smartshop.models.ia;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Corps de la requête POST /api/chat.
 * La route est ouverte à tous : on limite la taille des textes, sinon un très long message occuperait Ollama plusieurs minutes.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DemandeChatDto {

    @NotBlank(message = "L'identifiant de conversation est obligatoire")
    @Size(max = 100, message = "L'identifiant de conversation est trop long")
    private String conversationId;

    @NotNull(message = "Le mode de conversation est obligatoire")
    private ModeChat mode;

    @NotBlank(message = "Le message est obligatoire")
    @Size(max = 2000, message = "Le message ne doit pas dépasser 2 000 caractères")
    private String message;
}
