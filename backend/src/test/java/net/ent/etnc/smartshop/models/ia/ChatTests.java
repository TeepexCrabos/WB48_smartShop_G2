package net.ent.etnc.smartshop.models.ia;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import reactor.core.publisher.Flux;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * POST /api/chat/ sans Ollama : le modèle est remplacé par un faux, qui répond ce que le test lui dit.
 */
@SpringBootTest
class ChatTests {

    @Autowired
    private WebApplicationContext contexte;

    @Autowired
    private ChatMemory chatMemory;

    @Autowired
    private ServiceChat serviceChat;

    @MockitoBean
    private ChatModel chatModel;

    @MockitoBean
    private RechercheRag rechercheRag;

    private MockMvc mvc;
    private String conversationId;

    @BeforeEach
    void preparer() {
        mvc = MockMvcBuilders.webAppContextSetup(contexte)
                .addFilters(contexte.getBean("springSecurityFilterChain", Filter.class)).build();
        conversationId = UUID.randomUUID().toString();
        when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
    }

    @Test
    void reponseAuFilDeLEauSansJeton() throws Exception {
        modeleRepond("Bonjour", " à vous");

        MvcResult resultat = envoyer(conversationId, "Bonjour").andExpect(request().asyncStarted()).andReturn();
        String flux = mvc.perform(asyncDispatch(resultat)).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        // Spring ajoute un espace après « data: ». Le deuxième vient du modèle : le front doit le garder, sinon les mots sont collés
        assertThat(flux).contains("data: Bonjour\n").contains("data:  à vous\n");
    }

