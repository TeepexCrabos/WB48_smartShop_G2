import type { ConfigResume } from "./types.ts";

// Un message de la conversation avec l'assistant
export interface ChatMessage {
  from: "user" | "assistant";
  text: string;
  configs?: ConfigResume[]; // PC du catalogue proposés par l'assistant (affichés sous le texte)
  analysis?: Analysis;      // vérification de la configuration décrite par le client
}

// Encadré « Ce que j'ai vérifié » : trois listes de phrases écrites par le back
export interface Analysis {
  problemes: string[];      // règles R1 à R8 non respectées
  manquantes: string[];     // types de pièces que le client n'a pas cités
  nonVerifiables: string[]; // pièces citées mais absentes du catalogue
}
