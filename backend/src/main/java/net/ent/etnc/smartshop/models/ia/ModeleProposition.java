package net.ent.etnc.smartshop.models.ia;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Appel au modèle de chat (app.ia.modele-chat) pour choisir des configurations du catalogue.
 * Classe à part : les tests la remplacent par une fausse, et vérifient le garde-fou sans Ollama.
 */
@Slf4j
@Component
public class ModeleProposition {

    /** Longueur maximum de la réponse, en jetons : sans carte graphique, c'est elle qui coûte le plus de temps. */
    private static final int LONGUEUR_MAX = 300;

    /** Longueur maximum de l'explication, en caractères : sans elle, le modèle se répète jusqu'à couper le JSON. */
    static final int EXPLICATION_MAX = 400;

    /** Passe de la classe PropositionIa au schéma JSON, puis du JSON reçu à l'objet Java. */
    private final BeanOutputConverter<PropositionIa> convertisseur = new BeanOutputConverter<>(PropositionIa.class);

    private final ChatClient chatClient;

    /** Consignes données au modèle (src/main/resources/prompts/proposition.st). */
    private final Resource prompt;

    /** Temps d'attente maximum d'une réponse (app.ia.proposition.delai-max). */
    private final Duration delaiMax;

    public ModeleProposition(ChatClient.Builder builder,
                             @Value("classpath:prompts/proposition.st") Resource prompt,
                             @Value("${app.ia.proposition.delai-max}") Duration delaiMax) {
        this.chatClient = builder.build();
        this.prompt = prompt;
        this.delaiMax = delaiMax;
    }

    /**
     * @param catalogue    configurations parmi lesquelles choisir, une par ligne
     * @param conversation messages échangés avec le client
     * @param relance      consigne ajoutée au deuxième essai, vide au premier
     * @return la réponse du modèle (sans aucun id si elle est illisible), ou vide si Ollama est en panne ou trop lent
     */
    public Optional<PropositionIa> demander(String catalogue, String conversation, String relance) {
        // L'appel part dans un autre fil : c'est ce qui permet d'arrêter d'attendre au bout du délai
        FutureTask<String> appel = new FutureTask<>(() -> appeler(catalogue, conversation, relance));
        Thread.ofVirtual().name("proposition-ia").start(appel);
        try {
            return Optional.of(convertir(appel.get(delaiMax.toMillis(), TimeUnit.MILLISECONDS)));
        } catch (TimeoutException e) {
            log.warn("Proposition : pas de réponse du modèle en {} s", delaiMax.toSeconds());
        } catch (ExecutionException e) {
            log.warn("Proposition : Ollama ne répond pas ({})", e.getCause().getMessage());
        } catch (InterruptedException e) {
            // arrêt du back pendant l'attente : on garde l'information pour le fil qui nous appelle
            Thread.currentThread().interrupt();
        } finally {
            // sans effet si l'appel est fini ; sinon l'interrompt
            appel.cancel(true);
        }
        return Optional.empty();
    }

    private String appeler(String catalogue, String conversation, String relance) {
        return chatClient.prompt()
                .user(u -> u.text(prompt)
                        .param("catalogue", catalogue)
                        .param("conversation", conversation)
                        .param("relance", relance))
                .options(OllamaChatOptions.builder()
                        // sans cela, un modèle qui « réfléchit » (qwen3) écrit un long raisonnement caché avant de répondre (docs/demo.md)
                        .disableThinking()
                        .numPredict(LONGUEUR_MAX)
                        // 0 : toujours la réponse la plus probable, donc un choix stable d'un essai à l'autre
                        .temperature(0.0)
                        // sortie structurée : Ollama reçoit le schéma de PropositionIa et ne peut pas écrire autre chose
                        .outputSchema(schema()))
                .call()
                .content();
    }

    /** Réponse vide ou coupée avant la fin du JSON : aucun id, donc le garde-fou relancera le modèle. */
    private PropositionIa convertir(String json) {
        try {
            PropositionIa p = convertisseur.convert(json);
            return new PropositionIa(p.configurationIds(), p.usage(), p.budgetMax(), phrasesCompletes(p.explication()));
        } catch (RuntimeException e) {
            log.warn("Proposition : réponse illisible du modèle : {}", json);
            return new PropositionIa(List.of(), null, 0, null);
        }
    }

    /** Schéma JSON de PropositionIa, avec deux limites en plus : de 1 à 3 ids, et une explication courte. */
    String schema() {
        ObjectNode schema = (ObjectNode) JsonMapper.shared().readTree(convertisseur.getJsonSchema());
        ObjectNode champs = (ObjectNode) schema.get("properties");
        ((ObjectNode) champs.get("configurationIds")).put("minItems", 1).put("maxItems", 3);
        ((ObjectNode) champs.get("explication")).put("maxLength", EXPLICATION_MAX);
        return schema.toString();
    }

    /** Une explication arrêtée à la limite finit au milieu d'une phrase : on retire ce dernier morceau. */
    static String phrasesCompletes(String texte) {
        if (texte == null || texte.length() < EXPLICATION_MAX) {
            return texte;
        }
        // Fin de phrase : un point, « ! » ou « ? » suivi d'un espace (pas le point d'un prix comme 1473.20)
        Matcher fin = Pattern.compile("^.*[.!?](?=\\s)", Pattern.DOTALL).matcher(texte);
        return fin.find() ? fin.group() : texte;
    }
}
