import { useEffect, useRef, useState } from "react";
import { ApiError } from "./api.ts";
import {
  cleanAnswer,
  deleteConversation,
  findAction,
  getHistory,
  newConversationId,
  runAction,
  sendMessage,
  type ChatAction,
  type ChatMode,
  type HistoryMessage,
} from "./chat.ts";
import type { ChatMessage } from "./ChatMessage.ts";
import { useLocalStorage } from "./useLocalStorage.ts";

// Ce qui est gardé dans sessionStorage : au rechargement de la page, ou après être passé par
// la page de connexion, le client retrouve sa conversation. Tout disparaît avec l'onglet.
// Les messages, eux, sont gardés par le back.
interface SavedChat {
  id: string;             // identifiant de la conversation, vide avant le premier message
  mode: ChatMode | null;  // null tant que le client n'a pas choisi
  // Dernière proposition (le back ne la garde pas), et la réponse de l'assistant qu'elle suit
  proposal: { after: string; message: ChatMessage } | null;
}

const NO_CHAT: SavedChat = { id: "", mode: null, proposal: null };

const UNAVAILABLE = "Le conseiller est indisponible, réessayez dans un instant.";

// Ce que l'assistant est en train de faire (null : rien, le client peut écrire)
export type Pending = "reponse" | ChatAction | null;

// Message à afficher pour une erreur : celui du back s'il est écrit pour le client (400)
function errorText(reason: unknown): string {
  const readable = reason instanceof ApiError && reason.status >= 400 && reason.status < 500;
  return (readable && reason.message) || UNAVAILABLE;
}

// Réponse de l'assistant à afficher. Il arrive qu'il n'écrive que le repère : il faut quand même un texte.
function answerText(answer: string): string {
  return cleanAnswer(answer) || "Je regarde cela pour vous.";
}

// Messages relus dans le back, avec la dernière proposition remise à sa place
function restore(history: HistoryMessage[], proposal: SavedChat["proposal"]): ChatMessage[] {
  const messages = history.map(({ role, texte }): ChatMessage =>
    role === "utilisateur" ? { from: "user", text: texte } : { from: "assistant", text: answerText(texte) },
  );
  const position = messages.findLastIndex(
    (message) => message.from === "assistant" && message.text === proposal?.after,
  );
  if (proposal && position >= 0) messages.splice(position + 1, 0, proposal.message);
  return messages;
}

// Conversation avec l'assistant, partagée par les deux modes
export function useChat() {
  const [saved, setSaved] = useLocalStorage<SavedChat>("smartshop.chat", NO_CHAT, sessionStorage);
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [streaming, setStreaming] = useState(""); // réponse en train d'arriver
  const [pending, setPending] = useState<Pending>(null);
  const [error, setError] = useState("");
  const [draft, setDraft] = useState(""); // texte de la zone de saisie

  // Conversation retrouvée à l'ouverture de la page : on relit ses messages dans le back
  const [initial] = useState(saved);
  const [restoring, setRestoring] = useState(initial.id !== "");
  useEffect(() => {
    if (initial.id === "") return;
    let ignore = false;
    getHistory(initial.id)
      .then((history) => {
        if (!ignore) setMessages(restore(history, initial.proposal));
      })
      .catch((reason: unknown) => {
        if (!ignore) setError(errorText(reason));
      })
      .finally(() => {
        if (!ignore) setRestoring(false);
      });
    return () => {
      ignore = true;
    };
  }, [initial]);

  // Demande en cours : arrêtée si le client quitte la page ou commence une nouvelle conversation
  const current = useRef<AbortController | null>(null);
  useEffect(() => () => current.current?.abort(), []);

  function start(): AbortSignal {
    current.current = new AbortController();
    setError("");
    return current.current.signal;
  }

  // Demande au back des PC du catalogue, ou l'analyse de la configuration décrite.
  // after : réponse de l'assistant que ce résultat suit
  async function askResult(action: ChatAction, id: string, after: string, signal: AbortSignal) {
    setPending(action);
    try {
      const result = await runAction(action, id);
      if (signal.aborted) return;
      const { problemes, manquantes, nonVerifiables } = result;
      const message: ChatMessage = {
        from: "assistant",
        text: result.explication,
        configs: result.configurations,
        analysis:
          problemes && manquantes && nonVerifiables ? { problemes, manquantes, nonVerifiables } : undefined,
      };
      setMessages((previous) => [...previous, message]);
      setSaved((previous) => ({ ...previous, proposal: { after, message } }));
    } catch (reason) {
      if (!signal.aborted) setError(errorText(reason));
    } finally {
      if (!signal.aborted) setPending(null);
    }
  }

  async function send(text: string) {
    const message = text.trim();
    const { mode } = saved;
    if (message === "" || mode === null || pending !== null) return;

    const id = saved.id || newConversationId();
    const signal = start();
    const before = messages;
    setSaved((previous) => ({ ...previous, id }));
    setMessages([...before, { from: "user", text: message }]);
    setDraft("");
    setPending("reponse");

    let answer: string;
    try {
      answer = await sendMessage(
        { conversationId: id, mode, message },
        (received) => {
          if (!signal.aborted) setStreaming(cleanAnswer(received));
        },
        signal,
      );
    } catch (reason) {
      if (signal.aborted) return;
      // Le back n'a rien gardé de cet échange : on retire le message, et on le remet
      // dans la zone de saisie pour que le client n'ait pas à le réécrire
      setMessages(before);
      setDraft(message);
      setStreaming("");
      setError(errorText(reason));
      setPending(null);
      return;
    }
    if (signal.aborted) return;

    const answered = answerText(answer);
    setMessages([...before, { from: "user", text: message }, { from: "assistant", text: answered }]);
    setStreaming("");
    const action = findAction(answer);
    if (action) await askResult(action, id, answered, signal);
    else setPending(null);
  }

  // Boutons « Voir les configurations » et « Vérifier ma configuration » :
  // utiles si l'assistant oublie d'écrire son repère
  function requestResult(action: ChatAction) {
    if (pending !== null || saved.id === "") return;
    // Dernière vraie réponse de l'assistant (une proposition n'est pas dans l'historique du back)
    const last = messages.findLast((message) => message.from === "assistant" && !message.configs);
    void askResult(action, saved.id, last?.text ?? "", start());
  }

  function restart() {
    current.current?.abort();
    // Si le back ne répond pas, tant pis : la prochaine conversation aura un autre identifiant
    if (saved.id !== "") deleteConversation(saved.id).catch(() => undefined);
    setSaved(NO_CHAT);
    setMessages([]);
    setStreaming("");
    setPending(null);
    setError("");
    setDraft("");
  }

  return {
    mode: saved.mode,
    chooseMode: (mode: ChatMode | null) => setSaved((previous) => ({ ...previous, mode })),
    messages,
    streaming,
    pending,
    restoring,
    error,
    draft,
    setDraft,
    send,
    requestResult,
    restart,
  };
}

export type Chat = ReturnType<typeof useChat>;
