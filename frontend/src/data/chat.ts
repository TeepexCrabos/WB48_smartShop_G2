import { api, ApiError, SERVER_DOWN } from "./api.ts";
import type { Analysis } from "./ChatMessage.ts";
import type { ConfigResume } from "./types.ts";

// ============================================================================
// Appels au chatbot du back (routes publiques, sans connexion) :
//   POST   /api/chat/                   un message, réponse au fil de l'eau (streaming)
//   GET    /api/chat/{id}/historique/   conversation à réafficher après un rechargement
//   DELETE /api/chat/{id}/              nouvelle conversation
//   POST   /api/chat/proposer/          1 à 3 PC du catalogue adaptés à la conversation
//   POST   /api/chat/analyser/          vérification de la configuration décrite par le client
// ============================================================================

export type ChatMode = "GUIDE" | "LIBRE";

// Ce que l'assistant demande au site de faire après sa réponse
export type ChatAction = "proposer" | "analyser";

// Réponse de /proposer/ et de /analyser/ (qui ajoute les trois listes de l'analyse)
export interface ChatResult extends Partial<Analysis> {
  configurations: ConfigResume[];
  explication: string;
}

// Message du back relu dans l'historique
export interface HistoryMessage {
  role: "utilisateur" | "assistant";
  texte: string;
  mode: ChatMode | null;
}

// Identifiant d'une nouvelle conversation, impossible à deviner : la route est publique, et
// qui connaît l'identifiant peut lire la conversation. On n'utilise pas crypto.randomUUID(),
// absent quand le site est ouvert en http ailleurs que sur localhost (ex. http://192.168.1.20).
export function newConversationId(): string {
  const bytes = crypto.getRandomValues(new Uint8Array(16));
  return Array.from(bytes, (byte) => byte.toString(16).padStart(2, "0")).join("");
}

// L'assistant finit sa réponse par [RECHERCHE] ou [ANALYSE] quand il a tout ce qu'il faut
// (prompts guide.st et libre.st du back).
export function findAction(answer: string): ChatAction | null {
  if (/\[ANALYSE]/i.test(answer)) return "analyser";
  if (/\[RECHERCHE]/i.test(answer)) return "proposer";
  return null;
}

// Texte à afficher : sans les repères, ni un repère en train d'arriver (ex. « [RECH »)
export function cleanAnswer(answer: string): string {
  return answer.replace(/\s*\[(RECHERCHE|ANALYSE)]/gi, "").replace(/\s*\[[A-Z]*$/i, "");
}

// Texte d'un évènement du flux. Spring écrit « data: » avec un espace (vérifié par ChatTests
// dans le back) : on enlève cet espace, et lui seul, car le suivant vient du modèle. Plusieurs
// lignes « data: » dans un même évènement sont un texte avec des retours à la ligne.
function readEvent(event: string): string {
  return event
    .split("\n")
    .filter((line) => line.startsWith("data:"))
    .map((line) => line.slice("data:".length).replace(/^ /, ""))
    .join("\n");
}

// Envoie un message et lit la réponse au fur et à mesure.
//   onText : appelée à chaque morceau, avec tout le texte reçu jusqu'ici
//   signal : permet d'arrêter la lecture (page quittée, nouvelle conversation)
// Renvoie la réponse complète, repères compris. Lance une ApiError en cas d'échec.
export async function sendMessage(
  request: { conversationId: string; mode: ChatMode; message: string },
  onText: (text: string) => void,
  signal: AbortSignal,
): Promise<string> {
  let response: Response;
  try {
    response = await fetch("/api/chat/", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(request),
      signal,
    });
  } catch {
    throw new ApiError(0, SERVER_DOWN);
  }
  if (!response.ok || !response.body) {
    throw new ApiError(response.status, (await response.text()).trim());
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder(); // octets -> texte, même si un « é » est coupé entre deux morceaux
  let waiting = ""; // début d'un évènement pas encore complet
  let answer = "";
  try {
    while (true) {
      const { done, value } = await reader.read();
      waiting += done ? decoder.decode() : decoder.decode(value, { stream: true });
      // Une ligne vide sépare deux évènements ; le dernier morceau est peut-être incomplet
      const events = waiting.split("\n\n");
      waiting = done ? "" : (events.pop() ?? "");
      for (const event of events) answer += readEvent(event);
      // IA arrêtée : le back peut finir le flux normalement, sans aucun texte. C'est un échec.
      if (done && answer.trim() === "") throw new ApiError(0, SERVER_DOWN);
      if (done) return answer;
      onText(answer);
    }
  } catch {
    // Connexion coupée pendant la réponse, ou réponse vide
    throw new ApiError(0, SERVER_DOWN);
  }
}

export function getHistory(conversationId: string): Promise<HistoryMessage[]> {
  return api<HistoryMessage[]>(`/chat/${conversationId}/historique/`);
}

export function deleteConversation(conversationId: string): Promise<void> {
  return api<void>(`/chat/${conversationId}/`, { method: "DELETE" });
}

// Peut durer plusieurs dizaines de secondes (deux appels au modèle pour l'analyse)
export function runAction(action: ChatAction, conversationId: string): Promise<ChatResult> {
  return api<ChatResult>(`/chat/${action}/`, { method: "POST", body: { conversationId } });
}
