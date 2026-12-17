package net.ent.etnc.smartshop.models.ia;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeout;

/**
 * Ollama arrêté (adresse où rien n'écoute) : l'appel rend la main dans le délai, sans exception.
 * Sans délai maximum, Spring AI recommencerait plusieurs fois et le client attendrait.
 */
@SpringBootTest(properties = {"spring.ai.ollama.base-url=http://localhost:1", "app.ia.proposition.delai-max=3s"})
class ModelePropositionTest {

    @Autowired
    private ModeleProposition modele;

    @Test
    void ollamaArreteRendLaMainDansLeDelai() {
        assertTimeout(Duration.ofSeconds(8), () ->
                assertThat(modele.demander("1 | PC", "Client : bonjour", "")).isEmpty());
    }

    /** Sans ces limites, qwen3:4b se répète et le JSON est coupé avant la fin. */
    @Test
    void leSchemaLimiteLesIdsEtLExplication() {
        assertThat(modele.schema()).contains("\"maxItems\":3", "\"maxLength\":" + ModeleProposition.EXPLICATION_MAX);
    }

    @Test
    void explicationCoupeeALaLimiteFinitParUnePhraseComplete() {
        String bon = "Idéal en 1440p. Il coûte 1473.20 € et respecte votre budget.";
        String coupe = (bon + " (1473.20 €) : 1440p" + " : 1440p".repeat(60)).substring(0, ModeleProposition.EXPLICATION_MAX);

        assertThat(ModeleProposition.phrasesCompletes(coupe)).isEqualTo(bon);
        assertThat(ModeleProposition.phrasesCompletes("Courte, sans point")).isEqualTo("Courte, sans point");
        assertThat(ModeleProposition.phrasesCompletes(null)).isNull();
    }
}
