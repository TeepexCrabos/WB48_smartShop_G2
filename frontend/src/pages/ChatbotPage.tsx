import { useState } from "react";
import { useLocation } from "react-router";
import ApiMessage from "../components/ApiMessage.tsx";
import ChatPanel from "../components/ChatPanel.tsx";
import ChatTips from "../components/ChatTips.tsx";
import ProductActions from "../components/ProductActions.tsx";
import type { ConfigResume } from "../data/types.ts";
import { useChat } from "../data/useChat.ts";
import type { User } from "../data/User.ts";
// Les PC proposés s'affichent en cartes : on charge leurs styles
import "../styles/ProductCard.css";
import "../styles/Chatbot.css";

interface ChatbotPageProps {
  user: User | null;
  cartIds: number[];     // identifiants des PC au panier
  wishlistIds: number[]; // identifiants des PC dans la liste de souhaits
  onAddToCart: (id: number) => void;
  onAddToWishlist: (id: number) => void;
}

// Assistant de conseil (route « /chatbot/ »), avec deux modes et une seule conversation.
// Les réponses viennent de l'IA du back (data/chat.ts). Pas besoin d'être connecté pour discuter.
export default function ChatbotPage({
  user,
  cartIds,
  wishlistIds,
  onAddToCart,
  onAddToWishlist,
}: ChatbotPageProps) {
  const chat = useChat();
  const { mode, chooseMode, restoring, pending } = chat;

  // Clic sur l'onglet « ChatBot » du menu : retour au choix du mode, comme « Changer de mode ».
  // L'adresse reste la même, mais react-router donne une nouvelle clé (key) à chaque clic.
  // Pendant que l'assistant répond, le clic ne fait rien (« Changer de mode » est grisé).
  const { key } = useLocation();
  const [lastKey, setLastKey] = useState(key);
  if (key !== lastKey) {
    setLastKey(key);
    if (pending === null) chooseMode(null);
  }

  // Sans connexion, ces boutons mènent à /connexion/. Au retour, le client retrouve
  // sa conversation et la proposition.
  const renderActions = (config: ConfigResume) => (
    <ProductActions
      isLoggedIn={user !== null}
      inCart={cartIds.includes(config.id)}
      inWishlist={wishlistIds.includes(config.id)}
      incomplete={config.incomplete}
      onAddToCart={() => onAddToCart(config.id)}
      onAddToWishlist={() => onAddToWishlist(config.id)}
    />
  );

  return (
    <section className="chatbot">
      <div className="container chatbot-container">
        <h1 className="section-title">Assistant Smart Shop</h1>
        <p className="section-subtitle">
          Trouvez la tour PC qui vous correspond parmi celles de notre catalogue.
        </p>

        {restoring ? (
          <ApiMessage loading error={null} />
        ) : mode === null ? (
          // Choix du mode : deux grandes cartes cliquables
          <div className="chatbot-modes">
            <button className="chatbot-mode" onClick={() => chooseMode("GUIDE")}>
              <span className="chatbot-mode-title">Je cherche une config adaptée…</span>
              <span className="chatbot-mode-text">
                Répondez à quelques questions simples, l’assistant vous propose des tours.
              </span>
            </button>
            <button className="chatbot-mode" onClick={() => chooseMode("LIBRE")}>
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
                {mode === "GUIDE" ? "Je cherche une config adaptée…" : "Je sais ce dont j’ai besoin"}
              </span>
              {/* La conversation continue dans l'autre mode : l'assistant garde sa mémoire */}
              <button className="chatbot-change-mode" onClick={() => chooseMode(null)} disabled={pending !== null}>
                Changer de mode
              </button>
            </div>
            {mode === "GUIDE" ? (
              <ChatPanel mode={mode} chat={chat} renderActions={renderActions} />
            ) : (
              <div className="chat-layout">
                <ChatPanel mode={mode} chat={chat} renderActions={renderActions} />
                <ChatTips />
              </div>
            )}
          </>
        )}
      </div>
    </section>
  );
}
