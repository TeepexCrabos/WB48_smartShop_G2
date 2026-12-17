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

        // 3. Ajout du message client dans la mémoire commune.
        chatMemory.add(conversationId, new UserMessage(demande.getMessage()));

        // 4. Récupération de l'historique, message courant compris.
        List<Message> historique = chatMemory.get(conversationId);

        // 5. Préparation de la réponse progressive.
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
                // La réponse n'est mémorisée que si le flux se termine normalement.
                chatMemory.add(conversationId,
                    new AssistantMessage(reponseComplete.toString()));

                log.info("Chat terminé : conversation={}, mode={}, caractères={}",
                    conversationId,
                    demande.getMode(),
                    reponseComplete.length());
            });
    }
}
