package net.ent.etnc.smartshop.models.ia;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Appel au modèle de chat (app.ia.modele-chat) avec une réponse en JSON et un délai maximum.
 * Partagé par {@link ModeleProposition} et {@link ModeleAnalyse}.
 */
@Slf4j
@Component
public class AppelModele {

    private final ChatClient chatClient;

    /** Temps d'attente maximum d'une réponse (app.ia.proposition.delai-max). */
    private final Duration delaiMax;

    public AppelModele(ChatClient.Builder builder, @Value("${app.ia.proposition.delai-max}") Duration delaiMax) {
        this.chatClient = builder.build();
        this.delaiMax = delaiMax;
    }

    /**
     * @param nom         nom de l'appel, pour les logs
     * @param prompt      consignes (src/main/resources/prompts)
     * @param parametres  valeurs à mettre à la place des {...} du prompt
     * @param schema      schéma JSON imposé à la réponse
     * @param longueurMax longueur maximum de la réponse, en jetons
     * @return le JSON écrit par le modèle, ou vide si Ollama est en panne ou trop lent
     */
    public Optional<String> demander(String nom, Resource prompt, Map<String, Object> parametres, String schema, int longueurMax) {
        // L'appel part dans un autre fil : c'est ce qui permet d'arrêter d'attendre au bout du délai
        FutureTask<String> appel = new FutureTask<>(() -> appeler(prompt, parametres, schema, longueurMax));
        Thread.ofVirtual().name("appel-ia").start(appel);
        try {
            String json = appel.get(delaiMax.toMillis(), TimeUnit.MILLISECONDS);
            // Réponse sans texte : une chaîne vide, que l'appelant traite comme une réponse illisible
            return Optional.of(json == null ? "" : json);
        } catch (TimeoutException e) {
            log.warn("{} : pas de réponse du modèle en {} s", nom, delaiMax.toSeconds());
        } catch (ExecutionException e) {
            log.warn("{} : Ollama ne répond pas ({})", nom, e.getCause().getMessage());
        } catch (InterruptedException e) {
            // arrêt du back pendant l'attente : on garde l'information pour le fil qui nous appelle
            Thread.currentThread().interrupt();
        } finally {
            // sans effet si l'appel est fini ; sinon l'interrompt
            appel.cancel(true);
        }
        return Optional.empty();
    }

    private String appeler(Resource prompt, Map<String, Object> parametres, String schema, int longueurMax) {
        return chatClient.prompt()
                .user(u -> u.text(prompt).params(parametres))
                .options(OllamaChatOptions.builder()
                        // sans cela, un modèle qui « réfléchit » (qwen3) écrit un long raisonnement caché avant de répondre (docs/demo.md)
                        .disableThinking()
                        .numPredict(longueurMax)
                        // 0 : toujours la réponse la plus probable, donc un choix stable d'un essai à l'autre
                        .temperature(0.0)
                        // sortie structurée : Ollama reçoit le schéma et ne peut pas écrire autre chose
                        .outputSchema(schema))
                .call()
                .content();
    }
}
