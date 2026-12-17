package net.ent.etnc.smartshop.models.ia;

import lombok.extern.slf4j.Slf4j;
import net.ent.etnc.smartshop.models.entities.*;
import net.ent.etnc.smartshop.models.entities.references.TypeRefroidissement;
import net.ent.etnc.smartshop.models.services.PrixService;
import net.ent.etnc.smartshop.models.services.ServiceConfiguration;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Chargement du RAG au démarrage du back (carte Trello « RAG »).
 * <p>
 * RAG veut dire « Retrieval-Augmented Generation » : génération augmentée par la recherche.
 * Le modèle de chat (gemma3:4b) ne connaît ni nos règles ni notre catalogue. Plutôt que de tout lui envoyer
 * à chaque question (trop long), on découpe nos textes en petits morceaux, on calcule le vecteur de chacun,
 * et le chatbot n'envoie au modèle que les quelques morceaux proches de la question (voir {@link RechercheRag}).
 * <p>
 * Ce que cette classe range dans la base de vecteurs :
 * <ol>
 *     <li>un morceau par section « ## » du fichier donnees/regles-compatibilite.md (règles R1 à R8 et conseils) ;
 *     l'en-tête du fichier (titre « # » et commentaire de rédaction) n'est pas gardé ;</li>
 *     <li>un morceau par configuration du catalogue : son nom, son usage, son prix et ses 8 pièces, écrits en phrases.</li>
 * </ol>
 * Chaque morceau garde des métadonnées (source, titre, id de la configuration) : elles ne servent pas à la
 * recherche, mais le chatbot peut s'en servir, par exemple pour faire un lien vers la fiche d'une configuration.
 * <p>
 * Quand : à l'événement {@link ApplicationReadyEvent}, envoyé par Spring Boot une fois tous les
 * CommandLineRunner terminés. Le catalogue de InitData est donc déjà en base.
 * <p>
 * Limite connue : la base de vecteurs est remplie une seule fois. Si l'administrateur change un prix ou une
 * configuration, le RAG ne le saura qu'au prochain démarrage du back.
 */
@Slf4j
@Component
public class ChargementRag {

    /** Valeur de la métadonnée « source » pour un morceau du fichier de règles. */
    public static final String SOURCE_REGLES = "regles";

    /** Valeur de la métadonnée « source » pour une configuration du catalogue. */
    public static final String SOURCE_CATALOGUE = "catalogue";

    /** Dates en français, ex. 07/01/2027. */
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Base de vecteurs à remplir (bean de {@link RagConfig}). */
    private final VectorStore vectorStore;

    /** Configurations du catalogue. */
    private final ServiceConfiguration serviceConfiguration;

    /** Prix calculés des configurations (jamais stockés). */
    private final PrixService prixService;

    /** Pour lire les configurations et leurs pièces dans une seule transaction, en lecture seule. */
    private final TransactionTemplate transactionTemplate;

    /** Fichier des règles de compatibilité, copié dans le .jar par le pom.xml. */
    private final Resource fichierRegles;

    /** Interrupteur : false pour ne pas charger le RAG (tests, PC sans Ollama). */
    private final boolean actif;

    /**
     * Spring fournit les beans et remplit les paramètres @Value avec les valeurs d'application.yaml.
     */
    public ChargementRag(VectorStore vectorStore,
                         ServiceConfiguration serviceConfiguration,
                         PrixService prixService,
                         PlatformTransactionManager transactionManager,
                         @Value("${app.ia.rag.fichier-regles}") Resource fichierRegles,
                         @Value("${app.ia.rag.actif}") boolean actif) {
        this.vectorStore = vectorStore;
        this.serviceConfiguration = serviceConfiguration;
        this.prixService = prixService;
        // Un TransactionTemplate à nous : le régler en lecture seule ne change pas celui des autres classes
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setReadOnly(true);
        this.fichierRegles = fichierRegles;
        this.actif = actif;
    }

