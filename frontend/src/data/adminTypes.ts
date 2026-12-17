// Types des réponses de l'API d'administration (/api/admin/...), réservée au rôle ADMIN.
// Mêmes noms de champs que les DTO du back (dossier dtos/admin), en français.
// Fiche de référence : frontend/resources/api-admin-front.md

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
