package net.ent.etnc.smartshop.models.ia;

import net.ent.etnc.smartshop.dtos.ConfigResumeDto;
import net.ent.etnc.smartshop.dtos.PropositionDto;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Scénario de la carte Trello avec le vrai modèle : « jouer en 1440p avec 1 500 € », 5 fois sur 5.
 * <p>
 * Utilise le modèle de app.ia.modele-chat : à relancer quand on en change, pour vérifier qu'il choisit toujours bien.
 * Très lent sans carte graphique : lancé seulement si la variable TEST_IA vaut true.
 * Exemple : TEST_IA=true mvn test -Dtest=PropositionOllamaTest
 */
@EnabledIfEnvironmentVariable(named = "TEST_IA", matches = "true")
@SpringBootTest(properties = "app.ia.rag.actif=true")
class PropositionOllamaTest {

    private static final String URL_OLLAMA = System.getenv().getOrDefault("SPRING_AI_OLLAMA_BASE_URL", "http://localhost:11435");

    @Autowired
    private ServiceProposition serviceProposition;

    @Autowired
    private ChatMemory chatMemory;

    @BeforeAll
    static void verifierOllama() {
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build()) {
            HttpResponse<String> reponse = client.send(HttpRequest.newBuilder(URI.create(URL_OLLAMA + "/api/tags")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assumeTrue(reponse.statusCode() == 200, "Ollama ne répond pas correctement : test ignoré");
        } catch (Exception e) {
            assumeTrue(false, "Ollama ne répond pas sur " + URL_OLLAMA + " : test ignoré");
        }
    }

    @RepeatedTest(5)
    void jouerEn1440pAvec1500Euros() {
        String id = UUID.randomUUID().toString();
        chatMemory.add(id, List.of(
                new UserMessage("Bonjour, je cherche un PC pour jouer en 1440p."),
                new AssistantMessage("Très bien ! Quel est votre budget maximum ?"),
                new UserMessage("1 500 € maximum")));

        long debut = System.currentTimeMillis();
        PropositionDto proposition = serviceProposition.proposer(id);
        System.out.printf("%nProposition en %d s : %s%n  %s%n", (System.currentTimeMillis() - debut) / 1000,
                proposition.getConfigurations().stream().map(ConfigResumeDto::getNom).toList(), proposition.getExplication());

        // Le modèle doit avoir choisi lui-même : le choix de secours ne compte pas
        assertThat(proposition.getExplication()).isNotBlank().doesNotContain("la plus proche est");
        assertThat(proposition.getConfigurations()).hasSizeBetween(1, 3)
                .noneMatch(ConfigResumeDto::isIncomplete)
                .first().extracting(ConfigResumeDto::getNom).isEqualTo("Gamer 1440p");
    }
}
