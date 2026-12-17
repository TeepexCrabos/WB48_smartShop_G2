import { useState } from "react";
import ChatMessages from "./ChatMessages.tsx";
import type { ChatMessage } from "../data/ChatMessage.ts";
import type { ConfigResume } from "../data/types.ts";
import { buildAnswer, describeCriteria, type Criteria } from "../rules/recommend.ts";

interface GuidedModeChatProps {
  catalogue: ConfigResume[]; // toutes les tours du catalogue, lues dans le back
}

// Une question du mode guidé et ses réponses possibles.
// Chaque réponse complète les critères de recherche (criteria).
interface Question {
  key: "usage" | "resolution" | "budget";
  text: string;
  options: { label: string; criteria: Criteria }[];
}

// Questions proposées (à valider avec le groupe : elles se changent ici)
const QUESTIONS: Question[] = [
  {
    key: "usage",
    text: "Pour quoi utiliserez-vous surtout ce PC ?",
    options: [
      { label: "Jeux vidéo", criteria: { usage: "jeu" } },
      { label: "Création (montage, 3D, streaming)", criteria: { usage: "creation" } },
      { label: "Bureautique et études", criteria: { usage: "bureautique" } },
      { label: "Un peu de tout", criteria: { usage: "polyvalent" } },
    ],
  },
  {
    // Posée seulement pour le jeu (voir nextQuestion)
    key: "resolution",
    text: "Sur quel écran jouez-vous ?",
    options: [
      { label: "Full HD (1080p)", criteria: { resolution: "1080p" } },
      { label: "QHD (1440p)", criteria: { resolution: "1440p" } },
      { label: "4K", criteria: { resolution: "4K" } },
      { label: "Je ne sais pas", criteria: {} },
    ],
  },
  {
    key: "budget",
    text: "Quel est votre budget ?",
    options: [
      { label: "Moins de 800 €", criteria: { maxBudget: 800 } },
      { label: "De 800 à 1 200 €", criteria: { minBudget: 800, maxBudget: 1200 } },
      { label: "De 1 200 à 2 000 €", criteria: { minBudget: 1200, maxBudget: 2000 } },
      { label: "Plus de 2 000 €", criteria: { minBudget: 2000 } },
    ],
  },
];

// Prochaine question à poser, ou undefined s'il n'y en a plus
function nextQuestion(answeredKeys: string[], criteria: Criteria): Question | undefined {
  return QUESTIONS.find(
    (question) =>
      !answeredKeys.includes(question.key) &&
      // La question sur l'écran n'a de sens que pour le jeu
      (question.key !== "resolution" || criteria.usage === "jeu"),
  );
}

// Conversation de départ : présentation puis première question
const START: ChatMessage[] = [
  {
    from: "assistant",
    text: "Je vais vous poser quelques questions pour trouver la tour qu’il vous faut.",
  },
  { from: "assistant", text: QUESTIONS[0].text },
];

// Mode « Je cherche une config adaptée… » : questions à choix, puis propositions.
export default function GuidedModeChat({ catalogue }: GuidedModeChatProps) {
  const [messages, setMessages] = useState<ChatMessage[]>(START);
  const [criteria, setCriteria] = useState<Criteria>({});
  const [answeredKeys, setAnsweredKeys] = useState<string[]>([]);

  // Question en attente de réponse (undefined quand c'est terminé)
  const question = nextQuestion(answeredKeys, criteria);

  function answer(label: string, optionCriteria: Criteria) {
    if (!question) return;

    // On ajoute la réponse aux critères et on note la question comme répondue
    const newCriteria = { ...criteria, ...optionCriteria };
    const newKeys = [...answeredKeys, question.key];
    const newMessages: ChatMessage[] = [...messages, { from: "user", text: label }];

    const next = nextQuestion(newKeys, newCriteria);
    if (next) {
      newMessages.push({ from: "assistant", text: next.text });
    } else {
      // Plus de question : on montre la demande construite, puis les propositions
      newMessages.push({
        from: "assistant",
        text: `Voici votre demande : « Je cherche un PC pour : ${describeCriteria(newCriteria).join(", ")}. »`,
      });
      newMessages.push(buildAnswer(catalogue, newCriteria));
    }

    setCriteria(newCriteria);
    setAnsweredKeys(newKeys);
    setMessages(newMessages);
  }

  function restart() {
    setMessages(START);
    setCriteria({});
    setAnsweredKeys([]);
  }

  return (
    <div className="chat-panel">
      <ChatMessages messages={messages} />

      {/* Réponses possibles à la question en cours, ou bouton pour recommencer */}
      <div className="chat-options">
        {question ? (
          question.options.map((option) => (
            <button
              key={option.label}
              className="button button-secondary button-small"
              onClick={() => answer(option.label, option.criteria)}
            >
              {option.label}
            </button>
          ))
        ) : (
          <button className="button button-primary button-small" onClick={restart}>
            Recommencer
          </button>
        )}
      </div>
    </div>
  );
}
