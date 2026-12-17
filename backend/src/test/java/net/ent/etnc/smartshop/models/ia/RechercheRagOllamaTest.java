package net.ent.etnc.smartshop.models.ia;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Vérifie, avec le vrai Ollama, qu'une question retrouve les bons morceaux du RAG.
 * <p>
 * Ce test a besoin d'Ollama (docker compose up -d) avec le modèle nomic-embed-text. Si Ollama ne répond pas,
 * il est ignoré (« skipped ») au lieu d'échouer : mvn test passe aussi sur un PC sans Ollama.
 * <p>
 * Pour chaque question, on attend un titre précis parmi les morceaux trouvés (titre d'une section du
 * fichier de règles, ou nom d'une configuration). La console affiche aussi tout ce qui a été trouvé,
 * avec la similarité : utile pour régler app.ia.rag.nb-morceaux ou réécrire une section mal trouvée.
 */
// Ce test seul active le chargement du RAG (coupé dans src/test/resources/config/application.yaml)
@SpringBootTest(properties = {"app.ia.rag.actif=true"})
class RechercheRagOllamaTest {

    /** Même adresse par défaut que application.yaml. */
    private static final String URL_OLLAMA = System.getenv().getOrDefault("SPRING_AI_OLLAMA_BASE_URL", "http://localhost:11435");

    @Autowired
    private RechercheRag rechercheRag;

    /**
     * Exécuté avant le démarrage de Spring : si Ollama ou nomic-embed-text manque, tous les tests sont ignorés.
     */
    @BeforeAll
    static void verifierOllama() {
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build()) {
            HttpResponse<String> reponse = client.send(HttpRequest.newBuilder(URI.create(URL_OLLAMA + "/api/tags")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assumeTrue(reponse.body().contains("nomic-embed-text"), "nomic-embed-text n'est pas téléchargé dans Ollama");
        } catch (Exception e) {
            assumeTrue(false, "Ollama ne répond pas sur " + URL_OLLAMA + " : test ignoré");
        }
    }

    /**
     * @param question     question d'un client
     * @param titreAttendu titre qui doit être parmi les morceaux trouvés
     */
    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', quoteCharacter = '"', textBlock = """
            Mon écran reste noir, je n'ai pas de carte graphique                     | R6 – Une carte graphique est obligatoire si le processeur n'a pas de partie graphique
            Quelle puissance d'alimentation faut-il pour une RTX 5080 ?              | R7 – L'alimentation doit être assez puissante
            Un Ryzen AM5 rentre-t-il dans une carte mère LGA1700 ?                   | R1 – Le socket du processeur doit être celui de la carte mère
            Puis-je mettre des barrettes DDR5 sur ma carte mère DDR4 ?               | R2 – Le type de mémoire (DDR4 ou DDR5) doit être accepté par la carte mère et par le processeur
            Mon ventirad Noctua tiendra-t-il dans mon boîtier ?                      | R8 – Le refroidissement doit convenir au socket et tenir dans le boîtier
            Je veux jouer en 1440p avec un budget de 1500 euros                      | Conseil – Jeu en 1440p
            Je veux jouer en 1440p avec un budget de 1500 euros                      | Gamer 1440p
            Un petit PC discret à mettre sous la télé du salon                       | Conseil – Petit PC de salon
            Un ordinateur pour faire du montage vidéo 4K et de la 3D                 | Conseil – Création (montage vidéo, rendu 3D)
            J'ai une carte graphique Matrox G200, est-elle compatible ?              | Conseil – Ma pièce est-elle compatible ? Pièce que le catalogue ne connaît pas
            Que contient la configuration Gamer 4K Ultime ?                          | Gamer 4K Ultime
            Un PC pas cher pour la bureautique et les études                         | Bureau Essentiel
            Quelle configuration pour jouer et streamer sur Twitch en même temps ?  | Streamer Pro
            """)
    void trouveLeBonMorceau(String question, String titreAttendu) {
        List<Document> trouves = rechercheRag.chercher(question);

        System.out.println("\nQuestion : " + question);
        trouves.forEach(d -> System.out.printf("  %.3f  %s%n", d.getScore(), d.getMetadata().get("titre")));

        assertThat(trouves).extracting(d -> d.getMetadata().get("titre")).contains(titreAttendu);
    }
}
