package net.ent.etnc.smartshop.models.ia;

import lombok.extern.slf4j.Slf4j;
import net.ent.etnc.smartshop.dtos.ConfigResumeDto;
import net.ent.etnc.smartshop.dtos.PropositionDto;
import net.ent.etnc.smartshop.dtos.assemblers.ConfigurationDtoAssembler;
import net.ent.etnc.smartshop.models.entities.Configuration;
import net.ent.etnc.smartshop.models.entities.references.UsagePrincipal;
import net.ent.etnc.smartshop.models.services.PrixService;
import net.ent.etnc.smartshop.models.services.ServiceCompatibilite;
import net.ent.etnc.smartshop.models.services.ServiceConfiguration;
import net.ent.etnc.smartshop.models.services.exception.ServiceException;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Propose de 1 à 3 configurations du catalogue à partir d'une conversation avec le chatbot.
 * <p>
 * Le modèle de chat choisit, mais c'est Java qui décide (garde-fou) : une configuration supprimée, incomplète
 * ou incompatible n'est jamais renvoyée, même si le modèle la demande.
 * <ol>
 *     <li>on prépare les configurations vendables ;</li>
 *     <li>le modèle en choisit, on garde seulement les ids qui existent dans cette liste ;</li>
 *     <li>aucun id valable : on le relance UNE fois en le lui disant (sauf si Ollama est en panne) ;</li>
 *     <li>toujours rien : on prend la configuration la plus proche de l'usage et du budget.</li>
 * </ol>
 * Rien n'est enregistré en base.
 */
@Slf4j
@Service
public class ServiceProposition {

    /** Nombre maximum de configurations proposées. */
    private static final int NB_PROPOSITIONS = 3;

    /** Nombre maximum de configurations montrées au modèle : au-delà, le prompt devient trop long. */
    private static final int NB_CANDIDATES = 10;

    /**
     * Mémoire des conversations, créée par Spring AI et partagée par tout le back : la route POST /api/chat y écrit, on y lit.
     */
    private final ChatMemory chatMemory;

    private final RechercheRag rechercheRag;
    private final ModeleProposition modele;
    private final ServiceConfiguration serviceConfiguration;
    private final ServiceCompatibilite serviceCompatibilite;
    private final PrixService prixService;
    private final ConfigurationDtoAssembler assembler;

    /** Pour lire le catalogue dans une transaction courte : elle est finie avant l'appel au modèle, qui peut être long. */
    private final TransactionTemplate transactionTemplate;

    public ServiceProposition(ChatMemory chatMemory, RechercheRag rechercheRag, ModeleProposition modele,
                              ServiceConfiguration serviceConfiguration, ServiceCompatibilite serviceCompatibilite,
                              PrixService prixService, ConfigurationDtoAssembler assembler,
                              PlatformTransactionManager transactionManager) {
        this.chatMemory = chatMemory;
        this.rechercheRag = rechercheRag;
        this.modele = modele;
        this.serviceConfiguration = serviceConfiguration;
        this.serviceCompatibilite = serviceCompatibilite;
        this.prixService = prixService;
        this.assembler = assembler;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setReadOnly(true);
    }

    /**
     * @param conversationId identifiant de la conversation
     * @return les configurations proposées et leur explication
     * @throws ServiceException si la conversation est inconnue ou si le client n'a encore rien écrit
     */
    public PropositionDto proposer(String conversationId) {
        return proposer(conversationId, true);
    }