    /**
     * Appelée par Spring quand l'application est prête : prépare les morceaux et les range dans la base de vecteurs.
     * <p>
     * Une panne d'Ollama ne doit pas empêcher la boutique de démarrer : on écrit un avertissement et on continue.
     * Le chatbot répondra alors sans nos règles ni notre catalogue. En revanche, un fichier de règles absent
     * est une erreur de construction du projet : elle remonte telle quelle.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void charger() throws IOException {
        if (!actif) {
            log.info("RAG : chargement désactivé (app.ia.rag.actif = false)");
            return;
        }
        List<Document> morceaux = new ArrayList<>(decouperRegles(fichierRegles.getContentAsString(StandardCharsets.UTF_8)));
        morceaux.addAll(documentsCatalogue());

        long debut = System.currentTimeMillis();
        try {
            // Ici, Spring AI demande à Ollama le vecteur de chaque morceau (un appel par morceau)
            vectorStore.add(morceaux);
            log.info("RAG : {} morceaux chargés en {} ms", morceaux.size(), System.currentTimeMillis() - debut);
        } catch (RuntimeException e) {
            log.warn("RAG : chargement impossible, le chatbot répondra sans les règles ni le catalogue. Ollama est-il lancé ? ({})",
                    e.getMessage());
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Règles de compatibilité
    // ---------------------------------------------------------------------------------------------

    /**
     * Découpe le fichier de règles en un morceau par titre de niveau 2 (ligne qui commence par « ## »).
     * Tout ce qui est avant le premier « ## » (titre « # » et commentaire HTML de rédaction) est ignoré.
     * Le titre de la section est gardé en tête du morceau : il aide la recherche (« R7 – L'alimentation… »).
     *
     * @param markdown contenu du fichier
     * @return un document par section, dans l'ordre du fichier
     */
    static List<Document> decouperRegles(String markdown) {
        List<Document> morceaux = new ArrayList<>();
        String titre = null;
        StringBuilder texte = new StringBuilder();
        // \R : n'importe quel retour à la ligne (Windows \r\n ou Linux \n)
        for (String ligne : markdown.split("\\R")) {
            if (ligne.startsWith("## ")) {
                ajouterSection(morceaux, titre, texte);
                titre = ligne.substring(3).strip();
                texte = new StringBuilder(titre).append('\n');
            } else if (titre != null) {
                texte.append(ligne).append('\n');
            }
            // titre == null : on est encore dans l'en-tête du fichier, la ligne est ignorée
        }
        ajouterSection(morceaux, titre, texte);
        return morceaux;
    }

