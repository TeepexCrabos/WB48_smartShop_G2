import { useState } from "react";
import FreeModeChat from "../components/FreeModeChat.tsx";
import GuidedModeChat from "../components/GuidedModeChat.tsx";
import type { Product } from "../types/Product.ts";
import productsData from "../data/products.json";
// Les PC proposés s'affichent en cartes : on charge leurs styles
import "../styles/ProductCard.css";
import "../styles/Chatbot.css";

// Données de test en attendant le back
const products: Product[] = productsData;

// Assistant de conseil (route « /chatbot/ »), avec deux modes.
// Réponses simulées en attendant l'IA du back : voir src/utils/recommend.ts.
export default function ChatbotPage() {
  // Mode choisi : null tant que le client n'a pas choisi
  const [mode, setMode] = useState<"guided" | "free" | null>(null);

  return (
    <section className="chatbot">
      <div className="container chatbot-container">
        <h1 className="section-title">Assistant Smart Shop</h1>
        <p className="section-subtitle">
          Trouvez la tour PC qui vous correspond parmi celles de notre catalogue.
        </p>

        {/* À retirer quand l'IA sera branchée */}
        <p className="chatbot-demo">
          Version de démonstration : les réponses sont choisies automatiquement dans le catalogue,
          sans intelligence artificielle pour l’instant.
        </p>

        {mode === null ? (
          // Choix du mode : deux grandes cartes cliquables
          <div className="chatbot-modes">
            <button className="chatbot-mode" onClick={() => setMode("guided")}>
              <span className="chatbot-mode-title">Je cherche une config adaptée…</span>
              <span className="chatbot-mode-text">
                Répondez à quelques questions simples, l’assistant vous propose des tours.
              </span>
            </button>
            <button className="chatbot-mode" onClick={() => setMode("free")}>
              <span className="chatbot-mode-title">Je sais ce dont j’ai besoin</span>
              <span className="chatbot-mode-text">
                Décrivez librement votre besoin ou votre PC actuel, avec vos propres mots.
              </span>
            </button>
          </div>
        ) : (
          <>
            <div className="chatbot-mode-bar">
              <span className="pill">
                {mode === "guided" ? "Je cherche une config adaptée…" : "Je sais ce dont j’ai besoin"}
              </span>
              <button className="chatbot-change-mode" onClick={() => setMode(null)}>
                Changer de mode
              </button>
            </div>
            {mode === "guided" ? (
              <GuidedModeChat products={products} />
            ) : (
              <FreeModeChat products={products} />
            )}
          </>
        )}
      </div>
    </section>
  );
}
