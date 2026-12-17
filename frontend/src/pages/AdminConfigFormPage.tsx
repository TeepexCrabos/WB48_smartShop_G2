import { useEffect, useState, type FormEvent } from "react";
import { Link, useNavigate, useParams } from "react-router";
import ApiMessage from "../components/ApiMessage.tsx";
import AdminLayout from "../components/AdminLayout.tsx";
import { api, ApiError } from "../data/api.ts";
import type { ConfigAdmin, PieceAdmin } from "../data/adminTypes.ts";
import { TYPE_PIECE_LABELS, USAGE_LABELS, type TypePiece, type Usage } from "../data/types.ts";
import { formatPrice } from "../rules/format.ts";

const USAGES = Object.keys(USAGE_LABELS) as Usage[];

// Une liste déroulante par type de pièce, avec le nom du champ envoyé au back
const PIECE_SLOTS: { type: TypePiece; field: string; optional?: boolean }[] = [
  { type: "PROCESSEUR", field: "idProcesseur" },
  { type: "CARTE_MERE", field: "idCarteMere" },
  { type: "MEMOIRE", field: "idMemoire" },
  { type: "CARTE_GRAPHIQUE", field: "idCarteGraphique", optional: true },
  { type: "ALIMENTATION", field: "idAlimentation" },
  { type: "BOITIER", field: "idBoitier" },
  { type: "REFROIDISSEMENT", field: "idRefroidissement" },
  { type: "STOCKAGE", field: "idStockage" },
];

// Valeurs du formulaire : tout en texte, comme les champs de saisie
type ConfigValues = Record<string, string>;

const EMPTY_VALUES: ConfigValues = {
  nom: "",
  description: "",
  usagePrincipal: "",
  image: "",
  fraisMontage: "",
  note: "",
  promoPourcentage: "",
  promoDebut: "",
  promoFin: "",
  ...Object.fromEntries(PIECE_SLOTS.map((slot) => [slot.field, ""])),
};

// Nombre affiché à la française dans un champ : 69 → « 69,00 », 4.5 → « 4,5 ».
// « == null » couvre null et undefined (champ absent : le back n'envoie pas les champs vides).
function numberToText(value: number | null | undefined, decimals: number): string {
  return value == null ? "" : value.toFixed(decimals).replace(".", ",");
}

// Texte saisi → nombre (virgule acceptée) ; vide → null
function textToNumber(text: string): number | null {
  const cleaned = text.trim().replace(",", ".");
  return cleaned === "" ? null : Number(cleaned);
}

// Configuration reçue du back → valeurs du formulaire
function configToValues(config: ConfigAdmin): ConfigValues {
  const values: ConfigValues = {
    nom: config.nom,
    description: config.description ?? "",
    usagePrincipal: config.usagePrincipal,
    image: config.image ?? "",
    fraisMontage: numberToText(config.fraisMontage, 2),
    note: numberToText(config.note, 1),
    promoPourcentage: config.promoPourcentage == null ? "" : String(config.promoPourcentage),
    promoDebut: config.promoDebut ?? "",
    promoFin: config.promoFin ?? "",
  };
  for (const slot of PIECE_SLOTS) {
    const id = (config as unknown as Record<string, number | null | undefined>)[slot.field];
    values[slot.field] = id == null ? "" : String(id);
  }
  return values;
}

// Valeurs du formulaire → corps envoyé au back (POST ou PUT). Le prix n'est jamais envoyé.
function toPayload(values: ConfigValues): Record<string, unknown> {
  const payload: Record<string, unknown> = {
    nom: values.nom.trim(),
    description: values.description.trim() || null,
    usagePrincipal: values.usagePrincipal || null,
    image: values.image.trim() || null,
    fraisMontage: textToNumber(values.fraisMontage),
    note: textToNumber(values.note),
    promoPourcentage: textToNumber(values.promoPourcentage),
    promoDebut: values.promoDebut || null,
    promoFin: values.promoFin || null,
  };
  for (const slot of PIECE_SLOTS) payload[slot.field] = textToNumber(values[slot.field]);
  return payload;
}

