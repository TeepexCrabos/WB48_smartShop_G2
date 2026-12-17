package net.ent.etnc.smartshop.models.ia;

import jakarta.servlet.Filter;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;
import net.ent.etnc.smartshop.models.entities.references.UsagePrincipal;
import net.ent.etnc.smartshop.models.ia.ConfigDecrite.PieceDecrite;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * POST /api/chat/analyser/ sans Ollama : les deux appels au modèle sont remplacés par des faux.
 * Catalogue de InitData, sur la vraie base PostgreSQL.
 */
@SpringBootTest
@Transactional
class AnalyseTests {

    private static final String EXEMPLE = "J'ai un Ryzen 7 7800X3D, une carte mère B760 et 16 Go de DDR5";

    @Autowired
    private WebApplicationContext contexte;

    @Autowired
    private ChatMemory chatMemory;

    @MockitoBean
    private ModeleAnalyse modeleAnalyse;

    @MockitoBean
    private ModeleProposition modeleProposition;

    @MockitoBean
    private RechercheRag rechercheRag;

    private MockMvc mvc;
    private String conversationId;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte)
                .addFilters(contexte.getBean("springSecurityFilterChain", Filter.class)).build();
        conversationId = UUID.randomUUID().toString();
    }

    /** « Fini quand » de la carte Trello, sans jeton. */
    @Test
    void exempleDeLaCarte() throws Exception {
        clientEcrit(EXEMPLE);
        modeleReleve(new PieceDecrite(TypePiece.PROCESSEUR, "Ryzen 7 7800X3D"),
                new PieceDecrite(TypePiece.CARTE_MERE, "B760"),
                new PieceDecrite(TypePiece.MEMOIRE, "16 Go de DDR5"));

        analyser().andExpect(status().isOk())
                .andExpect(jsonPath("$.problemes", contains(
                        "R1 : Le socket AM5 du processeur ne correspond pas au socket LGA1700 de la carte mère.")))
                .andExpect(jsonPath("$.manquantes", contains("Alimentation", "Boîtier", "Refroidissement", "Stockage")))
                .andExpect(jsonPath("$.nonVerifiables", contains("Mémoire : 16 Go de DDR5")))
                .andExpect(jsonPath("$.configurations", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.explication", containsString("AMD Ryzen 7 7800X3D")))
                .andExpect(jsonPath("$.explication", containsString("1 problème")));
    }

    /** Une B760 existe aussi en DDR5 : le back ne doit pas annoncer un problème de mémoire (revue de la PR 25). */
    @Test
    void chipsetSeulNAnnoncePasDeProblemeDeMemoire() throws Exception {
        clientEcrit("J'ai un i5-14400F, une B760 et une Kingston FURY Beast 32 Go DDR5 6000");
        modeleReleve(new PieceDecrite(TypePiece.PROCESSEUR, "i5-14400F"), new PieceDecrite(TypePiece.CARTE_MERE, "B760"),
                new PieceDecrite(TypePiece.MEMOIRE, "Kingston FURY Beast 32 Go DDR5 6000"));

        analyser().andExpect(jsonPath("$.problemes", empty()))
                .andExpect(jsonPath("$.nonVerifiables", empty()))
                .andExpect(jsonPath("$.explication", containsString("carte mère B760 (socket LGA1700 seulement)")));
    }

    /** Deux appels au modèle au maximum : avec une relance, la réponse pourrait dépasser le délai de nginx. */
    @Test
    void pasDeRelancePendantUneAnalyse() throws Exception {
        clientEcrit(EXEMPLE);
        modeleReleve(new PieceDecrite(TypePiece.PROCESSEUR, "Ryzen 7 7800X3D"));
        when(modeleProposition.demander(any(), any(), any()))
                .thenReturn(Optional.of(new PropositionIa(List.of(999_999_999L), UsagePrincipal.JEU, 1500, "Inventé")));

        analyser().andExpect(status().isOk()).andExpect(jsonPath("$.configurations[0].nom").value("Gamer 1440p"));
        verify(modeleProposition, times(1)).demander(any(), any(), any());
    }

    @Test
    void sansGraphiqueIntegreLaCarteGraphiqueManque() throws Exception {
        clientEcrit("J'ai un i5-14400F");
        modeleReleve(new PieceDecrite(TypePiece.PROCESSEUR, "i5-14400F"));

        analyser().andExpect(jsonPath("$.manquantes", hasItem("Carte graphique")))
                .andExpect(jsonPath("$.problemes", empty()));
    }

    /** Le client n'a pas écrit 7800X3D (le modèle a complété), et la B650 vient d'un message du bot. */
    @Test
    void pieceInventeeParLeModeleIgnoree() throws Exception {
        chatMemory.add(conversationId, new AssistantMessage("Avez-vous une B650 ?"));
        clientEcrit("J'ai un Ryzen 7");
        modeleReleve(new PieceDecrite(TypePiece.PROCESSEUR, "Ryzen 7 7800X3D"), new PieceDecrite(TypePiece.CARTE_MERE, "B650"));

        analyser().andExpect(jsonPath("$.nonVerifiables", empty()))
                .andExpect(jsonPath("$.manquantes", hasItems("Processeur", "Carte mère")))
                .andExpect(jsonPath("$.explication", containsString("aucune pièce")));
    }

    @Test
    void ollamaEnPanneLeDitEtNEstPasRappele() throws Exception {
        clientEcrit(EXEMPLE);
        when(modeleAnalyse.extraire(any())).thenReturn(Optional.empty());

        analyser().andExpect(status().isOk())
                .andExpect(jsonPath("$.configurations", hasSize(1)))
                .andExpect(jsonPath("$.explication", containsString("pas pu analyser")));
        verifyNoInteractions(modeleProposition);
    }

    @Test
    void conversationInconnueRefusee400() throws Exception {
        analyser().andExpect(status().isBadRequest()).andExpect(content().string(containsString("Conversation vide ou inconnue")));
        verifyNoInteractions(modeleAnalyse);
    }

    // ---------------------------------------------------------------------------------------------

    private void clientEcrit(String texte) {
        chatMemory.add(conversationId, new UserMessage(texte));
    }

    private void modeleReleve(PieceDecrite... pieces) {
        when(modeleAnalyse.extraire(any())).thenReturn(Optional.of(new ConfigDecrite(List.of(pieces))));
        // Le choix des configurations est testé dans PropositionTests : ici, on prend le choix de secours
        when(modeleProposition.demander(any(), any(), any())).thenReturn(Optional.empty());
    }

    private ResultActions analyser() throws Exception {
        return mvc.perform(post("/api/chat/analyser/").contentType(MediaType.APPLICATION_JSON)
                .content("{\"conversationId\": \"%s\"}".formatted(conversationId)));
    }
}
