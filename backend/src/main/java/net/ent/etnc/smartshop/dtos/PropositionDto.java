package net.ent.etnc.smartshop.dtos;

import lombok.*;

import java.util.List;

/**
 * Réponse de POST /api/chat/proposer/ : les configurations du catalogue proposées par le chatbot.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropositionDto {

    /** De 1 à 3 miniatures, au même format que la boutique (vide seulement si aucune configuration n'est vendable). */
    private List<ConfigResumeDto> configurations;

    /** Pourquoi ce choix, en français, à afficher au client. */
    private String explication;
}