// Message d'erreur du back → une ligne par erreur.
// Saisie : plusieurs messages séparés par « ; ».
// Compatibilité (R1 à R8) : « Configuration incompatible : » puis une phrase par règle.
function splitErrors(message: string): string[] {
  const prefix = "Configuration incompatible : ";
  if (message.startsWith(prefix)) {
    const rules = message.slice(prefix.length).split(/(?<=\.)\s+(?=[A-ZÀ-Ý])/);
    return ["Configuration incompatible :", ...rules.map((rule) => `• ${rule}`)];
  }
  return message.split(" ; ");
}

// Administration : formulaire d'une configuration.
//   « /admin/configs/nouvelle/ » : création (POST /api/admin/configs/)
//   « /admin/configs/:id/ »      : modification (PUT /api/admin/configs/{id}/)
// Le back vérifie les règles de compatibilité R1 à R8 : en cas d'erreur, rien n'est
// enregistré et le formulaire reste rempli.
export default function AdminConfigFormPage() {
  const { id } = useParams();
  const isNew = id === undefined;
  const navigate = useNavigate();

  const [pieces, setPieces] = useState<PieceAdmin[] | null>(null);
  const [values, setValues] = useState<ConfigValues | null>(isNew ? EMPTY_VALUES : null);
  const [configName, setConfigName] = useState("");
  const [loadError, setLoadError] = useState<ApiError | null>(null);
  const [sending, setSending] = useState(false);
  const [errors, setErrors] = useState<string[]>([]);

  // Pièces (pour les listes) et configuration à modifier, chargées en même temps
  useEffect(() => {
    let ignore = false;
    Promise.all([
      api<PieceAdmin[]>("/admin/pieces/"),
      isNew ? Promise.resolve(null) : api<ConfigAdmin>(`/admin/configs/${id}/`),
    ])
      .then(([pieceList, config]) => {
        if (ignore) return;
        setPieces(pieceList);
        if (config) {
          setValues(configToValues(config));
          setConfigName(config.nom);
        }
      })
      .catch((error: unknown) => {
        if (ignore) return;
        const apiError = error instanceof ApiError ? error : new ApiError(0, String(error));
        setLoadError(apiError.status === 404 ? new ApiError(404, "Cette configuration n'existe pas.") : apiError);
      });
    return () => {
      ignore = true;
    };
  }, [id, isNew]);

  function setField(name: string, value: string) {
    if (!values) return;
    setValues({ ...values, [name]: value });
    setErrors([]);
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!values) return;
    setSending(true);
    setErrors([]);
    try {
      const saved = await api<ConfigAdmin>(isNew ? "/admin/configs/" : `/admin/configs/${id}/`, {
        method: isNew ? "POST" : "PUT",
        body: toPayload(values),
      });
      navigate("/admin/configs/", {
        state: {
          notice: `« ${saved.nom} » ${isNew ? "créée" : "enregistrée"} (prix total : ${formatPrice(saved.prixTotal)}).`,
        },
      });
    } catch (error) {
      setErrors(splitErrors(error instanceof Error ? error.message : String(error)));
      setSending(false);
    }
  }

  // Pièces proposées pour un type : celles qui ne sont pas supprimées, plus la pièce
  // déjà choisie si elle a été supprimée entre-temps (pour la montrer, marquée « supprimée »)
  function optionsFor(type: TypePiece, selectedId: string): PieceAdmin[] {
    return (pieces ?? [])
      .filter((piece) => piece.type === type && (!piece.supprime || String(piece.id) === selectedId))
      .sort((a, b) => a.nom.localeCompare(b.nom));
  }

  // Prix indicatif : pièces choisies + frais de montage (le back fait le même calcul, RG13)
  const chosen = values
    ? PIECE_SLOTS.map((slot) => pieces?.find((p) => String(p.id) === values[slot.field])).filter(
        (piece): piece is PieceAdmin => piece !== undefined,
      )
    : [];
  const assembly = values ? (textToNumber(values.fraisMontage) ?? 0) : 0;
  const estimate = chosen.reduce((sum, piece) => sum + piece.prix, 0) + (Number.isNaN(assembly) ? 0 : assembly);

  return (
    <AdminLayout>
      <Link to="/admin/configs/" className="admin-back">
        ← Retour aux configurations
      </Link>
      {!values || !pieces ? (
        <ApiMessage loading={loadError === null} error={loadError} />
      ) : (
        <form className="admin-form" onSubmit={handleSubmit} noValidate>
          <h2 className="admin-form-title">{isNew ? "Nouvelle configuration" : `Modifier « ${configName} »`}</h2>

          <div className="admin-grid">
            <label className="admin-field">
              Nom
              <input type="text" value={values.nom} onChange={(e) => setField("nom", e.target.value)} />
            </label>
            <label className="admin-field">
              Usage principal
              <select value={values.usagePrincipal} onChange={(e) => setField("usagePrincipal", e.target.value)}>
                <option value="">Choisir…</option>
                {USAGES.map((usage) => (
                  <option key={usage} value={usage}>
                    {USAGE_LABELS[usage]}
                  </option>
                ))}
              </select>
            </label>
            <label className="admin-field admin-field-wide">
              Description
              <textarea
                rows={3}
                value={values.description}
                onChange={(e) => setField("description", e.target.value)}
              />
            </label>
            <label className="admin-field">
              Frais de montage (€)
              <input
                type="text"
                inputMode="decimal"
                value={values.fraisMontage}
                onChange={(e) => setField("fraisMontage", e.target.value)}
              />
            </label>
            <label className="admin-field">
              Note sur 5 (facultatif, ex. 4,5)
              <input type="text" inputMode="decimal" value={values.note} onChange={(e) => setField("note", e.target.value)} />
            </label>
            <label className="admin-field admin-field-wide">
              Image (facultatif)
              <input
                type="text"
                placeholder="/images/configurations/…"
                value={values.image}
                onChange={(e) => setField("image", e.target.value)}
              />
            </label>
          </div>

          <h3 className="admin-form-subtitle">Pièces</h3>
          <div className="admin-grid">
            {PIECE_SLOTS.map((slot) => (
              <label key={slot.field} className="admin-field">
                {TYPE_PIECE_LABELS[slot.type]}
                <select value={values[slot.field]} onChange={(e) => setField(slot.field, e.target.value)}>
                  <option value="">
                    {slot.optional ? "Aucune (partie graphique du processeur)" : "Choisir…"}
                  </option>
                  {optionsFor(slot.type, values[slot.field]).map((piece) => (
                    <option key={piece.id} value={piece.id}>
                      {piece.nom} · {formatPrice(piece.prix)}
                      {piece.supprime ? " (supprimée)" : ""}
                    </option>
                  ))}
                </select>
              </label>
            ))}
          </div>
          <p className="admin-estimate">
            Prix total calculé : <strong>{formatPrice(estimate)}</strong> (pièces + frais de montage). Il n'est
            jamais saisi : le back le recalcule à chaque changement de prix d'une pièce.
          </p>

          <h3 className="admin-form-subtitle">Promotion (facultative : les trois champs, ou aucun)</h3>
          <div className="admin-grid admin-grid-3">
            <label className="admin-field">
              Réduction (%)
              <input
                type="text"
                inputMode="numeric"
                value={values.promoPourcentage}
                onChange={(e) => setField("promoPourcentage", e.target.value)}
              />
            </label>
            <label className="admin-field">
              Début
              <input type="date" value={values.promoDebut} onChange={(e) => setField("promoDebut", e.target.value)} />
            </label>
            <label className="admin-field">
              Fin
              <input type="date" value={values.promoFin} onChange={(e) => setField("promoFin", e.target.value)} />
            </label>
          </div>

          {errors.length > 0 && (
            <ul className="form-error admin-errors" role="alert">
              {errors.map((message) => (
                <li key={message}>{message}</li>
              ))}
            </ul>
          )}

          <div className="admin-form-actions">
            <button type="submit" className="button button-primary" disabled={sending}>
              {sending ? "Enregistrement…" : isNew ? "Créer la configuration" : "Enregistrer"}
            </button>
            <Link to="/admin/configs/" className="button button-secondary">
              Annuler
            </Link>
          </div>
        </form>
      )}
    </AdminLayout>
  );
}
