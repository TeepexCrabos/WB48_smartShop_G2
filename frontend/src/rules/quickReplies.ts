// ============================================================================
// Réponses rapides du mode guidé : des boutons sous la question de l'assistant.
// L'assistant écrit ses questions avec ses propres mots : on reconnaît la question grâce à
// un mot-clé. Si on ne la reconnaît pas, aucun bouton : le client écrit sa réponse.
// Les questions sont dans le prompt du back (prompts/guide.st) : 4 depuis le 18/12. Les mots-clés des anciennes restent, sans gêner.
// ============================================================================

export interface QuickReply {
  label: string; // texte du bouton
  text: string;  // message envoyé à l'assistant
}

// Bouton qui envoie son propre texte
const same = (label: string): QuickReply => ({ label, text: label });

export const USAGE_REPLIES: QuickReply[] = [
  { label: "Jeu", text: "Je veux un PC surtout pour jouer." },
  { label: "Stream", text: "Je veux un PC surtout pour jouer et streamer." },
  { label: "Montage ou 3D", text: "Je veux un PC surtout pour le montage vidéo ou le rendu 3D." },
  { label: "Bureautique", text: "Je veux un PC surtout pour la bureautique." },
  { label: "Polyvalent", text: "Je veux un PC polyvalent." },
];

// L'ordre compte : le premier mot-clé trouvé gagne
const QUESTIONS: { keyword: RegExp; replies: QuickReply[] }[] = [
  {
    keyword: /budget/i,
    replies: ["Moins de 800 €", "800 à 1 200 €", "1 200 à 2 000 €", "Plus de 2 000 €"].map((label) => ({
      label,
      text: `Budget : ${label.toLowerCase()}`,
    })),
  },
  {
    keyword: /écran|résolution/i,
    replies: [
      "1080p, 60 Hz",
      "1080p, 144 Hz et plus",
      "1440p, 60 Hz",
      "1440p, 144 Hz et plus",
      "4K, 60 Hz",
      "4K, 144 Hz et plus",
      "Je ne sais pas",
    ].map(same),
  },
  { keyword: /stockage/i, replies: ["500 Go", "1 To", "2 To et plus"].map(same) },
  { keyword: /préférence|silencieux|rgb/i, replies: ["Silencieux", "RGB", "Wi-Fi intégré", "Aucune préférence"].map(same) },
  { keyword: /évolu/i, replies: ["Oui", "Non", "Je ne sais pas"].map(same) },
  { keyword: /taille|boîtier/i, replies: ["Compacte (ITX)", "Moyenne (mATX)", "Grande (ATX)", "Peu importe"].map(same) },
  { keyword: /quels? (jeux|logiciels?)/i, replies: [{ label: "Passer cette question", text: "Je passe cette question." }] },
  { keyword: /servir|usage/i, replies: USAGE_REPLIES },
];

// Boutons à afficher sous la dernière réponse de l'assistant
export function quickReplies(answer: string): QuickReply[] {
  // Seule la dernière phrase en « ? » compte : le reste rappelle souvent les réponses précédentes
  const question = answer.match(/[^.!?\n]*\?/g)?.at(-1);
  if (!question) return [];
  return QUESTIONS.find(({ keyword }) => keyword.test(question))?.replies ?? [];
}
