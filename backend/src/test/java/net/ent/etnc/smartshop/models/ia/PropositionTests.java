package net.ent.etnc.smartshop.models.ia;

import jakarta.persistence.EntityManager;
import jakarta.servlet.Filter;
import net.ent.etnc.smartshop.models.entities.CarteMere;
import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.entities.references.UsagePrincipal;
import net.ent.etnc.smartshop.models.services.PrixService;
import net.ent.etnc.smartshop.models.services.ServiceConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Garde-fou de POST /api/chat/proposer/, sans Ollama : le modèle est remplacé par un faux, à qui on fait répondre
 * ce qu'on veut, y compris des bêtises. Catalogue de InitData, sur la vraie base PostgreSQL.
 * Le vrai modèle est testé dans {@link PropositionOllamaTest}.
 */
@SpringBootTest
@Transactional
class PropositionTests {

    private static final Long ID_INCONNU = 999_999_999L;

    @Autowired
    private WebApplicationContext contexte;

    @Autowired
    private EntityManager em;

    @Autowired
    private ChatMemory chatMemory;

    @Autowired
    private ServiceConfiguration serviceConfiguration;

    @Autowired
    private PrixService prixService;

    @MockitoBean
    private ModeleProposition modele;

    @MockitoBean
    private RechercheRag rechercheRag;

