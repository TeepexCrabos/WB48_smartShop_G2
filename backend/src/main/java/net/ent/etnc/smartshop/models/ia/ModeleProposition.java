package net.ent.etnc.smartshop.models.ia;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Appel au modèle de chat (app.ia.modele-chat) pour choisir des configurations du catalogue.
 * Classe à part : les tests la remplacent par une fausse, et vérifient le garde-fou sans Ollama.
 */
@Slf4j
@Component
public class ModeleProposition {

    /** Longueur maximum de la réponse, en jetons : sans carte graphique, c'est elle qui coûte le plus de temps. */
    private static final int LONGUEUR_MAX = 300;

    /** Longueur maximum de l'explication, en caractères : sans elle, le modèle se répète jusqu'à couper le JSON. */
    static final int EXPLICATION_MAX = 400;

    /** Passe de la classe PropositionIa au schéma JSON, puis du JSON reçu à l'objet Java. */
    private final BeanOutputConverter<PropositionIa> convertisseur = new BeanOutputConverter<>(PropositionIa.class);

    private final AppelModele appelModele;

    /** Consignes données au modèle (src/main/resources/prompts/proposition.st). */
    private final Resource prompt;

    public ModeleProposition(AppelModele appelModele, @Value("classpath:prompts/proposition.st") Resource prompt) {
        this.appelModele = appelModele;
        this.prompt = prompt;
    }

    /**
     * @param catalogue    configurations parmi lesquelles choisir, une par ligne
     * @param conversation messages échangés avec le client
     * @param relance      consigne ajoutée au deuxième essai, vide au premier
     * @return la réponse du modèle (sans aucun id si elle est illisible), ou vide si Ollama est en panne ou trop lent
     */
    public Optional<PropositionIa> demander(String catalogue, String conversation, String relance) {
        Map<String, Object> parametres = Map.of("catalogue", catalogue, "conversation", conversation, "relance", relance);
        return appelModele.demander("Proposition", prompt, parametres, schema(), LONGUEUR_MAX).map(this::convertir);
    }

    /** Réponse vide ou coupée avant la fin du JSON : aucun id, donc le garde-fou relancera le modèle. */
    private PropositionIa convertir(String json) {
        try {
            PropositionIa p = convertisseur.convert(json);
            return new PropositionIa(p.configurationIds(), p.usage(), p.budgetMax(), phrasesCompletes(p.explication()));
        } catch (RuntimeException e) {
            log.warn("Proposition : réponse illisible du modèle : {}", json);
            return new PropositionIa(List.of(), null, 0, null);
        }
    }

    /** Schéma JSON de PropositionIa, avec deux limites en plus : de 1 à 3 ids, et une explication courte. */
    String schema() {
        ObjectNode schema = (ObjectNode) JsonMapper.shared().readTree(convertisseur.getJsonSchema());
        ObjectNode champs = (ObjectNode) schema.get("properties");
        ((ObjectNode) champs.get("configurationIds")).put("minItems", 1).put("maxItems", 3);
        ((ObjectNode) champs.get("explication")).put("maxLength", EXPLICATION_MAX);
        return schema.toString();
    }

    /** Une explication arrêtée à la limite finit au milieu d'une phrase : on retire ce dernier morceau. */
    static String phrasesCompletes(String texte) {
        if (texte == null || texte.length() < EXPLICATION_MAX) {
            return texte;
        }
        // Fin de phrase : un point, « ! » ou « ? » suivi d'un espace (pas le point d'un prix comme 1473.20)
        Matcher fin = Pattern.compile("^.*[.!?](?=\\s)", Pattern.DOTALL).matcher(texte);
        return fin.find() ? fin.group() : texte;
    }
}
