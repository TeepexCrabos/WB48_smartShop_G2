import type { Product } from "../types/Product.ts";
import type { ChatMessage } from "../types/ChatMessage.ts";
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
// ----------------------------------------------------------------------------
function score(product: Product, criteria: Criteria): number {
  const usage = product.usage.toLowerCase();
  let points = 0;
  if (criteria.resolution && usage.includes(criteria.resolution.toLowerCase())) points += 3;
  if (criteria.usage === "jeu" && usage.startsWith("jeu")) points += 2;
  if (criteria.usage === "creation" && (usage.includes("création") || usage.includes("polyvalent"))) points += 2;
  if (criteria.usage === "polyvalent" && (usage.includes("polyvalent") || usage.includes("création"))) points += 2;
  if (criteria.usage === "bureautique") {
    if (usage.includes("bureautique")) points += 2;
    points -= product.price / 1000; // pour la bureautique, les moins chers d'abord
  }
  if (criteria.minBudget && product.price >= criteria.minBudget) points += 1;
  return points;
}

function bestProducts(products: Product[], criteria: Criteria): Product[] {
  return [...products]
    .sort((a, b) => score(b, criteria) - score(a, criteria) || b.rating - a.rating)
    .slice(0, MAX_RESULTS);
}

// ----------------------------------------------------------------------------
// Réponse de l'assistant : un texte et les PC proposés
// ----------------------------------------------------------------------------
export function buildAnswer(products: Product[], criteria: Criteria, ownConfig = false): ChatMessage {
  // Phrase ajoutée si le client a décrit son PC actuel (analyse prévue avec l'IA)
  const ownConfigNote = ownConfig
    ? "L’analyse de votre configuration actuelle (pistes d’amélioration, compatibilité) arrivera avec l’assistant IA. En attendant, voici des tours complètes de notre catalogue. "
    : "";
  const parts = describeCriteria(criteria);

  // Rien compris : on invite à préciser et on montre les mieux notés
  if (parts.length === 0) {
    const topRated = [...products].sort((a, b) => b.rating - a.rating).slice(0, MAX_RESULTS);
    return {
      from: "assistant",
      text:
        ownConfigNote +
        "Je n’ai trouvé ni usage ni budget dans votre demande : précisez-les (voir « Pensez à préciser ») pour une sélection plus juste. En attendant, voici nos tours les mieux notées :",
      products: topRated,
    };
  }

  // Budget maximum : on écarte les PC trop chers
  const { maxBudget } = criteria;
  const inBudget = maxBudget ? products.filter((product) => product.price <= maxBudget) : products;

  // Aucun PC dans le budget : on le dit et on montre les moins chers
  if (inBudget.length === 0) {
    const cheapest = [...products].sort((a, b) => a.price - b.price).slice(0, MAX_RESULTS);
    return {
      from: "assistant",
      text: `${ownConfigNote}Aucune tour du catalogue ne rentre dans ce budget : la moins chère coûte ${formatPrice(cheapest[0].price)}. Voici les plus abordables :`,
      products: cheapest,
    };
  }

  return {
    from: "assistant",
    text: `${ownConfigNote}J’ai compris : ${parts.join(", ")}. Voici les tours de notre catalogue les plus adaptées :`,
    products: bestProducts(inBudget, criteria),
  };
}