    @Test
    void textesObligatoiresEtLimites() throws Exception {
        envoyer(conversationId, "").andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Le message est obligatoire")));
        envoyer(conversationId, "a".repeat(2001)).andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Le message ne doit pas dépasser 2 000 caractères")));
        envoyer("a".repeat(101), "Bonjour").andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("L'identifiant de conversation est trop long")));
        verify(chatModel, never()).stream(any(Prompt.class));
    }

    /** Le client change de mode : le modèle reçoit quand même le début de la conversation, avec l'autre prompt. */
    @Test
    void memoireCommuneAuxDeuxModes() {
        modeleRepond("Quel est ton budget ?");
        discuter(ModeChat.GUIDE, "Un PC pour jouer");
        discuter(ModeChat.LIBRE, "1 500 euros");

        ArgumentCaptor<Prompt> prompts = ArgumentCaptor.forClass(Prompt.class);
        verify(chatModel, times(2)).stream(prompts.capture());
        List<Message> deuxieme = prompts.getAllValues().get(1).getInstructions();
        assertThat(deuxieme).filteredOn(m -> m.getMessageType() != MessageType.SYSTEM).extracting(Message::getText)
                .containsExactly("Un PC pour jouer", "Quel est ton budget ?", "1 500 euros");
        assertThat(prompts.getAllValues().get(0).getSystemMessage().getText()).contains("en mode guidé");
        assertThat(prompts.getAllValues().get(1).getSystemMessage().getText()).contains("décrit librement");
    }

    /** En mode guidé, une réponse courte ne suffit pas au RAG : il reçoit aussi les 2 messages précédents du client. */
    @Test
    void ragChercheAvecLesDerniersMessagesDuClient() {
        modeleRepond("Question suivante ?");
        discuter(ModeChat.GUIDE, "Un PC pour jouer");
        discuter(ModeChat.GUIDE, "1440p, 144 Hz");
        discuter(ModeChat.GUIDE, "1 500 euros");
        discuter(ModeChat.GUIDE, "Peu importe");

        ArgumentCaptor<String> questions = ArgumentCaptor.forClass(String.class);
        verify(rechercheRag, times(4)).chercher(questions.capture());
        assertThat(questions.getAllValues()).containsExactly(
                "Un PC pour jouer",
                "Un PC pour jouer\n1440p, 144 Hz",
                "Un PC pour jouer\n1440p, 144 Hz\n1 500 euros",
                "1440p, 144 Hz\n1 500 euros\nPeu importe");
    }

    /** Le front reçoit le repère, mais la mémoire ne le garde pas. */
    @Test
    void repereEnvoyeAuFrontMaisPasMemorise() {
        modeleRepond("Je cherche dans le catalogue.", "\n[RECH", "ERCHE]");

        assertThat(String.join("", discuter(ModeChat.GUIDE, "Non, aucune"))).endsWith("[RECHERCHE]");
        assertThat(chatMemory.get(conversationId)).extracting(Message::getText)
                .containsExactly("Non, aucune", "Je cherche dans le catalogue.");
    }

    @Test
    void panneDOllamaNeLaissePasDeQuestionSansReponse() {
        when(chatModel.stream(any(Prompt.class)))
                .thenReturn(Flux.concat(Flux.just(morceau("Bon")), Flux.error(new IllegalStateException("Ollama arrêté"))));

        assertThatThrownBy(() -> discuter(ModeChat.LIBRE, "Bonjour")).hasMessageContaining("Ollama arrêté");
        assertThat(chatMemory.get(conversationId)).isEmpty();
    }


    @Test
    void historiqueRetourneLesMessagesDansOrdreChronologique() throws Exception {
        when(chatModel.stream(any(Prompt.class)))
            .thenReturn(Flux.just(morceau("Réponse guide")))
            .thenReturn(Flux.just(morceau("Réponse libre")));

        discuter(ModeChat.GUIDE, "Question guide");
        discuter(ModeChat.LIBRE, "Question libre");

        mvc.perform(get("/api/chat/{id}/historique", conversationId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(4)))
            .andExpect(jsonPath("$[0].role").value("utilisateur"))
            .andExpect(jsonPath("$[0].texte").value("Question guide"))
            .andExpect(jsonPath("$[0].mode").value("GUIDE"))
            .andExpect(jsonPath("$[1].role").value("assistant"))
            .andExpect(jsonPath("$[1].texte").value("Réponse guide"))
            .andExpect(jsonPath("$[1].mode").value("GUIDE"))
            .andExpect(jsonPath("$[2].role").value("utilisateur"))
            .andExpect(jsonPath("$[2].texte").value("Question libre"))
            .andExpect(jsonPath("$[2].mode").value("LIBRE"))
            .andExpect(jsonPath("$[3].role").value("assistant"))
            .andExpect(jsonPath("$[3].texte").value("Réponse libre"))
            .andExpect(jsonPath("$[3].mode").value("LIBRE"));
    }

    @Test
    void historiqueConversationInconnueEstVide() throws Exception {
        String identifiantInconnu = UUID.randomUUID().toString();

        mvc.perform(get("/api/chat/{id}/historique/", identifiantInconnu))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void suppressionEffaceHistoriqueEtModes() throws Exception {
        modeleRepond("Réponse de test");
        discuter(ModeChat.GUIDE, "Question à supprimer");

        assertThat(chatMemory.get(conversationId)).hasSize(2);

        mvc.perform(delete("/api/chat/{id}/", conversationId))
            .andExpect(status().isNoContent());

        assertThat(chatMemory.get(conversationId)).isEmpty();

        mvc.perform(get("/api/chat/{id}/historique", conversationId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void historiqueConserveLeModeDeChaqueEchange() throws Exception {
        modeleRepond("Réponse 1", "Réponse 2");

        discuter(ModeChat.GUIDE, "Premier échange");
        discuter(ModeChat.LIBRE, "Deuxième échange");

        List<MessageHistoriqueDto> historique =
            serviceChat.historique(conversationId);

        assertThat(historique).hasSize(4);

        assertThat(historique)
            .extracting(MessageHistoriqueDto::mode)
            .containsExactly(
                ModeChat.GUIDE,
                ModeChat.GUIDE,
                ModeChat.LIBRE,
                ModeChat.LIBRE
            );
    }

    /**
     * 11 échanges : la mémoire (20 messages) oublie le premier, et les modes doivent suivre.
     * Un seul échange oublié, exprès : avec deux, GUIDE et LIBRE retomberaient au même endroit et une erreur ne se verrait pas.
     */
    @Test
    void historiqueGardeLesBonsModesQuandLaMemoireDeborde() {
        modeleRepond("Réponse");
        for (int i = 0; i < 11; i++) {
            discuter(i % 2 == 0 ? ModeChat.GUIDE : ModeChat.LIBRE, "Q" + i);
        }

        List<MessageHistoriqueDto> questions = serviceChat.historique(conversationId).stream()
                .filter(m -> m.role().equals("utilisateur")).toList();
        assertThat(questions).hasSize(10);
        for (int i = 0; i < 10; i++) {
            assertThat(questions.get(i).texte()).isEqualTo("Q" + (i + 1));
            assertThat(questions.get(i).mode()).isEqualTo((i + 1) % 2 == 0 ? ModeChat.GUIDE : ModeChat.LIBRE);
        }
    }

    private void modeleRepond(String... morceaux) {
        when(chatModel.stream(any(Prompt.class))).thenReturn(Flux.fromArray(morceaux).map(ChatTests::morceau));
    }

    private static ChatResponse morceau(String texte) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(texte))));
    }

    private List<String> discuter(ModeChat mode, String message) {
        return serviceChat.discuter(new DemandeChatDto(conversationId, mode, message)).collectList().block();
    }

    private ResultActions envoyer(String id, String message) throws Exception {
        return mvc.perform(post("/api/chat/").contentType(MediaType.APPLICATION_JSON)
                .content("{\"conversationId\": \"" + id + "\", \"mode\": \"LIBRE\", \"message\": \"" + message + "\"}"));
    }
}
