import ProductCard from "./ProductCard.tsx";
import type { ChatMessage } from "../types/ChatMessage.ts";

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
          {message.from === "assistant" && <span className="chat-avatar">SS</span>}
          <div className="chat-content">
            <p className="chat-bubble">{message.text}</p>
            {message.products && message.products.length > 0 && (
              <div className="chat-products">
                {message.products.map((product) => (
                  <ProductCard key={product.id} product={product} />
                ))}
              </div>
            )}
          </div>
        </div>
      ))}
    </div>
  );
}
