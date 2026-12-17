package net.ent.etnc.smartshop.models.ia;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Teste le préchauffage sans vrai Ollama : un petit serveur HTTP de Java joue le rôle d'Ollama
 * et note les requêtes reçues.
 */
class PrechauffageOllamaTest {

    /** Faux Ollama, sur un port libre choisi par le système. */
    private HttpServer fauxOllama;

    /** Requêtes reçues par le faux Ollama : "adresse corps-JSON". */
    private final List<String> requetes = new CopyOnWriteArrayList<>();

    /** Code HTTP renvoyé par le faux Ollama (200 = tout va bien). */
    private volatile int codeReponse = 200;

    @BeforeEach
    void demarrerFauxOllama() throws IOException {
        fauxOllama = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        fauxOllama.createContext("/", echange -> {
            String corps = new String(echange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            requetes.add(echange.getRequestURI().getPath() + " " + corps);
            byte[] reponse = "{}".getBytes(StandardCharsets.UTF_8);
            echange.sendResponseHeaders(codeReponse, reponse.length);
            echange.getResponseBody().write(reponse);
            echange.close();
        });
        fauxOllama.start();
    }

    @AfterEach
    void arreterFauxOllama() {
        fauxOllama.stop(0);
    }

    /** Crée le préchauffage avec les mêmes valeurs qu'application.yaml, mais vers le faux Ollama. */
    private PrechauffageOllama prechauffage(String url) {
        return new PrechauffageOllama(url, true, "gemma3:4b", "nomic-embed-text", "2h", 8192);
    }

    private String urlFauxOllama() {
        return "http://127.0.0.1:" + fauxOllama.getAddress().getPort();
    }

    @Test
    void chargeLeModeleDeChatPuisCeluiDesEmbeddings() {
        boolean reussi = prechauffage(urlFauxOllama()).prechauffer();

        assertThat(reussi).isTrue();
        assertThat(requetes).hasSize(2);
        // Chat : pas de prompt (chargement seul), keep_alive long, même contexte que le chatbot
        assertThat(requetes.get(0))
                .startsWith("/api/generate ")
                .contains("\"model\":\"gemma3:4b\"", "\"keep_alive\":\"2h\"", "\"num_ctx\":8192")
                .doesNotContain("prompt");
        // Embeddings : un mot suffit pour charger le modèle
        assertThat(requetes.get(1))
                .startsWith("/api/embed ")
                .contains("\"model\":\"nomic-embed-text\"", "\"keep_alive\":\"2h\"");
    }

    @Test
    void modeleAbsentNeFaitPasPlanterLeBack() {
        // Ollama répond 404 quand le modèle n'est pas téléchargé
        codeReponse = 404;

        assertThat(prechauffage(urlFauxOllama()).prechauffer()).isFalse();
    }

    @Test
    void ollamaArreteNeFaitPasPlanterLeBack() {
        int port = fauxOllama.getAddress().getPort();
        fauxOllama.stop(0);

        assertThat(prechauffage("http://127.0.0.1:" + port).prechauffer()).isFalse();
    }
}
