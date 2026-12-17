package net.ent.etnc.smartshop.models.ia;

import net.ent.etnc.smartshop.models.entities.CarteMere;
import net.ent.etnc.smartshop.models.entities.Piece;
import net.ent.etnc.smartshop.models.entities.Socket;
import net.ent.etnc.smartshop.models.entities.references.TypePiece;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Retrouve dans le catalogue une pièce écrite par le client (« ryzen 7 7800x3d » -> « AMD Ryzen 7 7800X3D »).
 * <p>
 * Au moindre doute, rien n'est renvoyé : mieux vaut « non vérifiable » qu'un conseil donné sur la mauvaise pièce.
 */
final class RapprochementPieces {

    /** Nombre maximum de lettres de différence pour une faute de frappe. */
    private static final int DISTANCE_MAX = 3;

    /** Mots qui disent seulement le type de la pièce : retirés avant la recherche (« carte mère B760 » -> « B760 »). */
    private static final Set<String> MOTS_DU_TYPE = Set.of("carte", "mere", "graphique", "processeur", "memoire", "ram",
            "alimentation", "alim", "boitier", "tour", "refroidissement", "ventirad", "watercooling", "stockage", "disque", "dur",
            "ssd", "de", "du", "la", "le", "un", "une");

    /** Mots qui ne désignent pas un produit précis : « 16 Go de DDR5 » ou « 450 W » ne suffisent pas. */
    private static final Set<String> MOTS_VAGUES = Set.of("go", "gb", "to", "tb", "w", "watts", "mhz", "mm", "x",
            "barrette", "barrettes", "ddr", "ddr4", "ddr5", "hdd", "nvme", "sata", "atx", "matx", "itx", "wifi", "gaming", "rgb",
            "plus", "gold", "bronze", "platinum", "titanium");

    /**
     * Numéro de modèle d'un processeur ou d'une carte graphique, avec ses lettres : 7800x3d, 14400f, 9070 xt.
     * Les lettres comptent : une RX 9070 XT n'est pas une RX 9070.
     */
    private static final Pattern MODELE = Pattern.compile(
            "(?<!\\d)\\d{3,5}(?: ?(?:x3d|xtx|xt|x|ti|super|gre|kf|ks|k|gt|ge|g|f)\\b)*");

    private static final Pattern NOMBRE = Pattern.compile("\\d+");

    private RapprochementPieces() {
    }

    /**
     * @param type      type de la pièce
     * @param nom       nom écrit par le client
     * @param catalogue pièces non supprimées
     * @return la pièce du catalogue, ou vide si aucune ne correspond ou si plusieurs sont possibles ;
     * pour un chipset seul, une carte mère provisoire avec son socket
     */
    static Optional<Piece> trouver(TypePiece type, String nom, Collection<Piece> catalogue) {
        List<String> mots = mots(nom).stream().filter(mot -> !MOTS_DU_TYPE.contains(mot)).toList();
        List<String> precis = motsPrecis(mots, catalogue);
        if (precis.isEmpty()) {
            return Optional.empty();
        }
        if (type == TypePiece.CARTE_MERE) {
            Optional<Piece> parChipset = parChipset(precis, catalogue);
            if (parChipset.isPresent()) {
                return parChipset;
            }
        }
        String cherche = String.join("", mots);
        List<Piece> possibles = catalogue.stream()
                .filter(p -> p.getTypePiece() == type)
                .filter(p -> memeModele(type, nom, p.getNom()))
                .toList();

        // 1. Même nom
        List<Piece> trouvees = possibles.stream().filter(p -> compact(p.getNom()).equals(cherche)).toList();
        // 2. Un nom contient l'autre
        if (trouvees.isEmpty()) {
            trouvees = possibles.stream()
                    .filter(p -> compact(p.getNom()).contains(cherche) || cherche.contains(compact(p.getNom())))
                    .toList();
        }
        // 3. Faute de frappe
        if (trouvees.isEmpty()) {
            trouvees = plusProches(cherche, possibles);
        }
        return trouvees.size() == 1 ? Optional.of(trouvees.getFirst()) : Optional.empty();
    }

    /**
     * Les pièces à la plus petite distance du nom cherché, si elle ne dépasse pas DISTANCE_MAX.
     * La faute peut être dans les lettres, jamais dans les chiffres : RM750e et RM850e sont deux pièces différentes.
     */
    private static List<Piece> plusProches(String cherche, List<Piece> possibles) {
        List<Piece> memesNombres = possibles.stream()
                .filter(p -> nombres(compact(p.getNom())).equals(nombres(cherche)))
                .toList();
        int min = memesNombres.stream().mapToInt(p -> distance(cherche, compact(p.getNom()))).min().orElse(Integer.MAX_VALUE);
        if (min > DISTANCE_MAX) {
            return List.of();
        }
        return memesNombres.stream().filter(p -> distance(cherche, compact(p.getNom())) == min).toList();
    }

