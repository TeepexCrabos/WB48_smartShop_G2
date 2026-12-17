// Types des réponses de l'API d'administration (/api/admin/...), réservée au rôle ADMIN.
// Mêmes noms de champs que les DTO du back (dossier dtos/admin), en français.
// Référence : fiche « Actions de l'administrateur » de l'équipe

import type { TypePiece, Usage } from "./types.ts";

// Une ligne d'une commande : le PC acheté et le prix payé ce jour-là
export interface LigneCommande {
  idConfiguration: number;
  nomConfiguration: string;
  prixUnitairePaye: number; // ne change plus, même si le prix du PC change ensuite
}

// Commande validée (GET /api/admin/commandes/), les plus récentes d'abord
export interface CommandeAdmin {
  id: number;
  client: string;         // e-mail du client
  dateValidation: string; // date au format AAAA-MM-JJ
  lignes: LigneCommande[];
  total: number;
}

// Compte utilisateur (GET /api/admin/utilisateurs/), jamais le mot de passe
export interface UtilisateurAdmin {
  id: number;
  nom: string;
  prenom: string;
  email: string;
  role: "CLIENT" | "ADMIN";
  actif: boolean; // false : le compte ne peut plus se connecter
}

// Élément d'une liste fixe du back : marque ou socket (GET /api/admin/marques/ et /sockets/)
export interface Reference {
  id: number;
  libelle: string;
}

// Pièce vue par l'admin (GET /api/admin/pieces/). Un seul objet pour les 8 types :
// seuls les champs du type de la pièce sont remplis, les autres valent null.
export interface PieceAdmin {
  id: number;
  type: TypePiece;
  nom: string;
  prix: number;
  image: string | null;
  idMarque: number;
  marque: string;        // nom de la marque (ajouté par le back)
  supprime: boolean;     // suppression logique : la pièce peut être restaurée
  idSocket: number | null;
  socket: string | null; // libellé du socket (ajouté par le back)
  idsSockets: number[] | null; // refroidissement : sockets compatibles
  // Les autres caractéristiques (tdpW, nbCoeurs, typeMemoire...) : voir data/pieceFields.ts
  [champ: string]: unknown;
}

// Réponse à la suppression d'une pièce (DELETE /api/admin/pieces/{id}/)
export interface SuppressionPiece {
  idPiece: number;
  nbConfigurationsIncompletes: number; // configurations qui deviennent incomplètes (RG16)
}

// Configuration vue par l'admin (GET /api/admin/configs/), supprimées comprises.
// Le prix n'est jamais saisi : le back calcule prixTotal (pièces + frais de montage).
// Attention : le back n'envoie pas les champs vides. Une configuration sans note n'a
// pas de champ « note » du tout (undefined), d'où les « ? » ci-dessous.
export interface ConfigAdmin {
  id: number;
  nom: string;
  description?: string | null;
  usagePrincipal: Usage;
  image?: string | null;
  fraisMontage: number;
  note?: number | null;             // 0 à 5, une décimale
  promoPourcentage?: number | null; // promotion : les trois champs, ou aucun
  promoDebut?: string | null;       // date AAAA-MM-JJ
  promoFin?: string | null;
  idProcesseur: number;
  idCarteMere: number;
  idMemoire: number;
  idCarteGraphique?: number | null; // facultative si le processeur a une partie graphique
  idAlimentation: number;
  idBoitier: number;
  idRefroidissement: number;
  idStockage: number;
  prixTotal: number;
  incomplete: boolean; // une de ses pièces est supprimée (RG16)
  supprime: boolean;   // suppression logique : peut être restaurée
}