    private MockMvc mvc;
    private String conversationId;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte)
                .addFilters(contexte.getBean("springSecurityFilterChain", Filter.class)).build();
        conversationId = UUID.randomUUID().toString();
        chatMemory.add(conversationId, List.of(
                new SystemMessage("consigne secrète"),
                new UserMessage("Je veux jouer en 1440p"),
                new AssistantMessage("Quel budget ?"),
                new UserMessage("1 500 €")));
    }

    @Test
    void choixValableRenvoyeSansJeton() throws Exception {
        Long id = config("Gamer 1440p").getId();
        // id en double et id inventé : écartés, sans relancer le modèle puisqu'il en reste un bon
        repond(new PropositionIa(List.of(ID_INCONNU, id, id), UsagePrincipal.JEU, 1500, "Parfait en 1440p."));

        proposer().andExpect(status().isOk())
                .andExpect(jsonPath("$.configurations", hasSize(1)))
                .andExpect(jsonPath("$.configurations[0].nom").value("Gamer 1440p"))
                .andExpect(jsonPath("$.configurations[0].prixTotal").isNumber())
                .andExpect(jsonPath("$.configurations[0].incomplete").value(false))
                .andExpect(jsonPath("$.explication").value("Parfait en 1440p."));
        verify(modele, times(1)).demander(any(), any(), any());
    }

    @Test
    void troisConfigurationsAuMaximum() throws Exception {
        List<Long> tous = serviceConfiguration.rechercher(null, null, PageRequest.of(0, 5)).map(Configuration::getId).toList();
        repond(new PropositionIa(tous, UsagePrincipal.JEU, 1500, "Voici."));

        proposer().andExpect(jsonPath("$.configurations", hasSize(3)));
    }

    @Test
    void leModeleRecoitLaConversationEtLeCatalogueMaisPasLesConsignes() throws Exception {
        repond(new PropositionIa(List.of(config("Gamer 1440p").getId()), UsagePrincipal.JEU, 1500, "Voici."));
        proposer();

        ArgumentCaptor<String> catalogue = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> conversation = ArgumentCaptor.forClass(String.class);
        verify(modele).demander(catalogue.capture(), conversation.capture(), eq(""));
        assertThat(catalogue.getValue()).contains(config("Gamer 1440p").getId() + " | Gamer 1440p | Jeu | ");
        assertThat(conversation.getValue())
                .isEqualTo("Client : Je veux jouer en 1440p\nConseiller : Quel budget ?\nClient : 1 500 €");
    }

    @Test
    void aucunIdValableRelanceUneFois() throws Exception {
        when(modele.demander(any(), any(), any()))
                .thenReturn(Optional.of(new PropositionIa(List.of(ID_INCONNU), UsagePrincipal.JEU, 1500, "Inventé")))
                .thenReturn(Optional.of(new PropositionIa(List.of(config("Gamer 1080p").getId()), UsagePrincipal.JEU, 1500, "Corrigé")));

        proposer().andExpect(jsonPath("$.configurations[0].nom").value("Gamer 1080p"))
                .andExpect(jsonPath("$.explication").value("Corrigé"));
        verify(modele).demander(any(), any(), contains("aucun id du catalogue"));
    }

    @Test
    void deuxEchecsPrendLaPlusProcheDansLeBudget() throws Exception {
        repond(new PropositionIa(List.of(ID_INCONNU), UsagePrincipal.JEU, 1500, "Inventé"));

        proposer().andExpect(status().isOk())
                .andExpect(jsonPath("$.configurations", hasSize(1)))
                .andExpect(jsonPath("$.configurations[0].nom").value("Gamer 1440p"))
                .andExpect(jsonPath("$.explication", containsString("la plus proche")))
                .andExpect(jsonPath("$.explication", containsString("respecte votre budget de 1500 €")));
        verify(modele, times(2)).demander(any(), any(), any());
    }

    @Test
    void budgetTropPetitPrendLaMoinsChereAuDessus() throws Exception {
        repond(new PropositionIa(List.of(), UsagePrincipal.JEU, 300, ""));

        proposer().andExpect(jsonPath("$.configurations[0].nom").value("Gamer 1080p"))
                .andExpect(jsonPath("$.explication", containsString("dépasse votre budget")));
    }

    @Test
    void ollamaEnPanneRepondQuandMemeSansRelancer() throws Exception {
        when(modele.demander(any(), any(), any())).thenReturn(Optional.empty());

        proposer().andExpect(status().isOk())
                .andExpect(jsonPath("$.configurations", hasSize(1)))
                .andExpect(jsonPath("$.explication", containsString("la mieux notée")));
        verify(modele, times(1)).demander(any(), any(), any());
    }

    @Test
    void configurationSupprimeeIncompleteOuIncompatibleJamaisRenvoyee() throws Exception {
        Configuration supprimee = config("Gamer 1440p");
        Configuration incomplete = config("Gamer 4K Ultime");
        Configuration incompatible = config("Gamer 1080p");
        supprimee.setSupprime(true);
        incomplete.getCarteGraphique().setSupprime(true);
        // R1 : carte mère d'un autre socket que le processeur
        CarteMere autreSocket = serviceConfiguration.rechercher(null, null, PageRequest.of(0, 100)).stream()
                .map(Configuration::getCarteMere)
                .filter(cm -> !cm.getSocket().equals(incompatible.getProcesseur().getSocket()))
                .findFirst().orElseThrow();
        incompatible.setCarteMere(autreSocket);
        em.flush();
        List<Long> interdits = List.of(supprimee.getId(), incomplete.getId(), incompatible.getId());
        repond(new PropositionIa(interdits, UsagePrincipal.JEU, 5000, "Interdit"));

        String reponse = proposer().andExpect(status().isOk())
                .andExpect(jsonPath("$.configurations", hasSize(1)))
                .andReturn().getResponse().getContentAsString();
        assertThat(reponse).doesNotContain("\"Gamer 1440p\"", "\"Gamer 4K Ultime\"", "\"Gamer 1080p\"", "Interdit");
    }

    @Test
    void conversationInconnueOuIdManquantRefuse400() throws Exception {
        conversationId = "jamais-vue";
        proposer().andExpect(status().isBadRequest()).andExpect(content().string(containsString("Conversation vide ou inconnue")));
        conversationId = "";
        proposer().andExpect(status().isBadRequest()).andExpect(content().string("Le conversationId est obligatoire"));
        verifyNoInteractions(modele);
    }

    // ---------------------------------------------------------------------------------------------

    private void repond(PropositionIa reponse) {
        when(modele.demander(any(), any(), any())).thenReturn(Optional.of(reponse));
    }

    private ResultActions proposer() throws Exception {
        return mvc.perform(post("/api/chat/proposer/").contentType(MediaType.APPLICATION_JSON)
                .content("{\"conversationId\": \"%s\"}".formatted(conversationId)));
    }

    private Configuration config(String nom) {
        return serviceConfiguration.rechercher(null, null, PageRequest.of(0, 100)).stream()
                .filter(c -> c.getNom().equals(nom)).findFirst().orElseThrow();
    }
}
