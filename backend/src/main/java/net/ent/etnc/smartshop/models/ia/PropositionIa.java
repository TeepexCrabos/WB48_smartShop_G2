package net.ent.etnc.smartshop.models.ia;

import net.ent.etnc.smartshop.models.entities.references.UsagePrincipal;

import java.util.List;

/**
 * Réponse structurée demandée au modèle de chat : Spring AI lui impose ce format JSON, puis le convertit en objet Java.
 * On ne fait jamais confiance à ces valeurs : {@link ServiceProposition} les vérifie toutes.
 *
 * @param configurationIds ids des configurations choisies dans le catalogue
 * @param usage            usage compris par le modèle, pour chercher la configuration la plus proche si les ids sont mauvais
 * @param budgetMax        budget maximum en euros, 0 si le client n'en a pas donné (même utilité que usage)
 * @param explication      explication pour le client
 */
public record PropositionIa(List<Long> configurationIds, UsagePrincipal usage, Integer budgetMax, String explication) {
}
