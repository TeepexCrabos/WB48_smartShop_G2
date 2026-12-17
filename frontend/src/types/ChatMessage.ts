import type { Product } from "./Product.ts";

// Un message de la conversation avec l'assistant
export interface ChatMessage {
  from: "user" | "assistant";
  text: string;
  products?: Product[]; // PC proposés par l'assistant (affichés sous le texte)
}
