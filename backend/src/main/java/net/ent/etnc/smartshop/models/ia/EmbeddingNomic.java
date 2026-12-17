package net.ent.etnc.smartshop.models.ia;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

/**
 * Ajoute les préfixes attendus par nomic-embed-text avant de calculer un vecteur.
 * <p>
 * nomic-embed-text a été entraîné avec un mot-clé devant chaque texte, qui dit à quoi il sert :
 * <ul>
 *     <li>{@code search_document: } devant un morceau rangé dans la base de vecteurs ;</li>
 *     <li>{@code search_query: } devant la question d'un client.</li>
 * </ul>
 * Sans eux, le modèle compare surtout le sujet des textes : pour « Quelle puissance d'alimentation pour une RTX 5080 ? »,
 * les conseils de jeu (qui parlent de RTX 5080) passaient devant la règle R7 sur l'alimentation (test du 17/12).
 * Avec eux, il cherche plutôt le morceau qui <em>répond</em> à la question.
 * <p>
 * Le préfixe ne sert qu'au calcul du vecteur : le texte rangé dans la base, et envoyé au modèle de chat, ne change pas.
 * <p>
 * Utilisation : {@code SimpleVectorStore} appelle {@link #embed(Document)} pour chaque morceau ajouté,
 * et {@link #embed(String)} pour la question d'une recherche. Ce sont les deux seules méthodes modifiées ;
 * les autres passent directement au modèle d'Ollama.
 *
 * @see <a href="https://huggingface.co/nomic-ai/nomic-embed-text-v1.5">fiche du modèle nomic-embed-text</a>
 */
public class EmbeddingNomic implements EmbeddingModel {

    /** Préfixe d'un morceau rangé dans la base. */
    static final String PREFIXE_DOCUMENT = "search_document: ";

    /** Préfixe d'une question. */
    static final String PREFIXE_QUESTION = "search_query: ";

    /** Le vrai modèle d'embeddings (Ollama), créé par Spring AI. */
    private final EmbeddingModel ollama;

    /**
     * @param ollama modèle d'embeddings d'Ollama
     */
    public EmbeddingNomic(EmbeddingModel ollama) {
        this.ollama = ollama;
    }

    /** Vecteur d'un morceau rangé dans la base. */
    @Override
    public float[] embed(Document document) {
        return ollama.embed(PREFIXE_DOCUMENT + document.getText());
    }

    /** Vecteur d'une question. */
    @Override
    public float[] embed(String question) {
        return ollama.embed(PREFIXE_QUESTION + question);
    }

    /** Appel brut, sans préfixe (non utilisé par SimpleVectorStore). */
    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        return ollama.call(request);
    }

    /** Nombre de nombres dans un vecteur (768 pour nomic-embed-text). */
    @Override
    public int dimensions() {
        return ollama.dimensions();
    }
}
