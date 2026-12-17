package net.ent.etnc.smartshop.models.ia;

import net.ent.etnc.smartshop.dtos.AnalyseDto;
import net.ent.etnc.smartshop.dtos.PropositionDto;
import net.ent.etnc.smartshop.models.entities.*;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;
import net.ent.etnc.smartshop.models.ia.ConfigDecrite.PieceDecrite;
import net.ent.etnc.smartshop.models.repository.PieceRepository;
import net.ent.etnc.smartshop.models.services.ServiceCompatibilite;
import net.ent.etnc.smartshop.models.services.exception.ServiceException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;

/**
 * Analyse la configuration décrite par le client dans le chatbot (mode libre).
 * <ol>
 *     <li>le modèle relève les pièces citées ;</li>
 *     <li>Java les cherche dans le catalogue ({@link RapprochementPieces}) ;</li>
 *     <li>les règles R1 à R8 sont appliquées aux pièces trouvées ;</li>
 *     <li>des configurations du catalogue sont proposées ({@link ServiceProposition}).</li>
 * </ol>
 * Rien n'est enregistré en base.
 */
@Service
public class ServiceAnalyse {

    private final ServiceProposition serviceProposition;
    private final ModeleAnalyse modele;
    private final PieceRepository pieceRepository;
    private final ServiceCompatibilite serviceCompatibilite;

    /** Transaction courte, finie avant l'appel suivant au modèle (comme dans ServiceProposition). */
    private final TransactionTemplate transactionTemplate;

    public ServiceAnalyse(ServiceProposition serviceProposition, ModeleAnalyse modele, PieceRepository pieceRepository,
                          ServiceCompatibilite serviceCompatibilite, PlatformTransactionManager transactionManager) {
        this.serviceProposition = serviceProposition;
        this.modele = modele;
        this.pieceRepository = pieceRepository;
        this.serviceCompatibilite = serviceCompatibilite;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setReadOnly(true);
    }

    /**
     * @param conversationId identifiant de la conversation
     * @return les problèmes trouvés, les pièces manquantes ou non vérifiables, et des configurations du catalogue
     * @throws ServiceException si la conversation est inconnue ou si le client n'a encore rien écrit
     */
    public AnalyseDto analyser(String conversationId) {
        String demande = serviceProposition.demandeDuClient(conversationId);
        Optional<ConfigDecrite> reponse = modele.extraire(demande);
        if (reponse.isEmpty()) {
            // Ollama en panne ou trop lent : on ne le rappelle pas, et on dit clairement que rien n'a été vérifié
            PropositionDto secours = serviceProposition.proposerSansModele();
            return new AnalyseDto(List.of(), List.of(), List.of(), secours.getConfigurations(),
                    "Nous n'avons pas pu analyser votre configuration pour le moment. " + secours.getExplication());
        }

        List<PieceDecrite> citees = reponse.get().pieces().stream()
                .filter(p -> p != null && p.type() != null && ecriteParLeClient(p.nom(), demande))
                .toList();
        Verification verification = transactionTemplate.execute(statut -> verifier(citees));
        PropositionDto proposition = serviceProposition.proposer(conversationId, false);
        return new AnalyseDto(verification.problemes(), verification.manquantes(), verification.nonVerifiables(),
                proposition.getConfigurations(), resume(verification) + " " + proposition.getExplication());
    }

    /**
     * Garde-fou contre une pièce inventée ou complétée par le modèle : chaque référence (mot avec un chiffre)
     * doit être dans les messages du client. Sans référence, au moins un mot du nom doit y être.
     */
    private static boolean ecriteParLeClient(String nom, String demande) {
        if (nom == null) {
            return false;
        }
        // Sans retirer les parenthèses du client : « ma config (Ryzen 5 7600, B650) » compte aussi
        String texte = RapprochementPieces.compact(demande.replaceAll("[()]", " "));
        List<String> mots = RapprochementPieces.mots(nom);
        List<String> references = mots.stream().filter(mot -> mot.matches(".*\\d.*")).toList();
        return references.isEmpty()
                ? mots.stream().anyMatch(mot -> mot.length() > 2 && texte.contains(mot))
                : references.stream().allMatch(texte::contains);
    }

