import type { TypePiece } from "./types.ts";

// ============================================================================
// Champs propres à chaque type de pièce, pour le formulaire de l'admin.
// Le back attend un seul objet pour les 8 types : on n'envoie que les champs du
// type choisi (les autres restent absents). Noms des champs : ceux du back.
// Référence : fiche « Actions de l'administrateur » de l'équipe (section 2, Pièces)
// ============================================================================

// Valeurs d'un formulaire : texte (champs de saisie et listes), case cochée (oui / non),
// ou liste d'identifiants (cases à cocher des sockets d'un refroidissement)
export type FormValue = string | boolean | number[];
export type FormValues = Record<string, FormValue>;

// Sorte de champ, qui décide de l'affichage et de la conversion avant l'envoi
//   int : nombre entier · decimal : nombre à virgule · text : texte libre
//   bool : case à cocher · choice : liste de valeurs fixes (options)
//   socket : liste des sockets du back · sockets : cases à cocher des sockets du back
type FieldKind = "int" | "decimal" | "text" | "bool" | "choice" | "socket" | "sockets";

export interface PieceField {
  name: string;   // nom du champ dans le back, ex. « tdpW »
  label: string;  // libellé affiché, ex. « TDP (W) »
  kind: FieldKind;
  options?: { value: string; label: string }[]; // pour « choice »
  // Champ affiché seulement dans certains cas (ex. hauteur seulement pour un ventirad)
  showIf?: (values: FormValues) => boolean;
}

// Listes fixes du back (valeur envoyée → libellé affiché)
const MEMORY_TYPES = [
  { value: "DDR4", label: "DDR4" },
  { value: "DDR5", label: "DDR5" },
];
const FORMATS = [
  { value: "ITX", label: "ITX" },
  { value: "MATX", label: "mATX" },
  { value: "ATX", label: "ATX" },
];
const COOLING_TYPES = [
  { value: "AIR", label: "Ventirad" },
  { value: "WATERCOOLING", label: "Watercooling" },
];
const STORAGE_TYPES = [
  { value: "NVME", label: "SSD NVMe" },
  { value: "SATA", label: "SSD SATA" },
  { value: "HDD", label: "Disque dur" },
];

export const PIECE_FIELDS: Record<TypePiece, PieceField[]> = {
  PROCESSEUR: [
    { name: "idSocket", label: "Socket", kind: "socket" },
    { name: "nbCoeurs", label: "Nombre de cœurs", kind: "int" },
    { name: "frequenceGhz", label: "Fréquence (GHz, ex. 4,70)", kind: "decimal" },
    { name: "tdpW", label: "TDP (W)", kind: "int" },
    { name: "supporteDdr4", label: "Supporte la DDR4", kind: "bool" },
    { name: "supporteDdr5", label: "Supporte la DDR5", kind: "bool" },
    { name: "graphiqueIntegre", label: "Partie graphique intégrée", kind: "bool" },
  ],
  CARTE_MERE: [
    { name: "idSocket", label: "Socket", kind: "socket" },
    { name: "chipset", label: "Chipset", kind: "text" },
    { name: "format", label: "Format", kind: "choice", options: FORMATS },
    { name: "typeMemoire", label: "Type de mémoire", kind: "choice", options: MEMORY_TYPES },
    { name: "nbSlotsRam", label: "Emplacements mémoire", kind: "int" },
    { name: "ramMaxGo", label: "Mémoire maximale (Go)", kind: "int" },
  ],
  MEMOIRE: [
    { name: "typeMemoire", label: "Type de mémoire", kind: "choice", options: MEMORY_TYPES },
    { name: "capaciteTotaleGo", label: "Capacité totale (Go)", kind: "int" },
    { name: "nbBarrettes", label: "Nombre de barrettes", kind: "int" },
    { name: "frequenceMhz", label: "Fréquence (MHz)", kind: "int" },
  ],
  CARTE_GRAPHIQUE: [
    { name: "vramGo", label: "Mémoire vidéo (Go)", kind: "int" },
    { name: "longueurMm", label: "Longueur (mm)", kind: "int" },
    { name: "tdpW", label: "TDP (W)", kind: "int" },
    { name: "alimRecommandeeW", label: "Alimentation recommandée (W)", kind: "int" },
  ],
  ALIMENTATION: [
    { name: "puissanceW", label: "Puissance (W)", kind: "int" },
    { name: "certification", label: "Certification (ex. 80+ Gold)", kind: "text" },
  ],
  BOITIER: [
    { name: "formatMax", label: "Format maximal de carte mère", kind: "choice", options: FORMATS },
    { name: "longueurGpuMaxMm", label: "Longueur max. de carte graphique (mm)", kind: "int" },
    { name: "hauteurVentiradMaxMm", label: "Hauteur max. de ventirad (mm)", kind: "int" },
    { name: "radiateurMaxMm", label: "Radiateur max. (mm)", kind: "int" },
  ],
  REFROIDISSEMENT: [
    { name: "typeRefroidissement", label: "Type", kind: "choice", options: COOLING_TYPES },
    {
      name: "hauteurMm",
      label: "Hauteur (mm)",
      kind: "int",
      showIf: (values) => values.typeRefroidissement === "AIR",
    },
    {
      name: "tailleRadiateurMm",
      label: "Taille du radiateur (mm)",
      kind: "int",
      showIf: (values) => values.typeRefroidissement === "WATERCOOLING",
    },
    { name: "idsSockets", label: "Sockets compatibles", kind: "sockets" },
  ],
  STOCKAGE: [
    { name: "typeStockage", label: "Type", kind: "choice", options: STORAGE_TYPES },
    { name: "capaciteGo", label: "Capacité (Go)", kind: "int" },
  ],
};

