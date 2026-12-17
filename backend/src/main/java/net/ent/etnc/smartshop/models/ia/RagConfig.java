package net.ent.etnc.smartshop.models.ia;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Création de la base de vecteurs du RAG (carte Trello « RAG »).
 * <p>
 * Une base de vecteurs range des morceaux de texte avec leur vecteur (embedding) : une liste de 768 nombres
 * qui résume le sens du texte, calculée par le modèle nomic-embed-text d'Ollama. Pour une question, elle
 * renvoie les morceaux dont le vecteur est le plus proche de celui de la question (similarité cosinus).
 * <p>
 * {@link SimpleVectorStore} est la plus simple des bases de vecteurs de Spring AI : une liste en mémoire,
 * sans serveur à installer. Elle est vidée à l'arrêt du back et remplie à chaque démarrage par
 * {@link ChargementRag}. Notre RAG compte quelques dizaines de morceaux : c'est largement suffisant.
 * <p>
 * Le {@link EmbeddingModel} reçu en paramètre est créé par Spring AI (starter Ollama), avec l'adresse et le
 * modèle écrits dans application.yaml ({@code spring.ai.ollama.base-url} et {@code spring.ai.ollama.embedding.model}).
 */
@Configuration
public class RagConfig {

    /**
     * La base de vecteurs, partagée par tout le back : {@link ChargementRag} la remplit,
     * {@link RechercheRag} (et le chatbot) la lisent.
     *
     * @param embeddingModel modèle qui transforme un texte en vecteur (nomic-embed-text)
     * @return base de vecteurs vide
     */
    @Bean
    public SimpleVectorStore vectorStore(EmbeddingModel embeddingModel) {
        // EmbeddingNomic ajoute les préfixes search_document / search_query attendus par nomic-embed-text.
        // Il n'est pas déclaré comme bean : il y aurait deux EmbeddingModel, et Spring ne saurait pas lequel donner.
        return SimpleVectorStore.builder(new EmbeddingNomic(embeddingModel)).build();
    }
}