    /**
     * Ajoute la section en cours à la liste (rien si on n'a pas encore rencontré de « ## »).
     */
    private static void ajouterSection(List<Document> morceaux, String titre, StringBuilder texte) {
        if (titre != null) {
            morceaux.add(new Document(texte.toString().strip(), Map.of("source", SOURCE_REGLES, "titre", titre)));
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Catalogue
    // ---------------------------------------------------------------------------------------------

    /**
     * Écrit chaque configuration visible et complète du catalogue sous forme de texte.
     * Une configuration incomplète (pièce supprimée, RG16) n'est pas chargée : le chatbot ne doit pas la conseiller.
     * <p>
     * Tout se passe dans une transaction en lecture seule : les pièces, leurs marques et leurs sockets
     * peuvent être lus sans erreur de chargement paresseux (LazyInitializationException).
     *
     * @return un document par configuration
     */
    private List<Document> documentsCatalogue() {
        return transactionTemplate.execute(statut ->
                // Toutes les configurations visibles : pas de filtre d'usage ni de budget, une seule « page » assez grande
                serviceConfiguration.rechercher(null, null, PageRequest.of(0, 1000)).stream()
                        .filter(c -> !prixService.estIncomplete(c))
                        .map(c -> new Document(
                                texteConfiguration(c, prixService.prixTotal(c), prixService.prixRemise(c)),
                                Map.of("source", SOURCE_CATALOGUE, "titre", c.getNom(), "idConfiguration", c.getId())))
                        .toList());
    }

    /**
     * Texte d'une configuration, lu par le modèle de chat : il doit se comprendre seul, en phrases simples,
     * avec les unités (Go, W, mm) et les caractéristiques qui servent aux règles R1 à R8.
     *
     * @param c          configuration, avec ses pièces chargées
     * @param prixTotal  prix normal (pièces + montage)
     * @param prixRemise prix pendant la promotion en cours, ou null s'il n'y en a pas
     * @return le texte du morceau
     */
    static String texteConfiguration(Configuration c, BigDecimal prixTotal, BigDecimal prixRemise) {
        StringBuilder t = new StringBuilder();
        t.append("Configuration du catalogue Smart Shop : « ").append(c.getNom()).append(" ».\n");
        t.append("Usage principal : ").append(c.getUsagePrincipal().getLibelle()).append(".\n");
        if (c.getDescription() != null) {
            t.append(c.getDescription()).append('\n');
        }
        t.append("Prix : ").append(euros(prixTotal)).append(", montage compris");
        if (prixRemise != null) {
            t.append(" ; en promotion à ").append(euros(prixRemise)).append(" (-").append(c.getPromoPourcentage())
                    .append(" %) jusqu'au ").append(c.getPromoFin().format(FORMAT_DATE));
        }
        t.append(".\n");
        if (c.getNote() != null) {
            t.append("Note des clients : ").append(c.getNote().toPlainString().replace('.', ',')).append("/5.\n");
        }
        t.append("Pièces :\n");
        Processeur cpu = c.getProcesseur();
        t.append("- Processeur : ").append(nomEtMarque(cpu)).append(", socket ").append(cpu.getSocket().getLibelle())
                .append(", ").append(cpu.getNbCoeurs()).append(" cœurs à ")
                .append(cpu.getFrequenceGhz().toPlainString().replace('.', ',')).append(" GHz, TDP ")
                .append(cpu.getTdpW()).append(" W, ")
                .append(cpu.isGraphiqueIntegre() ? "avec partie graphique intégrée" : "sans partie graphique intégrée")
                .append(", mémoire acceptée : ").append(memoiresAcceptees(cpu)).append(".\n");
        CarteMere cm = c.getCarteMere();
        t.append("- Carte mère : ").append(nomEtMarque(cm)).append(", socket ").append(cm.getSocket().getLibelle())
                .append(", chipset ").append(cm.getChipset()).append(", format ").append(cm.getFormat().getLibelle())
                .append(", mémoire ").append(cm.getTypeMemoire().getLibelle()).append(", ").append(cm.getNbSlotsRam())
                .append(" emplacements, ").append(cm.getRamMaxGo()).append(" Go au maximum.\n");
        Memoire ram = c.getMemoire();
        t.append("- Mémoire vive : ").append(nomEtMarque(ram)).append(", ").append(ram.getCapaciteTotaleGo())
                .append(" Go ").append(ram.getTypeMemoire().getLibelle()).append(" en ").append(ram.getNbBarrettes())
                .append(" barrettes, ").append(ram.getFrequenceMhz()).append(" MHz.\n");
        CarteGraphique gpu = c.getCarteGraphique();
        if (gpu == null) {
            t.append("- Carte graphique : aucune, la partie graphique du processeur affiche l'image (règle R6).\n");
        } else {
            t.append("- Carte graphique : ").append(nomEtMarque(gpu)).append(", ").append(gpu.getVramGo())
                    .append(" Go de mémoire vidéo, longueur ").append(gpu.getLongueurMm()).append(" mm, TDP ")
                    .append(gpu.getTdpW()).append(" W, alimentation recommandée ").append(gpu.getAlimRecommandeeW())
                    .append(" W.\n");
        }
        Alimentation alim = c.getAlimentation();
        t.append("- Alimentation : ").append(nomEtMarque(alim)).append(", ").append(alim.getPuissanceW()).append(" W, ")
                .append(alim.getCertification()).append(".\n");
        Boitier boitier = c.getBoitier();
        t.append("- Boîtier : ").append(nomEtMarque(boitier)).append(", cartes mères jusqu'au format ")
                .append(boitier.getFormatMax().getLibelle()).append(", carte graphique jusqu'à ")
                .append(boitier.getLongueurGpuMaxMm()).append(" mm, ventirad jusqu'à ")
                .append(boitier.getHauteurVentiradMaxMm()).append(" mm, radiateur jusqu'à ")
                .append(boitier.getRadiateurMaxMm()).append(" mm.\n");
        Refroidissement froid = c.getRefroidissement();
        t.append("- Refroidissement : ").append(nomEtMarque(froid)).append(", ");
        if (froid.getTypeRefroidissement() == TypeRefroidissement.WATERCOOLING) {
            t.append("watercooling avec radiateur de ").append(froid.getTailleRadiateurMm()).append(" mm.\n");
        } else {
            t.append("ventirad de ").append(froid.getHauteurMm()).append(" mm de haut.\n");
        }
        Stockage stockage = c.getStockage();
        t.append("- Stockage : ").append(nomEtMarque(stockage)).append(", ")
                .append(stockage.getTypeStockage().getLibelle()).append(" de ").append(stockage.getCapaciteGo())
                .append(" Go.");
        return t.toString();
    }

    /**
     * @return ex. « AMD Ryzen 5 7600 (AMD) »
     */
    private static String nomEtMarque(Piece piece) {
        return piece.getNom() + " (" + piece.getMarque().getNom() + ")";
    }

    /**
     * @return « DDR4 », « DDR5 » ou « DDR4 et DDR5 »
     */
    private static String memoiresAcceptees(Processeur cpu) {
        if (cpu.isSupporteDdr4() && cpu.isSupporteDdr5()) {
            return "DDR4 et DDR5";
        }
        return cpu.isSupporteDdr4() ? "DDR4" : "DDR5";
    }

    /**
     * @return ex. « 1 409,30 € » (séparateurs français)
     */
    private static String euros(BigDecimal montant) {
        // Java sépare les milliers par une espace insécable fine (\u202f) : on met une espace normale, plus simple à lire
        return String.format(Locale.FRANCE, "%,.2f €", montant).replace('\u202f', ' ').replace('\u00a0', ' ');
    }
}
