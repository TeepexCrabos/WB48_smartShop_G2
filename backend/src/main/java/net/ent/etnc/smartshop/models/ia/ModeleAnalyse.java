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

/**
 * Demande au modèle de chat les pièces citées par le client.
 * Classe à part, comme {@link ModeleProposition} : les tests la remplacent par une fausse.
 */
@Slf4j
@Component
public class ModeleAnalyse {

    /** Longueur maximum de la réponse, en jetons. */
    private static final int LONGUEUR_MAX = 500;

    /** Nombre maximum de pièces : sans limite, le modèle peut se répéter jusqu'à couper le JSON. */
    private static final int NB_PIECES_MAX = 10;

    /** Passe de la classe ConfigDecrite au schéma JSON, puis du JSON reçu à l'objet Java. */
    private final BeanOutputConverter<ConfigDecrite> convertisseur = new BeanOutputConverter<>(ConfigDecrite.class);

    private final AppelModele appelModele;

    /** Consignes données au modèle (src/main/resources/prompts/analyse.st). */
    private final Resource prompt;

    public ModeleAnalyse(AppelModele appelModele, @Value("classpath:prompts/analyse.st") Resource prompt) {
        this.appelModele = appelModele;
        this.prompt = prompt;
    }

    /**
     * @param demande messages du client
     * @return les pièces citées, ou vide si Ollama est en panne, trop lent, ou si sa réponse est illisible
     */
    public Optional<ConfigDecrite> extraire(String demande) {
        return appelModele.demander("Analyse", prompt, Map.of("demande", demande), schema(), LONGUEUR_MAX)
                .flatMap(this::convertir);
    }

    private Optional<ConfigDecrite> convertir(String json) {
        try {
            ConfigDecrite config = convertisseur.convert(json);
            return Optional.of(config.pieces() == null ? new ConfigDecrite(List.of()) : config);
        } catch (RuntimeException e) {
            log.warn("Analyse : réponse illisible du modèle : {}", json);
            return Optional.empty();
        }
    }

    /** Schéma JSON de ConfigDecrite, avec un nombre de pièces limité. */
    String schema() {
        ObjectNode schema = (ObjectNode) JsonMapper.shared().readTree(convertisseur.getJsonSchema());
        ((ObjectNode) schema.get("properties").get("pieces")).put("maxItems", NB_PIECES_MAX);
        return schema.toString();
    }
}