// Champs du type choisi qui sont affichés (en tenant compte de showIf)
export function visibleFields(type: TypePiece, values: FormValues): PieceField[] {
  return PIECE_FIELDS[type].filter((field) => !field.showIf || field.showIf(values));
}

// Valeur vide de départ pour un champ
function emptyValue(field: PieceField): FormValue {
  if (field.kind === "bool") return false;
  if (field.kind === "sockets") return [];
  return "";
}

// Formulaire vide pour une nouvelle pièce
export function emptyPieceValues(type: TypePiece): FormValues {
  const values: FormValues = { type, nom: "", prix: "", idMarque: "", image: "" };
  for (const field of PIECE_FIELDS[type]) values[field.name] = emptyValue(field);
  return values;
}

// Nombre saisi en français (« 4,70 ») ou en anglais (« 4.70 ») : virgule acceptée.
// Champ vide → null : le back affichera son message (« Le prix est obligatoire »).
// Saisie qui n'est pas un nombre → NaN, que JSON envoie comme null : même message.
function toNumber(text: string): number | null {
  const cleaned = text.trim().replace(",", ".");
  return cleaned === "" ? null : Number(cleaned);
}

// Corps envoyé au back (POST ou PUT) : champs communs + champs visibles du type
export function toPiecePayload(values: FormValues): Record<string, unknown> {
  const type = values.type as TypePiece;
  const text = (name: string) => String(values[name] ?? "").trim();
  const payload: Record<string, unknown> = {
    type,
    nom: text("nom"),
    prix: toNumber(text("prix")),
    idMarque: toNumber(text("idMarque")),
    image: text("image") || null,
  };
  for (const field of visibleFields(type, values)) {
    const value = values[field.name];
    if (field.kind === "bool" || field.kind === "sockets") {
      payload[field.name] = value;
    } else if (field.kind === "int" || field.kind === "decimal" || field.kind === "socket") {
      payload[field.name] = toNumber(String(value));
    } else {
      payload[field.name] = String(value).trim() || null;
    }
  }
  return payload;
}

// Formulaire rempli avec une pièce reçue du back (modification)
export function pieceToValues(piece: Record<string, unknown>): FormValues {
  const type = piece.type as TypePiece;
  const values: FormValues = {
    type,
    nom: String(piece.nom ?? ""),
    // Prix avec ses deux décimales, à la française : 89.9 → « 89,90 »
    prix: piece.prix === null || piece.prix === undefined ? "" : Number(piece.prix).toFixed(2).replace(".", ","),
    idMarque: piece.idMarque === null || piece.idMarque === undefined ? "" : String(piece.idMarque),
    image: String(piece.image ?? ""),
  };
  for (const field of PIECE_FIELDS[type]) {
    const value = piece[field.name];
    if (field.kind === "bool") values[field.name] = value === true;
    else if (field.kind === "sockets") values[field.name] = Array.isArray(value) ? (value as number[]) : [];
    else if (value === null || value === undefined) values[field.name] = "";
    else values[field.name] = field.kind === "decimal" ? String(value).replace(".", ",") : String(value);
  }
  return values;
}
