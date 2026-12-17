import { useState, type FormEvent, type KeyboardEvent } from "react";
import ChatMessages from "./ChatMessages.tsx";
import type { ChatMessage } from "../data/ChatMessage.ts";
import type { ConfigResume } from "../data/types.ts";
import { buildAnswer, mentionsOwnConfig, parseRequest } from "../rules/recommend.ts";

interface FreeModeChatProps {
  catalogue: ConfigResume[]; // toutes les tours du catalogue, lues dans le back
}

// Premier message de l'assistant
const WELCOME: ChatMessage = {
  from: "assistant",
  text: "Décrivez le PC qu’il vous faut : usage, budget, écran… Vous pouvez aussi décrire votre PC actuel.",
};

// Mode « Je sais ce dont j'ai besoin » : le client écrit librement sa demande.
export default function FreeModeChat({ catalogue }: FreeModeChatProps) {
  const [messages, setMessages] = useState<ChatMessage[]>([WELCOME]);
  const [request, setRequest] = useState("");

  function send() {
    const text = request.trim();
    if (text === "") return;

    // Réponse simulée : on lit la demande puis on choisit des PC du catalogue
    const answer = buildAnswer(catalogue, parseRequest(text), mentionsOwnConfig(text));
    setMessages([...messages, { from: "user", text }, answer]);
    setRequest(""); // on vide la zone de saisie
  }

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); // pas de rechargement de la page
    send();
  }

  // Entrée envoie la demande ; Maj + Entrée passe à la ligne
  function handleKeyDown(event: KeyboardEvent<HTMLTextAreaElement>) {
    if (event.key === "Enter" && !event.shiftKey) {
      event.preventDefault();
      send();
    }
  }

  return (
    <div className="chat-layout">
      <div className="chat-panel">
        <ChatMessages messages={messages} />

        <form className="chat-form" onSubmit={handleSubmit}>
          <textarea
            className="field-input chat-input"
            value={request}
            onChange={(event) => setRequest(event.target.value)}
            onKeyDown={handleKeyDown}
            rows={3}
            placeholder="Ex. : Je cherche un PC pour jouer en 1440p à des jeux récents, budget 1 500 € maximum."
            aria-label="Votre demande"
          />
          <div className="chat-form-buttons">
            <button
              type="button"
              className="button button-secondary button-small"
              onClick={() => setMessages([WELCOME])}
              disabled={messages.length === 1}
            >
              Nouvelle conversation
            </button>
            <button type="submit" className="button button-primary button-small" disabled={request.trim() === ""}>
              Envoyer
            </button>
          </div>
        </form>
      </div>

      {/* Aide pour bien rédiger sa demande */}
      <aside className="chat-tips">
        <h2 className="chat-tips-title">Pensez à préciser</h2>
        <ul>
          <li>
            {/* \u00A0 : espaces insécables, « 1 500 € » ne sera pas coupé en fin de ligne */}
            <strong>Votre budget</strong>, par exemple {"« 1\u00A0500\u00A0€ maximum »"}.
          </li>
          <li>
            <strong>L’usage principal</strong> : jeux, montage vidéo, 3D, bureautique…
          </li>
          <li>
            <strong>Pour le jeu</strong> : la définition de votre écran (1080p, 1440p ou 4K) et les
            jeux visés.
          </li>
          <li>
            <strong>Vos contraintes</strong> : silence, taille du boîtier, évolutivité.
          </li>
          <li>
            <strong>Votre PC actuel</strong>, si vous en avez un : processeur, carte graphique,
            mémoire.
          </li>
        </ul>
      </aside>
    </div>
  );
}
