// Forme des données renvoyées par le back (les DTO Java du dossier backend/.../dtos).
// Les noms des champs sont ceux du JSON envoyé par le back : ils sont en français
// et ne doivent pas être renommés ici, sinon les valeurs n'arriveraient pas.

// Usage principal d'une configuration (enum UsagePrincipal du back, RG14)
export type Usage = "JEU" | "STREAM" | "CREATION" | "BUREAUTIQUE" | "PETIT_PC" | "POLYVALENT";

// Libellés affichés au client : les mêmes que dans l'enum du back
export const USAGE_LABELS: Record<Usage, string> = {
  JEU: "Jeu",
  STREAM: "Jeu et stream",
  CREATION: "Création",
  BUREAUTIQUE: "Bureautique",
  PETIT_PC: "Petit PC",
  POLYVALENT: "Polyvalent",
};

// Type d'une pièce (enum TypePiece du back, RG5)
export type TypePiece =
  | "PROCESSEUR"
  | "CARTE_MERE"
  | "MEMOIRE"
  | "CARTE_GRAPHIQUE"
  | "ALIMENTATION"
  | "BOITIER"
  | "REFROIDISSEMENT"
  | "STOCKAGE";

export const TYPE_PIECE_LABELS: Record<TypePiece, string> = {
  PROCESSEUR: "Processeur",
  CARTE_MERE: "Carte mère",
  MEMOIRE: "Mémoire",
  CARTE_GRAPHIQUE: "Carte graphique",
  ALIMENTATION: "Alimentation",
  BOITIER: "Boîtier",
  REFROIDISSEMENT: "Refroidissement",
  STOCKAGE: "Stockage",
};

// Miniature d'une configuration (ConfigResumeDto) : boutique, accueil, panier, liste de souhaits
export interface ConfigResume {
  id: number;
  nom: string;
  image: string | null;        // adresse de l'image, ex. « /images/configurations/gamer-1080p.webp »
  usagePrincipal: Usage;
  nomCarteGraphique: string;   // nom de la carte graphique, ou « Graphique intégré »
  prixTotal: number;           // prix normal : pièces + frais de montage (RG13)
  prixRemise: number | null;   // prix avec la promotion, null sans promotion en cours
  promoPourcentage: number | null;
  note: number | null;         // note sur 5, null si elle n'est pas notée
  incomplete: boolean;         // une pièce n'est plus disponible (RG16) : ni panier, ni liste
}

// Pièce d'une configuration (PieceDto)
export interface Piece {
  id: number;
  type: TypePiece;
  nom: string;
  marque: string;
  prix: number;
  caracteristiques: Record<string, string>; // libellé -> valeur, ex. « Socket » -> « AM5 »
}

// Fiche complète d'une configuration (ConfigDetailDto) : la miniature, plus le détail
export interface ConfigDetail extends ConfigResume {
  description: string;
  fraisMontage: number; // déjà compris dans prixTotal
  nbVentes: number;     // nombre de commandes validées (RG15)
  pieces: Piece[];      // toujours dans le même ordre
}

// Une page de résultats (PagedModel de Spring) : GET /api/configs?page=0&size=6
export interface Page<T> {
  content: T[];
  page: {
    size: number;
    number: number; // numéro de la page, à partir de 0
    totalElements: number;
    totalPages: number;
  };
}

// Réponse de POST /api/auth/login (TokenDto)
export interface TokenResponse {
  token: string;
  type: string;       // « Bearer »
  expireDans: number; // durée de validité du jeton, en secondes
  login: string;      // l'e-mail du compte
  prenom: string;
  role: "CLIENT" | "ADMIN";
}

// Panier du client connecté (GET /api/panier/). Le back le garde en base (RG18 : c'est
// une commande au statut PANIER) et renvoie le total au prix actuel (RG20).
export interface Panier {
  lignes: ConfigResume[]; // incomplete est vrai aussi pour une configuration retirée de la vente
  total: number;
}

// Commande validée (POST /api/panier/valider/ et GET /api/commandes/)
export interface Commande {
  id: number;
  dateValidation: string; // date au format AAAA-MM-JJ
  lignes: { idConfiguration: number; nomConfiguration: string; prixUnitairePaye: number }[];
  total: number;
}

// Prix à payer : le prix remisé s'il y a une promotion en cours, sinon le prix normal
export function currentPrice(config: ConfigResume): number {
  return config.prixRemise ?? config.prixTotal;
}
