import type { Product } from "../types/Product.ts";

// Petites fonctions d'affichage utilisées par plusieurs composants
// (cartes, accueil, fiche détaillée). Elles sont ici pour ne pas les recopier.

// Affiche un prix en euros à la française, sans centimes : 1349 -> « 1 349 € »
// On n'utilise pas toLocaleString : selon le navigateur, il écrit « 1349 € » sans espace.
// L'expression régulière ajoute une espace tous les 3 chiffres en partant de la droite.
// Les espaces sont insécables (\u00A0) : le prix n'est jamais coupé en fin de ligne.
export function formatPrice(price: number) {
  const digits = Math.round(price).toString();
  return digits.replace(/\B(?=(\d{3})+(?!\d))/g, "\u00A0") + "\u00A0€";
}

// Note à la française, avec une décimale : 4.5 -> « 4,5 »
export function formatRating(rating: number) {
  return rating.toFixed(1).replace(".", ",");
}

// Pourcentage de réduction, arrondi : 999 € -> 799 € donne « -20 % »
// Renvoie undefined si le PC n'est pas en promotion.
export function discountLabel(product: Product) {
  if (!product.oldPrice) return undefined;
  const percent = Math.round(((product.oldPrice - product.price) / product.oldPrice) * 100);
  return `-${percent}\u00A0%`;
}