    /**
     * @param relancer false pour {@link ServiceAnalyse}, qui a déjà appelé le modèle une fois : avec une relance, trois appels
     *                 de 2 minutes dépasseraient les 5 minutes de nginx (docker/nginx.conf), et le client aurait une erreur 504
     */
    PropositionDto proposer(String conversationId, boolean relancer) {
        String demande = demandeDuClient(conversationId);
        Map<Long, Candidate> vendables = lireVendables();
        if (vendables.isEmpty()) {
            return aucuneDisponible();
        }

        String catalogue = trierParPertinence(vendables, demande).stream()
                .limit(NB_CANDIDATES)
                .map(Candidate::ligne)
                .collect(Collectors.joining("\n"));
        String conversation = texteConversation(chatMemory.get(conversationId));

        Optional<PropositionIa> reponse = modele.demander(catalogue, conversation, "");
        List<Candidate> choisies = garderValables(reponse, vendables);
        // Réponse vide : Ollama est en panne ou trop lent, le relancer ferait seulement attendre le client deux fois
        if (choisies.isEmpty() && reponse.isPresent() && relancer) {
            log.info("Proposition : aucun id valable dans {}, deuxième essai", reponse.map(PropositionIa::configurationIds));
            Optional<PropositionIa> deuxieme = modele.demander(catalogue, conversation,
                    "ATTENTION : ta réponse précédente ne contenait aucun id du catalogue. Les seuls ids autorisés sont : "
                            + vendables.keySet());
            choisies = garderValables(deuxieme, vendables);
            // Pas de deuxième réponse : l'usage et le budget compris la première fois servent encore
            reponse = deuxieme.isPresent() ? deuxieme : reponse;
        }
        if (choisies.isEmpty()) {
            return plusProche(reponse, vendables.values());
        }
        return new PropositionDto(choisies.stream().map(Candidate::miniature).toList(), explication(reponse));
    }

    /** La configuration la plus proche, sans appeler le modèle : pour {@link ServiceAnalyse}, quand Ollama ne répond pas. */
    PropositionDto proposerSansModele() {
        Map<Long, Candidate> vendables = lireVendables();
        return vendables.isEmpty() ? aucuneDisponible() : plusProche(Optional.empty(), vendables.values());
    }

    private static PropositionDto aucuneDisponible() {
        return new PropositionDto(List.of(), "Aucune configuration n'est disponible pour le moment.");
    }

    // ---------------------------------------------------------------------------------------------
    // Catalogue
    // ---------------------------------------------------------------------------------------------

    /**
     * Une configuration vendable, avec tout ce qu'il faut pour la suite : plus besoin de la base après.
     *
     * @param miniature ce que le front affiche
     * @param prix      prix payé aujourd'hui, promotion comprise
     * @param ligne     texte envoyé au modèle
     */
    private record Candidate(ConfigResumeDto miniature, BigDecimal prix, String ligne) {

        UsagePrincipal usage() {
            return miniature.getUsagePrincipal();
        }
    }

    /**
     * Garde-fou : seules les configurations ni supprimées, ni incomplètes, et qui respectent R1 à R8.
     * Les prix sont lus en base, et non dans le RAG, rempli une seule fois au démarrage.
     */
    private Map<Long, Candidate> lireVendables() {
        return transactionTemplate.execute(statut ->
                serviceConfiguration.rechercher(null, null, PageRequest.of(0, 1000)).stream()
                        .filter(c -> !prixService.estIncomplete(c))
                        .filter(c -> serviceCompatibilite.verifier(c).isEmpty())
                        .map(c -> new Candidate(assembler.toResume(c), prixService.prixActuel(c), ligne(c)))
                        .collect(Collectors.toMap(c -> c.miniature().getId(), c -> c, (a, b) -> a, LinkedHashMap::new)));
    }

    /** Une ligne courte par configuration : le modèle n'a pas besoin de toutes les caractéristiques pour choisir. */
    private String ligne(Configuration c) {
        return "%d | %s | %s | %s € | %s, %s, %d Go de RAM, %s de %d Go, boîtier %s. %s".formatted(
                c.getId(), c.getNom(), c.getUsagePrincipal().getLibelle(), prixService.prixActuel(c).toPlainString(),
                c.getProcesseur().getNom(),
                c.getCarteGraphique() == null ? "graphique intégré" : c.getCarteGraphique().getNom(),
                c.getMemoire().getCapaciteTotaleGo(),
                c.getStockage().getTypeStockage().getLibelle(), c.getStockage().getCapaciteGo(),
                c.getBoitier().getFormatMax().getLibelle(),
                c.getDescription() == null ? "" : c.getDescription());
    }

    /**
     * Les configurations trouvées par le RAG d'abord, puis les autres : si le RAG ne trouve rien
     * (Ollama arrêté au démarrage, par exemple), le modèle a quand même un catalogue.
     */
    private List<Candidate> trierParPertinence(Map<Long, Candidate> vendables, String demande) {
        Set<Candidate> triees = new LinkedHashSet<>();
        rechercheRag.chercher(demande).stream()
                .map(d -> d.getMetadata().get("idConfiguration"))
                .filter(Number.class::isInstance)
                .map(id -> vendables.get(((Number) id).longValue()))
                .filter(Objects::nonNull)
                .forEach(triees::add);
        triees.addAll(vendables.values());
        return List.copyOf(triees);
    }

