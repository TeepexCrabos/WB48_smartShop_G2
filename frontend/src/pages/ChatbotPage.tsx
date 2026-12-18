import { useState } from "react";
import { useLocation } from "react-router";
import FreeModeChat from "../components/FreeModeChat.tsx";
import GuidedModeChat from "../components/GuidedModeChat.tsx";
import ApiMessage from "../components/ApiMessage.tsx";
import type { ConfigResume, Page } from "../data/types.ts";
import { useApi } from "../data/useApi.ts";
// Les PC proposés s'affichent en cartes : on charge leurs styles
import "../styles/ProductCard.css";
import "../styles/Chatbot.css";

// Tout le catalogue en une seule page (une dizaine de tours) : l'assistant choisit dedans
const CATALOGUE_PATH = "/configs/?page=0&size=100";

// Assistant de conseil (route « /chatbot/ »), avec deux modes.
// Réponses simulées en attendant l'IA du back : voir src/rules/recommend.ts.
export default function ChatbotPage() {
  // Mode choisi : null tant que le client n'a pas choisi
  const [mode, setMode] = useState<"guided" | "free" | null>(null);

  // Clic sur l'onglet « ChatBot » du menu : retour au choix du mode, comme « Changer de mode ».
  // L'adresse reste la même, mais react-router donne une nouvelle clé (key) à chaque clic.
  const { key } = useLocation();
  const [lastKey, setLastKey] = useState(key);
  if (key !== lastKey) {
    setLastKey(key);
    setMode(null);
  }

  // Les tours du catalogue, lues dans le back : les seules que l'assistant peut proposer
  const { data, error, loading } = useApi<Page<ConfigResume>>(CATALOGUE_PATH);
  const catalogue = data?.content ?? [];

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

        {!data ? (
          // Catalogue pas encore reçu, ou serveur injoignable : l'assistant ne peut rien proposer
          <ApiMessage loading={loading} error={error} />
        ) : mode === null ? (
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
              <GuidedModeChat catalogue={catalogue} />
            ) : (
              <FreeModeChat catalogue={catalogue} />
            )}
          </>
        )}
      </div>
    </section>
  );
}