    /** Pour un processeur ou une carte graphique, le numéro de modèle doit être écrit, et être le même. */
    private static boolean memeModele(TypePiece type, String nom, String nomCatalogue) {
        if (type != TypePiece.PROCESSEUR && type != TypePiece.CARTE_GRAPHIQUE) {
            return true;
        }
        Optional<String> modele = modele(nom);
        return modele.isPresent() && modele.equals(modele(nomCatalogue));
    }

    private static Optional<String> modele(String nom) {
        Matcher m = MODELE.matcher(String.join(" ", mots(nom)));
        return m.find() ? Optional.of(m.group().replace(" ", "")) : Optional.empty();
    }

    /**
     * Mots qui désignent vraiment un produit, sans les nombres seuls, les unités, les mots trop généraux et les marques :
     * « une alim Seasonic » ne dit pas laquelle, même si le catalogue n'en a qu'une de cette marque.
     */
    private static List<String> motsPrecis(List<String> mots, Collection<Piece> catalogue) {
        Set<String> marques = catalogue.stream()
                .filter(p -> p.getMarque() != null)
                .flatMap(p -> mots(p.getMarque().getNom()).stream())
                .collect(Collectors.toSet());
        return mots.stream()
                .filter(mot -> !mot.matches("\\d+(go|gb|to|tb|w|mhz|mm)?"))
                .filter(mot -> !MOTS_VAGUES.contains(mot) && !marques.contains(mot))
                .toList();
    }

    /**
     * Carte mère citée par son seul chipset (« B760 », « MSI B760M ») : le chipset donne le socket, mais pas le type de mémoire,
     * le format ni le nombre d'emplacements, qui changent d'un modèle à l'autre.
     *
     * @return une carte mère provisoire, jamais enregistrée, avec le socket seulement : R1 est vérifiée, pas R2 à R4.
     * Vide si le nom dit autre chose qu'un chipset du catalogue.
     */
    private static Optional<Piece> parChipset(List<String> precis, Collection<Piece> catalogue) {
        if (precis.size() != 1) {
            return Optional.empty();
        }
        // Une lettre de plus est acceptée : B760M (petit format), B650E
        String chipset = precis.getFirst();
        List<Socket> sockets = catalogue.stream()
                .filter(CarteMere.class::isInstance).map(CarteMere.class::cast)
                .filter(c -> c.getChipset() != null && chipset.matches(compact(c.getChipset()) + "[a-z]?"))
                .map(CarteMere::getSocket)
                .distinct()
                .toList();
        if (sockets.size() != 1) {
            return Optional.empty();
        }
        CarteMere provisoire = new CarteMere();
        provisoire.setSocket(sockets.getFirst());
        provisoire.setNom("carte mère " + chipset.toUpperCase(Locale.ROOT)
                + " (socket " + sockets.getFirst().getLibelle() + " seulement)");
        return Optional.of(provisoire);
    }

    /** Mots en minuscules, sans accents, sans ponctuation ni texte entre parenthèses. */
    static List<String> mots(String texte) {
        String sansAccents = Normalizer.normalize(texte, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return Arrays.stream(sansAccents.toLowerCase(Locale.ROOT)
                        // « (2 x 16 Go) » : sans cela, « 16 Go DDR5 » serait trouvé dans « 32 Go (2 x 16 Go) DDR5 »
                        .replaceAll("\\([^)]*\\)", " ")
                        .split("[^a-z0-9]+"))
                .filter(mot -> !mot.isEmpty())
                .toList();
    }

    /** Nom sans espaces, tirets ni accents. */
    static String compact(String texte) {
        return String.join("", mots(texte));
    }

    private static String nombres(String texte) {
        return NOMBRE.matcher(texte).results().map(MatchResult::group).collect(Collectors.joining(" "));
    }

    /** Distance de Levenshtein : nombre de lettres à ajouter, retirer ou remplacer pour passer d'un texte à l'autre. */
    static int distance(String a, String b) {
        // Une ligne du tableau à la fois : ligne[j] = distance entre le début de a et les j premières lettres de b
        int[] precedente = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            precedente[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            int[] ligne = new int[b.length() + 1];
            ligne[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int remplacer = precedente[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                int ajouterOuRetirer = Math.min(precedente[j], ligne[j - 1]) + 1;
                ligne[j] = Math.min(remplacer, ajouterOuRetirer);
            }
            precedente = ligne;
        }
        return precedente[b.length()];
    }
}