    // ---------------------------------------------------------------------------------------------
    // Conversation
    // ---------------------------------------------------------------------------------------------

    /**
     * Seulement les messages du client : c'est son besoin qu'on cherche dans le RAG.
     *
     * @throws ServiceException si la conversation est inconnue ou si le client n'a encore rien écrit
     */
    String demandeDuClient(String conversationId) {
        String demande = chatMemory.get(conversationId).stream()
                .filter(m -> m.getMessageType() == MessageType.USER)
                .map(Message::getText)
                .collect(Collectors.joining("\n"));
        if (demande.isBlank()) {
            throw new ServiceException("Conversation vide ou inconnue : décrivez d'abord votre besoin au chatbot");
        }
        return demande;
    }

    /** Messages du client et du bot, sans les consignes (prompt système). */
    private static String texteConversation(List<Message> messages) {
        return messages.stream()
                .filter(m -> m.getMessageType() == MessageType.USER || m.getMessageType() == MessageType.ASSISTANT)
                .map(m -> (m.getMessageType() == MessageType.USER ? "Client : " : "Conseiller : ") + m.getText())
                .collect(Collectors.joining("\n"));
    }

    // ---------------------------------------------------------------------------------------------
    // Garde-fou
    // ---------------------------------------------------------------------------------------------

    /** Garde les ids qui existent parmi les configurations vendables, sans doublon, 3 au maximum. */
    private static List<Candidate> garderValables(Optional<PropositionIa> reponse, Map<Long, Candidate> vendables) {
        return reponse.map(PropositionIa::configurationIds).orElse(List.of()).stream()
                .filter(Objects::nonNull)
                .distinct()
                .map(vendables::get)
                .filter(Objects::nonNull)
                .limit(NB_PROPOSITIONS)
                .toList();
    }

    private static String explication(Optional<PropositionIa> reponse) {
        return reponse.map(PropositionIa::explication)
                .filter(texte -> !texte.isBlank())
                .orElse("Voici ce que nous vous conseillons dans notre catalogue.");
    }

    /**
     * Sans choix valable du modèle : même usage et prix dans le budget (la plus chère, donc la plus proche du budget),
     * sinon la moins chère au-dessus. Sans budget connu : la mieux notée. Sans usage connu : tout le catalogue.
     */
    private static PropositionDto plusProche(Optional<PropositionIa> reponse, Collection<Candidate> vendables) {
        UsagePrincipal usage = reponse.map(PropositionIa::usage).orElse(null);
        BigDecimal budget = reponse.map(PropositionIa::budgetMax).filter(b -> b > 0).map(BigDecimal::valueOf).orElse(null);

        List<Candidate> memeUsage = vendables.stream().filter(c -> c.usage() == usage).toList();
        Collection<Candidate> possibles = memeUsage.isEmpty() ? vendables : memeUsage;
        Comparator<Candidate> parPrix = Comparator.comparing(Candidate::prix);

        Candidate choisie;
        String raison;
        if (budget == null) {
            choisie = possibles.stream()
                    .max(Comparator.comparing(c -> c.miniature().getNote(), Comparator.nullsFirst(Comparator.naturalOrder())))
                    .orElseThrow();
            raison = "c'est la mieux notée" + (memeUsage.isEmpty() ? " de notre catalogue." : " pour cet usage.");
        } else {
            Optional<Candidate> dansLeBudget = possibles.stream().filter(c -> c.prix().compareTo(budget) <= 0).max(parPrix);
            choisie = dansLeBudget.orElseGet(() -> possibles.stream().min(parPrix).orElseThrow());
            raison = dansLeBudget.isPresent()
                    ? "elle respecte votre budget de " + budget + " €."
                    : "elle dépasse votre budget de " + budget + " €, mais c'est la moins chère"
                    + (memeUsage.isEmpty() ? " de notre catalogue." : " pour cet usage.");
        }
        return new PropositionDto(List.of(choisie.miniature()),
                "Nous n'avons pas trouvé de choix exact pour votre demande. La configuration la plus proche est « "
                        + choisie.miniature().getNom() + " » : " + raison);
    }
}