    /**
     * Résultat de la vérification.
     *
     * @param reconnues noms du catalogue (ou le chipset seul), pour que le client voie ce qui a été compris
     */
    private record Verification(List<String> reconnues, List<String> problemes, List<String> manquantes,
                                List<String> nonVerifiables) {
    }

    private Verification verifier(List<PieceDecrite> citees) {
        List<Piece> catalogue = pieceRepository.findAll().stream().filter(p -> !p.isSupprime()).toList();
        Map<TypePiece, Piece> trouvees = new EnumMap<>(TypePiece.class);
        Set<TypePiece> typesCites = EnumSet.noneOf(TypePiece.class);
        Set<String> nonVerifiables = new LinkedHashSet<>();
        for (PieceDecrite citee : citees) {
            typesCites.add(citee.type());
            RapprochementPieces.trouver(citee.type(), citee.nom(), catalogue).ifPresentOrElse(
                    // Deux pièces du même type (deux disques, par exemple) : les règles en vérifient une seule, la première
                    piece -> trouvees.putIfAbsent(citee.type(), piece),
                    () -> nonVerifiables.add(citee.type().getLibelle() + " : " + citee.nom()));
        }
        return new Verification(
                trouvees.values().stream().map(Piece::getNom).toList(),
                serviceCompatibilite.verifierPartielle(assembler(trouvees.values())),
                manquantes(typesCites, trouvees.get(TypePiece.PROCESSEUR)),
                List.copyOf(nonVerifiables));
    }

    /** Configuration provisoire, jamais enregistrée : elle sert seulement à appliquer les règles. */
    private static Configuration assembler(Collection<Piece> pieces) {
        Configuration config = new Configuration();
        for (Piece piece : pieces) {
            switch (piece) {
                case Processeur p -> config.setProcesseur(p);
                case CarteMere c -> config.setCarteMere(c);
                case Memoire m -> config.setMemoire(m);
                case CarteGraphique g -> config.setCarteGraphique(g);
                case Alimentation a -> config.setAlimentation(a);
                case Boitier b -> config.setBoitier(b);
                case Refroidissement r -> config.setRefroidissement(r);
                case Stockage s -> config.setStockage(s);
                default -> throw new IllegalStateException("Type de pièce inconnu : " + piece.getTypePiece());
            }
        }
        return config;
    }

    /**
     * Types que le client n'a pas cités. La carte graphique est facultative (RG11) : elle manque seulement
     * si le processeur reconnu n'a pas de circuit graphique intégré (R6).
     */
    private static List<String> manquantes(Set<TypePiece> typesCites, Piece processeur) {
        boolean carteGraphiqueObligatoire = processeur instanceof Processeur p && !p.isGraphiqueIntegre();
        return Arrays.stream(TypePiece.values())
                .filter(type -> !typesCites.contains(type))
                .filter(type -> type != TypePiece.CARTE_GRAPHIQUE || carteGraphiqueObligatoire)
                .map(TypePiece::getLibelle)
                .toList();
    }

    /** Écrit par Java et non par le modèle : le résumé dit exactement ce qui a été vérifié. */
    private static String resume(Verification v) {
        if (v.reconnues().isEmpty()) {
            return "Nous n'avons reconnu aucune pièce de notre catalogue dans votre description : "
                    + "sa compatibilité n'a pas pu être vérifiée.";
        }
        return "Pièces reconnues : " + String.join(", ", v.reconnues()) + ". " + switch (v.problemes().size()) {
            case 0 -> "Aucun problème de compatibilité trouvé entre ces pièces.";
            case 1 -> "Nous avons trouvé 1 problème de compatibilité.";
            default -> "Nous avons trouvé " + v.problemes().size() + " problèmes de compatibilité.";
        };
    }
}
