package net.ent.etnc.smartshop.models.ia;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.document.Document;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Gère les conversations du chatbot Smart Shop.
 *
 * Les modes GUIDE et LIBRE utilisent la même mémoire et le même RAG.
 * Seul le prompt système change selon le mode choisi.
 */
@Slf4j
@Service
public class ServiceChat {

    private static final int LONGUEUR_MAX = 300;

    /**
     * Repères écrits par le modèle à la fin de sa réponse (prompts guide.st et libre.st). Le front les enlève du texte affiché,
     * puis appelle /api/chat/proposer/ ([RECHERCHE]) ou /api/chat/analyser/ ([ANALYSE]).
     */
    private static final String REPERES = "\\s*\\[(RECHERCHE|ANALYSE)]";

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;
    private final RechercheRag rechercheRag;
    private final Resource promptGuide;
    private final Resource promptLibre;

    public ServiceChat(
        ChatClient.Builder builder,
        ChatMemory chatMemory,
        RechercheRag rechercheRag,
        @Value("classpath:prompts/guide.st") Resource promptGuide,
        @Value("classpath:prompts/libre.st") Resource promptLibre) {

        this.chatClient = builder.build();
        this.chatMemory = chatMemory;
        this.rechercheRag = rechercheRag;
        this.promptGuide = promptGuide;
        this.promptLibre = promptLibre;
    }

    /**
     * Envoie un message au chatbot et renvoie sa réponse progressivement.
     *
     * @param demande identifiant, mode et message du client
     * @return flux des fragments de réponse générés par Ollama
     */
    public Flux<String> discuter(DemandeChatDto demande) {

        String conversationId = demande.getConversationId();

        // 1. Récupération du contexte documentaire commun aux deux modes.
        String contexteRecherche = rechercheRag.chercher(demande.getMessage())
            .stream()
            .map(Document::getText)
            .collect(Collectors.joining("\n\n"));

        final String contexte = contexteRecherche.isBlank()
            ? "Aucun extrait documentaire pertinent n'a été trouvé."
            : contexteRecherche;

        // 2. Sélection du prompt système.
        Resource prompt = demande.getMode() == ModeChat.GUIDE
            ? promptGuide
            : promptLibre;

        // 3. Historique de la mémoire commune, suivi du message courant.
        // Ce message n'est pas encore mémorisé : si Ollama tombe en panne, il resterait sans réponse dans la conversation.
        UserMessage messageClient = new UserMessage(demande.getMessage());
        List<Message> historique = new ArrayList<>(chatMemory.get(conversationId));
        historique.add(messageClient);

        // 4. Préparation de la réponse progressive.
        StringBuilder reponseComplete = new StringBuilder();

        return chatClient.prompt()
            .system(system -> system.text(prompt)
                .param("contexte", contexte))
            .messages(historique.toArray(Message[]::new))
            .options(OllamaChatOptions.builder()
                .disableThinking()
                .numPredict(LONGUEUR_MAX)
                .temperature(0.2))
            .stream()
            .content()
            .doOnNext(reponseComplete::append)
            .doOnComplete(() -> {
                // La question et la réponse sont mémorisées ensemble, seulement si le flux se termine normalement.
                // Les repères ne servent qu'au front : on ne les garde pas.
                String reponse = reponseComplete.toString().replaceAll(REPERES, "");
                chatMemory.add(conversationId, List.of(messageClient, new AssistantMessage(reponse)));

                log.info("Chat terminé : conversation={}, mode={}, caractères={}",
                    conversationId,
                    demande.getMode(),
                    reponseComplete.length());
            });
    }
}
