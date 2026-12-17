package net.ent.etnc.smartshop.dtos;

import lombok.*;

import java.util.List;

/**
 * Réponse de POST /api/chat/analyser/ : ce que le back a vérifié dans la configuration décrite par le client.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalyseDto {

    /** Règles de compatibilité non respectées, ex. « R1 : le socket AM5 du processeur ne correspond pas... ». */
    private List<String> problemes;

    /** Types de pièces que le client n'a pas cités, ex. « Alimentation ». */
    private List<String> manquantes;

    /** Pièces citées mais pas reconnues dans le catalogue, donc non vérifiées, ex. « Mémoire : 16 Go de DDR5 ». */
    private List<String> nonVerifiables;

    /** Configurations du catalogue proposées, comme POST /api/chat/proposer/. */
    private List<ConfigResumeDto> configurations;

    /** Résumé de l'analyse et raison de la proposition, à afficher au client. */
    private String explication;
}
