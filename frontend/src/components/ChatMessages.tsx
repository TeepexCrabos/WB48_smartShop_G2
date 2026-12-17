import PowerIcon from "./PowerIcon.tsx";
import ProductCard from "./ProductCard.tsx";
import type { ChatMessage } from "../data/ChatMessage.ts";

interface ChatMessagesProps {
  messages: ChatMessage[];
}

// Affiche la conversation : bulles de l'assistant à gauche, du client à droite.
// Sous une réponse de l'assistant, les PC proposés sont affichés en cartes.
export default function ChatMessages({ messages }: ChatMessagesProps) {
  return (
    <div className="chat-messages">
      {messages.map((message, index) => (
        // L'index sert de clé : les messages ne sont jamais réordonnés ni supprimés un par un
        <div key={index} className={`chat-message chat-message-${message.from}`}>
          {/* Avatar de l'assistant : le symbole power du logo */}
          {message.from === "assistant" && (
            <span className="chat-avatar" title="Assistant Smart Shop">
              <PowerIcon className="chat-avatar-icon" />
            </span>
          )}
          <div className="chat-content">
            <p className="chat-bubble">{message.text}</p>
            {message.configs && message.configs.length > 0 && (
              <div className="chat-products">
                {message.configs.map((config, rank) => (
                  <ProductCard key={config.id} config={config} index={rank} />
                ))}
              </div>
            )}
          </div>
        </div>
      ))}
    </div>
  );
}
