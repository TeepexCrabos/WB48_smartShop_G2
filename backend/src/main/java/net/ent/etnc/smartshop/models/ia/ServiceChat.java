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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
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
     * Nombre de messages du client utilisés pour la recherche dans le RAG : le message courant et les 2 précédents.
     * En mode guidé, une réponse seule (« 1440p », « 1 500 € ») ne dit pas de quoi on parle :
     * avec les messages d'avant, la recherche retrouve les configurations et les règles utiles.
     */
    private static final int MESSAGES_POUR_RAG = 3;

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

    /**
     * Modes utilisés pour chaque échange, dans l'ordre chronologique.
     * Un mode correspond à une paire de messages utilisateur/assistant.
     */
    private final ConcurrentMap<String, List<ModeChat>> modesConversations = new ConcurrentHashMap<>();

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

        // Historique de la mémoire commune aux deux modes (lu une seule fois : il sert au RAG et au prompt).
        List<Message> memoire = chatMemory.get(conversationId);

        // 1. Récupération du contexte documentaire commun aux deux modes, à partir des derniers messages du client.
        String contexteRecherche = rechercheRag.chercher(questionPourRag(memoire, demande.getMessage()))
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
        List<Message> historique = new ArrayList<>(memoire);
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

                modesConversations.compute(conversationId, (id, modes) -> {
                    List<ModeChat> nouveauxModes = modes == null
                        ? new ArrayList<>()
                        : new ArrayList<>(modes);

                    nouveauxModes.add(demande.getMode());

                    // On aligne les modes sur les messages encore présents en mémoire.
                    int nombreEchanges = chatMemory.get(conversationId).size() / 2;

                    while (nouveauxModes.size() > nombreEchanges) {
                        nouveauxModes.remove(0);
                    }

                    return nouveauxModes;
                });

                log.info("Chat terminé : conversation={}, mode={}, caractères={}",
                    conversationId,
                    demande.getMode(),
                    reponseComplete.length());
            });
    }

    /**
     * Texte envoyé au RAG : les derniers messages du client, du plus ancien au plus récent, un par ligne.
     * Les réponses du modèle ne sont pas prises : elles répètent les questions du questionnaire,
     * et la recherche ramènerait toujours les mêmes morceaux.
     *
     * @param memoire messages déjà mémorisés pour la conversation
     * @param message message que le client vient d'envoyer
     * @return question à donner à {@link RechercheRag#chercher(String)}
     */
    static String questionPourRag(List<Message> memoire, String message) {
        List<String> messagesClient = new ArrayList<>();
        for (Message m : memoire) {
            if (m instanceof UserMessage) {
                messagesClient.add(m.getText());
            }
        }
        messagesClient.add(message);

        int debut = Math.max(0, messagesClient.size() - MESSAGES_POUR_RAG);
        return String.join("\n", messagesClient.subList(debut, messagesClient.size()));
    }

    /**
     * Récupère l'historique d'une conversation.
     *
     * Seuls les messages utilisateur et assistant sont exposés.
     * Les prompts système et les documents RAG ne sont pas inclus.
     *
     * @param conversationId identifiant de la conversation
     * @return historique chronologique de la conversation
     */
    public List<MessageHistoriqueDto> historique(String conversationId) {

        List<Message> messages = chatMemory.get(conversationId);

        if (messages.isEmpty()) {
            return List.of();
        }

        List<ModeChat> modes = modesConversations.getOrDefault(
            conversationId,
            List.of()
        );

        List<MessageHistoriqueDto> historique = new ArrayList<>();

        for (int i = 0; i < messages.size(); i++) {
            Message message = messages.get(i);

            String role;
            if (message instanceof UserMessage) {
                role = "utilisateur";
            } else if (message instanceof AssistantMessage) {
                role = "assistant";
            } else {
                continue;
            }

            int indexMode = i / 2;
            ModeChat mode = indexMode < modes.size()
                ? modes.get(indexMode)
                : null;

            historique.add(new MessageHistoriqueDto(
                role,
                message.getText(),
                mode
            ));
        }

        return historique;
    }

    /**
     * Supprime l'historique et les métadonnées d'une conversation.
     *
     * @param conversationId identifiant de la conversation
     */
    public void supprimerConversation(String conversationId) {
        chatMemory.clear(conversationId);
        modesConversations.remove(conversationId);
    }
}
