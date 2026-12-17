import { currentPrice, type ConfigResume, type Usage as BackUsage } from "../data/types.ts";
import type { ChatMessage } from "../data/ChatMessage.ts";
import { formatPrice } from "./format.ts";

// ============================================================================
// Choix des PC proposés par le ChatBot : version SIMULÉE, sans IA.
// Plus tard, l'IA du back (Spring AI + Ollama) remplacera ce fichier.
// Règle du projet : on ne propose que des PC du catalogue.
// ============================================================================

export type Usage = "jeu" | "creation" | "bureautique" | "polyvalent";
export type Resolution = "1080p" | "1440p" | "4K";

// Ce que l'on a compris de la demande du client (tout est facultatif)
export interface Criteria {
  usage?: Usage;
  resolution?: Resolution;
  minBudget?: number;
  maxBudget?: number;
}

// Nombre de PC proposés dans une réponse
const MAX_RESULTS = 3;

// Libellés affichés au client pour chaque usage
const USAGE_LABELS: Record<Usage, string> = {
  jeu: "jeu vidéo",
  creation: "création (montage, 3D, streaming)",
  bureautique: "bureautique et études",
  polyvalent: "usage polyvalent",
};

// ----------------------------------------------------------------------------
// Lecture d'une demande écrite (mode « Je sais ce dont j'ai besoin »)
// On cherche simplement des mots-clés : c'est volontairement basique.
// ----------------------------------------------------------------------------
export function parseRequest(text: string): Criteria {
  // Minuscules, apostrophe droite, et « 1 500 » écrit « 1500 » pour lire les montants
  const lower = text
    .toLowerCase()
    .replace(/’/g, "'")
    .replace(/(\d)[\s\u00A0.](?=\d{3}\b)/g, "$1");
  const criteria: Criteria = {};

  // Définition de l'écran
  if (/4k|2160p/.test(lower)) criteria.resolution = "4K";
  else if (/1440|qhd|2k\b/.test(lower)) criteria.resolution = "1440p";
  else if (/1080|full ?hd|fhd/.test(lower)) criteria.resolution = "1080p";

  // Usage principal
  const creation = /montage|cr[ée]ation|3d|stream|photo|graphisme|rendu/.test(lower);
  const game = /jeu|jouer|gaming|gamer|fps/.test(lower);
  if (creation) criteria.usage = "creation";
  else if (game || criteria.resolution) criteria.usage = "jeu";
  else if (/polyvalent|un peu de tout|tout faire/.test(lower)) criteria.usage = "polyvalent";
  else if (/bureautique|[ée]tude|internet|travail/.test(lower)) criteria.usage = "bureautique";

  // Budget : montants suivis de « € » ou « euros », écrits après « budget »,
  // ou fourchette « entre 1000 et 1500 » (le premier montant n'a pas toujours de « € »)
  const amounts: number[] = [];
  for (const match of lower.matchAll(/(\d{3,5})\s*(€|euros?)/g)) amounts.push(Number(match[1]));
  const afterBudget = lower.match(/budget\D{0,15}(\d{3,5})/);
  if (afterBudget) amounts.push(Number(afterBudget[1]));
  const range = lower.match(/entre\s*(\d{3,5})\D{0,10}et\s*(\d{3,5})/);
  if (range) amounts.push(Number(range[1]), Number(range[2]));
  const uniqueAmounts = [...new Set(amounts)]; // sans les doublons

  if (uniqueAmounts.length >= 2) {
    // Deux montants : le plus petit est le minimum, le plus grand le maximum
    criteria.minBudget = Math.min(...uniqueAmounts);
    criteria.maxBudget = Math.max(...uniqueAmounts);
  } else if (uniqueAmounts.length === 1) {
    // « plus de 2000 € » donne un minimum, mais pas « pas plus de 700 € » (c'est un maximum).
    // (?<!pas ) veut dire : « plus de » qui n'est pas précédé de « pas ».
    if (/((?<!pas )plus de|au moins|minimum|[àa] partir de)\s*\d/.test(lower)) {
      criteria.minBudget = uniqueAmounts[0];
    } else {
      criteria.maxBudget = uniqueAmounts[0];
    }
  }

  return criteria;
}

// Le client parle-t-il de son PC actuel ? (ex. « j'ai déjà une RTX 3060 »)
export function mentionsOwnConfig(text: string): boolean {
  const lower = text.toLowerCase().replace(/’/g, "'");
  return /ma config|mon pc|mon ordi|j'ai (un|une|d[ée]j[àa])|actuellement|ma carte|mon processeur/.test(lower);
}

// Les critères compris, en morceaux de phrase : « jeu vidéo », « écran 1440p »…
export function describeCriteria(criteria: Criteria): string[] {
  const parts: string[] = [];
  if (criteria.usage) parts.push(USAGE_LABELS[criteria.usage]);
  if (criteria.resolution) parts.push(`écran ${criteria.resolution}`);
  const { minBudget, maxBudget } = criteria;
  if (minBudget && maxBudget) parts.push(`budget de ${formatPrice(minBudget)} à ${formatPrice(maxBudget)}`);
  else if (maxBudget) parts.push(`budget de ${formatPrice(maxBudget)} maximum`);
  else if (minBudget) parts.push(`budget de plus de ${formatPrice(minBudget)}`);
  return parts;
}

