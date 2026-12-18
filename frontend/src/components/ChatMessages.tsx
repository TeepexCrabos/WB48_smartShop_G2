import type { ReactNode } from "react";
import PowerIcon from "./PowerIcon.tsx";
import ProductCard from "./ProductCard.tsx";
import type { Analysis, ChatMessage } from "../data/ChatMessage.ts";
import type { ConfigResume } from "../data/types.ts";

interface ChatMessagesProps {
  messages: ChatMessage[];
  waiting?: string; // ex. « SmartShop réfléchit… », affiché sous le dernier message
  renderActions: (config: ConfigResume) => ReactNode; // boutons panier et liste de souhaits
}

// Affiche la conversation : bulles de l'assistant à gauche, du client à droite.
// Sous une réponse de l'assistant, les PC proposés sont affichés en cartes.
export default function ChatMessages({ messages, waiting, renderActions }: ChatMessagesProps) {
  return (
    // role="log" : un lecteur d'écran lit les nouveaux messages quand ils arrivent
    <div className="chat-messages" role="log">
      {messages.map((message, index) => (
        // L'index sert de clé : les messages ne sont jamais réordonnés
        <div key={index} className={`chat-message chat-message-${message.from}`}>
          {message.from === "assistant" && <Avatar />}
          <div className="chat-content">
            <p className="chat-bubble">{message.text}</p>
            {message.analysis && <AnalysisBox analysis={message.analysis} />}
            {message.configs && message.configs.length > 0 && (
              <div className="chat-products">
                {message.configs.map((config, rank) => (
                  <ProductCard key={config.id} config={config} index={rank}>
                    {renderActions(config)}
                  </ProductCard>
                ))}
              </div>
            )}
          </div>
        </div>
      ))}

      {waiting && (
        <div className="chat-message">
          <Avatar />
          <p className="chat-bubble chat-waiting">{waiting}</p>
        </div>
      )}
    </div>
  );
}

// Avatar de l'assistant : le symbole power du logo
function Avatar() {
  return (
    <span className="chat-avatar" title="Assistant Smart Shop">
      <PowerIcon className="chat-avatar-icon" />
    </span>
  );
}

// Encadré « Ce que j'ai vérifié ». Une liste vide n'est pas affichée, et on n'écrit jamais
// « aucun problème » ici : si l'IA est en panne, les listes sont vides alors que rien n'a été
// vérifié. C'est le texte du back, juste au-dessus, qui le dit.
function AnalysisBox({ analysis }: { analysis: Analysis }) {
  const parts = [
    { title: "Problèmes de compatibilité", items: analysis.problemes, className: "chat-analysis-problems" },
    { title: "Pièces manquantes", items: analysis.manquantes, className: "" },
    { title: "Pièces non vérifiables (nom trop vague ou absent du catalogue)", items: analysis.nonVerifiables, className: "" },
  ].filter((part) => part.items.length > 0);
  if (parts.length === 0) return null;

  return (
    <section className="chat-analysis">
      <h2 className="chat-analysis-title">Ce que j’ai vérifié</h2>
      {parts.map((part) => (
        <div key={part.title} className={part.className}>
          <h3 className="chat-analysis-subtitle">{part.title}</h3>
          <ul>
            {part.items.map((item, index) => (
              // L'index sert de clé : deux phrases peuvent être identiques
              <li key={index}>{item}</li>
            ))}
          </ul>
        </div>
      ))}
    </section>
  );
}
