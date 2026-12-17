package net.ent.etnc.smartshop.models.ia;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Recherche dans le RAG : retrouve les morceaux de texte qui parlent d'une question.
 * <p>
 * Le chatbot appelle {@link #chercher(String)}, puis colle les textes trouvés dans son prompt :
 * le modèle de chat répond alors avec nos règles et notre catalogue sous les yeux, au lieu d'inventer.
 * <p>
 * Comment ça marche : la base de vecteurs calcule le vecteur de la question avec nomic-embed-text,
 * puis renvoie les morceaux dont le vecteur est le plus proche (similarité cosinus, de -1 à 1 :
 * plus elle est grande, plus les deux textes parlent de la même chose).
 */
@Slf4j
@Component
public class RechercheRag {

    /** Base de vecteurs remplie au démarrage par {@link ChargementRag}. */
    private final VectorStore vectorStore;

    /**
     * Nombre de morceaux renvoyés pour une question (6 dans application.yaml).
     * Trop peu : le bon morceau peut manquer. Trop : le prompt s'allonge (contexte limité, réponse plus lente).
     */
    private final int nbMorceaux;

    /**
     * @param vectorStore base de vecteurs (bean de {@link RagConfig})
     * @param nbMorceaux  valeur de app.ia.rag.nb-morceaux dans application.yaml
     */
    public RechercheRag(VectorStore vectorStore, @Value("${app.ia.rag.nb-morceaux}") int nbMorceaux) {
        this.vectorStore = vectorStore;
        this.nbMorceaux = nbMorceaux;
    }

    /**
     * Pour chercher, la base calcule d'abord le vecteur de la question : elle a donc besoin d'Ollama.
     * Si Ollama ne répond pas, on renvoie une liste vide (avec un avertissement dans les logs) au lieu d'une
     * exception : le chatbot peut alors répondre sans le RAG, ou afficher un message, mais pas une erreur 500.
     *
     * @param question question du client, telle qu'il l'a écrite
     * @return les morceaux les plus proches, du plus proche au moins proche ;
     * vide si Ollama ne répond pas ou si le chargement du RAG a échoué au démarrage
     */
    public List<Document> chercher(String question) {
        try {
            return vectorStore.similaritySearch(SearchRequest.builder()
                    .query(question)
                    .topK(nbMorceaux)
                    .build());
        } catch (RuntimeException e) {
            log.warn("RAG : recherche impossible, Ollama ne répond pas ({})", e.getMessage());
            return List.of();
        }
    }
}
