package net.ent.etnc.smartshop.models.ia;

import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.services.PrixService;
import net.ent.etnc.smartshop.models.services.ServiceConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Teste la préparation des morceaux du RAG, sans Ollama : le découpage du fichier de règles,
 * et le texte des configurations du catalogue de InitData (vraie base PostgreSQL).
 * Le calcul des vecteurs et la recherche sont testés dans {@link RechercheRagOllamaTest}.
 */
@SpringBootTest
@Transactional
class ChargementRagTests {

    @Autowired
    private ServiceConfiguration serviceConfiguration;

    @Autowired
    private PrixService prixService;

    /** Le fichier de règles est dans le .jar (pom.xml) et se découpe en 17 sections, sans l'en-tête. */
    @Test
    void decoupeLesReglesParSection() throws IOException {
        String markdown = new ClassPathResource("rag/regles-compatibilite.md").getContentAsString(StandardCharsets.UTF_8);

        List<Document> morceaux = ChargementRag.decouperRegles(markdown);

        // 1 présentation + 8 règles + 8 conseils
        assertThat(morceaux).hasSize(17);
        assertThat(morceaux.getFirst().getMetadata()).containsEntry("titre", "Ce qu'est une configuration Smart Shop")
                .containsEntry("source", ChargementRag.SOURCE_REGLES);
        assertThat(morceaux.get(7).getText()).startsWith("R7 – L'alimentation doit être assez puissante\n")
                .contains("× 1,3");
        // L'en-tête du fichier (titre « # » et commentaire de rédaction) n'est dans aucun morceau
        assertThat(morceaux).allSatisfy(m -> assertThat(m.getText())
                .doesNotContain("<!--", "# Règles de compatibilité", "Document lu par le RAG", "##"));
    }

    /** Fichiers Windows (\r\n), sections vides et texte avant le premier titre. */
    @Test
    void decoupeUnTexteQuelconque() {
        String markdown = "# Titre\r\nintro ignorée\r\n## A\r\nligne 1\r\n\r\nligne 2\r\n## B\r\n";

        List<Document> morceaux = ChargementRag.decouperRegles(markdown);

        assertThat(morceaux).extracting(Document::getText).containsExactly("A\nligne 1\n\nligne 2", "B");
    }

    /** Une configuration avec carte graphique : toutes les caractéristiques utiles aux règles sont écrites. */
    @Test
    void ecritUneConfigurationEnTexte() {
        Configuration gamer = configuration("Gamer 1440p");

        String texte = ChargementRag.texteConfiguration(gamer, prixService.prixTotal(gamer), prixService.prixRemise(gamer));

        assertThat(texte).startsWith("Configuration du catalogue Smart Shop : « Gamer 1440p ».")
                .contains("Usage principal : Jeu.")
                .contains("AMD Ryzen 5 7600 (AMD), socket AM5, 6 cœurs à 3,80 GHz")
                .contains("format ATX, mémoire DDR5, 4 emplacements, 192 Go au maximum")
                .contains("12 Go de mémoire vidéo, longueur 261 mm")
                .contains("Corsair RM750e (Corsair), 750 W")
                .contains("ventirad de 159 mm de haut")
                .contains("Note des clients : 4,8/5.")
                // 189,90 + 179,90 + 109,90 + 599,90 + 104,90 + 94,90 + 29,90 + 84,90 + 79 (montage)
                .contains("Prix : 1 473,20 €, montage compris.")
                .doesNotContain("promotion");
    }

    /** Sans carte graphique et en promotion. */
    @Test
    void ecritUneConfigurationSansCarteGraphiqueEnPromotion() {
        Configuration bureau = configuration("Bureau Essentiel");

        String texte = ChargementRag.texteConfiguration(bureau, prixService.prixTotal(bureau), prixService.prixRemise(bureau));

        assertThat(texte).contains("Carte graphique : aucune, la partie graphique du processeur affiche l'image (règle R6).");

        Configuration gamer = configuration("Gamer 1080p");
        assertThat(ChargementRag.texteConfiguration(gamer, prixService.prixTotal(gamer), prixService.prixRemise(gamer)))
                .contains("en promotion à").contains("(-10 %) jusqu'au");
    }

    /**
     * @param nom nom d'une configuration de InitData
     * @return la configuration, avec ses pièces
     */
    private Configuration configuration(String nom) {
        return serviceConfiguration.rechercher(null, null, PageRequest.of(0, 1000)).stream()
                .filter(c -> c.getNom().equals(nom))
                .findFirst()
                .orElseThrow();
    }
}