// ----------------------------------------------------------------------------
// Choix des PC : chaque PC reçoit des points selon les critères,
// puis on garde les 3 meilleurs (à égalité : le mieux noté).
// Seules les informations envoyées par le back servent : usage principal, nom, prix, note.
// ----------------------------------------------------------------------------

// Usages du back qui conviennent à chaque usage demandé : 2 points pour le premier, 1 pour les suivants
const MATCHING_USAGES: Record<Usage, BackUsage[]> = {
  jeu: ["JEU", "STREAM"],
  creation: ["CREATION", "STREAM", "POLYVALENT"],
  bureautique: ["BUREAUTIQUE", "PETIT_PC", "POLYVALENT"],
  polyvalent: ["POLYVALENT", "CREATION"],
};

function score(config: ConfigResume, criteria: Criteria): number {
  let points = 0;
  // Définition de l'écran : le nom de la config l'indique souvent (ex. « Gamer 1440p »)
  if (criteria.resolution && config.nom.toLowerCase().includes(criteria.resolution.toLowerCase())) {
    points += 3;
  }
  if (criteria.usage) {
    const position = MATCHING_USAGES[criteria.usage].indexOf(config.usagePrincipal);
    if (position === 0) points += 2;
    else if (position > 0) points += 1;
    // Pour la bureautique, les moins chers d'abord
    if (criteria.usage === "bureautique") points -= currentPrice(config) / 1000;
  }
  return points;
}

// Note d'un PC pour les classements (un PC non noté passe après les autres)
const rating = (config: ConfigResume) => config.note ?? 0;

function bestConfigs(configs: ConfigResume[], criteria: Criteria): ConfigResume[] {
  // Usage demandé : on ne garde que les PC faits pour cet usage, s'il y en a
  // (mieux vaut proposer 1 bon PC que 3 dont 2 hors sujet)
  const { usage } = criteria;
  const matching = usage
    ? configs.filter((config) => MATCHING_USAGES[usage].includes(config.usagePrincipal))
    : configs;
  return [...(matching.length > 0 ? matching : configs)]
    .sort((a, b) => score(b, criteria) - score(a, criteria) || rating(b) - rating(a))
    .slice(0, MAX_RESULTS);
}

// ----------------------------------------------------------------------------
// Réponse de l'assistant : un texte et les PC proposés
// ----------------------------------------------------------------------------
export function buildAnswer(catalogue: ConfigResume[], criteria: Criteria, ownConfig = false): ChatMessage {
  // Phrase ajoutée si le client a décrit son PC actuel (analyse prévue avec l'IA)
  const ownConfigNote = ownConfig
    ? "L’analyse de votre configuration actuelle (pistes d’amélioration, compatibilité) arrivera avec l’assistant IA. En attendant, voici des tours complètes de notre catalogue. "
    : "";
  const parts = describeCriteria(criteria);

  // Une configuration incomplète (RG16) n'est jamais proposée
  const configs = catalogue.filter((config) => !config.incomplete);
  if (configs.length === 0) {
    return { from: "assistant", text: "Aucune tour n’est disponible dans le catalogue pour le moment." };
  }

  // Rien compris : on invite à préciser et on montre les mieux notés
  if (parts.length === 0) {
    const topRated = [...configs].sort((a, b) => rating(b) - rating(a)).slice(0, MAX_RESULTS);
    return {
      from: "assistant",
      text:
        ownConfigNote +
        "Je n’ai trouvé ni usage ni budget dans votre demande : précisez-les (voir « Pensez à préciser ») pour une sélection plus juste. En attendant, voici nos tours les mieux notées :",
      configs: topRated,
    };
  }

  // Budget maximum : on écarte les PC trop chers (prix remisé s'il y a une promotion)
  const { minBudget, maxBudget } = criteria;
  const underMax = maxBudget ? configs.filter((config) => currentPrice(config) <= maxBudget) : configs;
  // Budget minimum : on garde les PC qui l'atteignent, s'il y en a ;
  // sinon on garde les PC sous le maximum (mieux vaut moins cher que rien)
  const inRange = minBudget ? underMax.filter((config) => currentPrice(config) >= minBudget) : underMax;
  const inBudget = inRange.length > 0 ? inRange : underMax;

  // Aucun PC dans le budget : on le dit et on montre les moins chers
  if (inBudget.length === 0) {
    const cheapest = [...configs].sort((a, b) => currentPrice(a) - currentPrice(b)).slice(0, MAX_RESULTS);
    return {
      from: "assistant",
      text: `${ownConfigNote}Aucune tour du catalogue ne rentre dans ce budget : la moins chère coûte ${formatPrice(currentPrice(cheapest[0]))}. Voici les plus abordables :`,
      configs: cheapest,
    };
  }

  return {
    from: "assistant",
    text: `${ownConfigNote}J’ai compris : ${parts.join(", ")}. Voici les tours de notre catalogue les plus adaptées :`,
    configs: bestConfigs(inBudget, criteria),
  };
}
