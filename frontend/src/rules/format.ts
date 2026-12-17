import type { ConfigResume } from "../data/types.ts";

// Petites fonctions d'affichage utilisées par plusieurs composants
// (cartes, accueil, fiche détaillée). Elles sont ici pour ne pas les recopier.

// Affiche un prix en euros à la française :
// - prix entier : sans centimes, 1349 -> « 1 349 € »
// - sinon : avec deux décimales, 1349.5 -> « 1 349,50 € »
// (le prix d'une config = pièces + frais de montage, il peut avoir des centimes : RG13)
// On n'utilise pas toLocaleString : selon le navigateur, il écrit « 1349 € » sans espace.
// L'expression régulière ajoute une espace tous les 3 chiffres en partant de la droite.
// Les espaces sont insécables (\u00A0) : le prix n'est jamais coupé en fin de ligne.
export function formatPrice(price: number) {
  // Arrondi au centime d'abord : évite d'afficher « 1 349,00 € » pour 1349.001
  const cents = Math.round(price * 100);
  const euros = Math.trunc(cents / 100);
  const euroDigits = euros.toString().replace(/\B(?=(\d{3})+(?!\d))/g, "\u00A0");
  if (cents % 100 === 0) return euroDigits + "\u00A0€";
  const centDigits = (cents % 100).toString().padStart(2, "0"); // 5 -> « 05 »
  return `${euroDigits},${centDigits}\u00A0€`;
}

// Note à la française, avec une décimale : 4.5 -> « 4,5 »
export function formatRating(rating: number) {
  return rating.toFixed(1).replace(".", ",");
}

// Pastille de réduction, ex. « -20 % », d'après le pourcentage envoyé par le back.
// Renvoie undefined si le PC n'a pas de promotion en cours.
export function discountLabel(config: ConfigResume) {
  if (config.promoPourcentage === null) return undefined;
  return `-${config.promoPourcentage}\u00A0%`;
}

// Date envoyée par le back (« 2026-12-17 ») affichée à la française : « 17/12/2026 »
export function formatDate(isoDate: string): string {
  const [year, month, day] = isoDate.split("-");
  return `${day}/${month}/${year}`;
}
