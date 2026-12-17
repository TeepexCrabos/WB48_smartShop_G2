import type { ConfigResume } from "./types.ts";

// Un message de la conversation avec l'assistant
export interface ChatMessage {
  from: "user" | "assistant";
  text: string;
  configs?: ConfigResume[]; // PC du catalogue proposés par l'assistant (affichés sous le texte)
}
