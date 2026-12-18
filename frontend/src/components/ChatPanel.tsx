import { useEffect, useRef, type FormEvent, type KeyboardEvent, type ReactNode } from "react";
import ChatMessages from "./ChatMessages.tsx";
import type { ChatMode } from "../data/chat.ts";
import type { ChatMessage } from "../data/ChatMessage.ts";
import type { ConfigResume } from "../data/types.ts";
import type { Chat, Pending } from "../data/useChat.ts";
import { quickReplies, USAGE_REPLIES } from "../rules/quickReplies.ts";

interface ChatPanelProps {
  mode: ChatMode;
  chat: Chat; // conversation en cours (voir data/useChat.ts)
  renderActions: (config: ConfigResume) => ReactNode;
}

// Premier message de l'assistant. Il n'est pas envoyé au back : il s'affiche tout de suite,
// même si le modèle est lent.
const WELCOME: Record<ChatMode, string> = {
  GUIDE:
    "Je vais vous poser quelques questions pour trouver la tour qu’il vous faut. À quoi servira surtout votre PC ?",
  LIBRE: "Décrivez le PC qu’il vous faut : usage, budget, écran… Vous pouvez aussi décrire votre PC actuel.",
};

// Texte affiché pendant l'attente
const WAITING: Record<NonNullable<Pending>, string> = {
  reponse: "SmartShop réfléchit…",
  proposer: "Je cherche les tours adaptées dans le catalogue… Cela peut prendre une minute.",
  analyser: "Je vérifie votre configuration… Cela peut prendre une minute ou deux.",
};

// Conversation et zone de saisie, communes aux deux modes.
// Le mode guidé ajoute des réponses rapides sous la question de l'assistant.
export default function ChatPanel({ mode, chat, renderActions }: ChatPanelProps) {
  const { messages, streaming, pending, error, draft, setDraft, send, requestResult, restart } = chat;
  const busy = pending !== null;
  const started = messages.length > 0;

  // Message d'accueil, conversation, puis la réponse en train d'arriver
  const shown: ChatMessage[] = [{ from: "assistant", text: WELCOME[mode] }, ...messages];
  if (streaming !== "") shown.push({ from: "assistant", text: streaming });

  // Réponses rapides : seulement si l'assistant attend une réponse
  const last = messages.at(-1);
  const replies =
    mode !== "GUIDE" || busy ? []
    : !started ? USAGE_REPLIES
    : last?.from === "assistant" && !last.configs ? quickReplies(last.text)
    : [];

  // Pendant une réponse, la page descend pour garder la fin de la conversation visible
  const formRef = useRef<HTMLFormElement>(null);
  useEffect(() => {
    if (pending !== null) formRef.current?.scrollIntoView({ block: "nearest" });
  }, [messages, streaming, pending]);

  function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); // pas de rechargement de la page
    void send(draft);
  }

  // Entrée envoie le message ; Maj + Entrée passe à la ligne
  function handleKeyDown(event: KeyboardEvent<HTMLTextAreaElement>) {
    if (event.key === "Enter" && !event.shiftKey) {
      event.preventDefault();
      void send(draft);
    }
  }

  return (
    <div className="chat-panel">
      <ChatMessages
        messages={shown}
        waiting={pending !== null && streaming === "" ? WAITING[pending] : undefined}
        renderActions={renderActions}
      />

      {error && (
        <p className="api-message api-message-error" role="alert">
          {error}
        </p>
      )}

      {replies.length > 0 && (
        <div className="chat-options">
          {replies.map((reply) => (
            <button
              key={reply.label}
              className="button button-secondary button-small"
              onClick={() => void send(reply.text)}
            >
              {reply.label}
            </button>
          ))}
        </div>
      )}

      <form className="chat-form" onSubmit={handleSubmit} ref={formRef}>
        <textarea
          className="field-input chat-input"
          value={draft}
          onChange={(event) => setDraft(event.target.value)}
          onKeyDown={handleKeyDown}
          rows={mode === "LIBRE" ? 3 : 2}
          maxLength={2000} // limite du back (DemandeChatDto)
          placeholder={
            mode === "LIBRE"
              ? "Ex. : Je cherche un PC pour jouer en 1440p à des jeux récents, budget 1 500 € maximum."
              : "Choisissez une réponse, ou écrivez la vôtre."
          }
          aria-label={mode === "LIBRE" ? "Votre demande" : "Votre réponse"}
        />
        <div className="chat-form-buttons">
          <button type="button" className="button button-secondary button-small" onClick={restart} disabled={!started}>
            Nouvelle conversation
          </button>
          {started && (
            <button
              type="button"
              className="button button-secondary button-small"
              onClick={() => requestResult("proposer")}
              disabled={busy}
            >
              Voir les configurations
            </button>
          )}
          {started && mode === "LIBRE" && (
            <button
              type="button"
              className="button button-secondary button-small"
              onClick={() => requestResult("analyser")}
              disabled={busy}
            >
              Vérifier ma configuration
            </button>
          )}
          <button
            type="submit"
            className="button button-primary button-small chat-send"
            disabled={busy || draft.trim() === ""}
          >
            Envoyer
          </button>
        </div>
      </form>
    </div>
  );
}
