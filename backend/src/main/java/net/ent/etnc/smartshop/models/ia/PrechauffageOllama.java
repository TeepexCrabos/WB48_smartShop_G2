package net.ent.etnc.smartshop.models.ia;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;

/**
 * Préchauffage des modèles d'IA au démarrage du back (carte Trello « Préchauffage du modèle »).
 * <p>
 * Le problème : au tout premier appel, Ollama doit charger le modèle depuis le disque vers la mémoire.
 * Sans carte graphique, cela peut prendre une minute. Si ce premier appel tombe pendant la démo,
 * le jury attend devant un écran vide.
 * <p>
 * La solution : dès que le back a démarré, on envoie nous-mêmes un petit appel à chaque modèle
 * (chat et embeddings), en demandant à Ollama de les garder chargés longtemps ({@code keep_alive}).
 * Quand le premier client parle au chatbot, le modèle est déjà prêt.
 * <p>
 * Pourquoi pas Spring AI ici : ce préchauffage parle directement à l'API HTTP d'Ollama avec le
 * {@link RestClient} de Spring, déjà présent dans le projet. Il marche donc avant même que Spring AI
 * soit ajouté au pom.xml, et il ne dépend pas du code du chatbot.
 * <p>
 * Les adresses appelées (documentation de l'API Ollama) :
 * <ul>
 *   <li>{@code POST /api/generate} sans prompt : charge le modèle de chat en mémoire, sans rien générer ;</li>
 *   <li>{@code POST /api/embed} avec un mot : charge le modèle d'embeddings (et calcule un vecteur, très vite).</li>
 * </ul>
 */
@Slf4j
@Component
// Ordre le plus tard possible : s'exécute après InitUtilisateurs, InitData et, plus tard, le chargement du RAG
@Order(Ordered.LOWEST_PRECEDENCE)
public class PrechauffageOllama implements ApplicationRunner {

    /** Client HTTP vers Ollama (son adresse de base est déjà réglée). */
    private final RestClient ollama;

    /** Interrupteur : false pour ne pas préchauffer (par exemple sur un PC sans Ollama). */
    private final boolean actif;

    /** Nom du modèle de chat, par exemple gemma3:4b. */
    private final String modeleChat;

    /** Nom du modèle d'embeddings, par exemple nomic-embed-text. */
    private final String modeleEmbedding;

    /** Durée pendant laquelle Ollama garde les modèles en mémoire après le dernier appel, par exemple 2h. */
    private final String keepAlive;

    /**
     * Taille du contexte du modèle de chat (en jetons).
     * Attention : elle doit être la même que celle utilisée par le chatbot. Si elle change,
     * Ollama recharge le modèle, et le préchauffage n'aura servi à rien.
     */
    private final int numCtx;

    /**
     * Spring remplit chaque paramètre avec la valeur d'application.yaml (annotation @Value).
     */
    public PrechauffageOllama(
            @Value("${spring.ai.ollama.base-url}") String urlOllama,
            @Value("${app.ia.prechauffage.actif}") boolean actif,
            @Value("${app.ia.modele-chat}") String modeleChat,
            @Value("${app.ia.modele-embedding}") String modeleEmbedding,
            @Value("${app.ia.keep-alive}") String keepAlive,
            @Value("${app.ia.num-ctx}") int numCtx) {
        // Délais d'attente : 5 secondes pour joindre Ollama, 5 minutes pour la réponse
        // (le chargement d'un modèle sur une machine lente peut être long).
        SimpleClientHttpRequestFactory delais = new SimpleClientHttpRequestFactory();
        delais.setConnectTimeout(Duration.ofSeconds(5));
        delais.setReadTimeout(Duration.ofMinutes(5));

        this.ollama = RestClient.builder()
                .baseUrl(urlOllama)
                .requestFactory(delais)
                .build();
        this.actif = actif;
        this.modeleChat = modeleChat;
        this.modeleEmbedding = modeleEmbedding;
        this.keepAlive = keepAlive;
        this.numCtx = numCtx;
    }

    /**
     * Appelé une fois par Spring Boot, quand l'application a fini de démarrer.
     * Le préchauffage tourne dans un fil d'exécution à part (thread) : le back accepte les requêtes
     * tout de suite, sans attendre la fin du chargement des modèles.
     */
    @Override
    public void run(ApplicationArguments args) {
        if (!actif) {
            log.info("Préchauffage d'Ollama désactivé (app.ia.prechauffage.actif = false)");
            return;
        }
        Thread.ofVirtual().name("prechauffage-ollama").start(this::prechauffer);
    }

    /**
     * Charge les deux modèles l'un après l'autre et écrit dans les logs le temps de chaque chargement.
     * Une panne d'Ollama ne doit pas empêcher la boutique de marcher : on écrit un avertissement,
     * sans relancer l'erreur.
     *
     * @return true si les deux modèles sont chargés
     */
    boolean prechauffer() {
        try {
            chronometrer("chat " + modeleChat, this::chargerModeleChat);
            chronometrer("embeddings " + modeleEmbedding, this::chargerModeleEmbedding);
            log.info("Préchauffage d'Ollama terminé : modèles gardés en mémoire pendant {}", keepAlive);
            return true;
        } catch (Exception e) {
            // Causes habituelles : Ollama n'est pas démarré, ou ollama-init n'a pas fini de télécharger les modèles
            log.warn("Préchauffage d'Ollama impossible ({}). Vérifier « docker compose ps » et « docker compose logs ollama-init ». "
                    + "Le chatbot marchera quand même, mais sa première réponse sera lente.", e.getMessage());
            return false;
        }
    }

    /** Envoie à Ollama une demande de génération sans prompt : le modèle est chargé, rien n'est généré. */
    private void chargerModeleChat() {
        Map<String, Object> corps = Map.of(
                "model", modeleChat,
                "keep_alive", keepAlive,
                // Même taille de contexte que le chatbot, sinon Ollama rechargerait le modèle au premier vrai appel
                "options", Map.of("num_ctx", numCtx));
        envoyer("/api/generate", corps);
    }

    /** Demande le vecteur d'un seul mot : charge le modèle d'embeddings du RAG. */
    private void chargerModeleEmbedding() {
        Map<String, Object> corps = Map.of(
                "model", modeleEmbedding,
                "input", "bonjour",
                "keep_alive", keepAlive);
        envoyer("/api/embed", corps);
    }

    /** Envoie un POST en JSON à Ollama. Une réponse d'erreur (404 si le modèle manque...) lève une exception. */
    private void envoyer(String adresse, Map<String, Object> corps) {
        ollama.post()
                .uri(adresse)
                .contentType(MediaType.APPLICATION_JSON)
                .body(corps)
                .retrieve()
                .toBodilessEntity();
    }

    /** Lance une action et écrit sa durée dans les logs. */
    private void chronometrer(String nom, Runnable action) {
        long debut = System.nanoTime();
        log.info("Préchauffage du modèle {}...", nom);
        action.run();
        long secondes = Duration.ofNanos(System.nanoTime() - debut).toSeconds();
        log.info("Modèle {} prêt en {} s", nom, secondes);
    }
}
