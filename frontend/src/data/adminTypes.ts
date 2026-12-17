// Types des réponses de l'API d'administration (/api/admin/...), réservée au rôle ADMIN.
// Mêmes noms de champs que les DTO du back (dossier dtos/admin), en français.
// Référence : fiche « Actions de l'administrateur » de l'équipe

import type { TypePiece } from "./types.ts";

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
