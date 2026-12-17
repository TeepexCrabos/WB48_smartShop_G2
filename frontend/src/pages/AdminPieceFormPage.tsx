import { useEffect, useState, type FormEvent } from "react";
import { Link, useNavigate, useParams } from "react-router";
import ApiMessage from "../components/ApiMessage.tsx";
import AdminLayout from "../components/AdminLayout.tsx";
import { api, ApiError } from "../data/api.ts";
import type { PieceAdmin, Reference } from "../data/adminTypes.ts";
import {
  emptyPieceValues,
  pieceToValues,
  toPiecePayload,
  visibleFields,
  type FormValue,
  type FormValues,
  type PieceField,
} from "../data/pieceFields.ts";
import { TYPE_PIECE_LABELS, type TypePiece } from "../data/types.ts";

const TYPES = Object.keys(TYPE_PIECE_LABELS) as TypePiece[];

// Administration : formulaire d'une pièce.
//   « /admin/pieces/nouvelle/ » : création (POST /api/admin/pieces/)
//   « /admin/pieces/:id/ »      : modification (PUT /api/admin/pieces/{id}/)
// Les champs affichés dépendent du type choisi. Le type ne peut plus changer
// en modification (le back le refuse) : sa liste est alors grisée.
export default function AdminPieceFormPage() {
  const { id } = useParams();
  const isNew = id === undefined;
  const navigate = useNavigate();

  // Listes du back pour les menus déroulants
  const [brands, setBrands] = useState<Reference[] | null>(null);
  const [sockets, setSockets] = useState<Reference[] | null>(null);
  const [loadError, setLoadError] = useState<ApiError | null>(null);

  // Valeurs du formulaire (null tant que la pièce à modifier n'est pas chargée)
  const [values, setValues] = useState<FormValues | null>(isNew ? emptyPieceValues("PROCESSEUR") : null);
  const [pieceName, setPieceName] = useState("");

  // Envoi en cours, et messages d'erreur du back (plusieurs, séparés par « ; »)
  const [sending, setSending] = useState(false);
  const [errors, setErrors] = useState<string[]>([]);

  // Chargement des listes (et de la pièce à modifier) en même temps
  useEffect(() => {
    let ignore = false;
    Promise.all([
      api<Reference[]>("/admin/marques/"),
      api<Reference[]>("/admin/sockets/"),
      isNew ? Promise.resolve(null) : api<PieceAdmin>(`/admin/pieces/${id}/`),
    ])
      .then(([brandList, socketList, piece]) => {
        if (ignore) return;
        setBrands(brandList);
        setSockets(socketList);
        if (piece) {
          setValues(pieceToValues(piece));
          setPieceName(piece.nom);
        }
      })
      .catch((error: unknown) => {
        if (ignore) return;
        const apiError = error instanceof ApiError ? error : new ApiError(0, String(error));
        // 404 : le back n'envoie pas de message, on en écrit un
        setLoadError(apiError.status === 404 ? new ApiError(404, "Cette pièce n'existe pas.") : apiError);
      });
    return () => {
      ignore = true;
    };
  }, [id, isNew]);

  // Changer un champ. Changer le type (création seulement) repart d'un formulaire vide
  // pour ce type, en gardant les champs communs déjà saisis.
  function setField(name: string, value: FormValue) {
    if (!values) return;
    if (name === "type") {
      const fresh = emptyPieceValues(value as TypePiece);
      setValues({ ...fresh, nom: values.nom, prix: values.prix, idMarque: values.idMarque, image: values.image });
    } else {
      setValues({ ...values, [name]: value });
    }
    setErrors([]);
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!values) return;
    setSending(true);
    setErrors([]);
    try {
      const saved = await api<PieceAdmin>(isNew ? "/admin/pieces/" : `/admin/pieces/${id}/`, {
        method: isNew ? "POST" : "PUT",
        body: toPiecePayload(values),
      });
      // Retour à la liste, avec un message de réussite
      navigate("/admin/pieces/", {
        state: { notice: `« ${saved.nom} » ${isNew ? "créée" : "enregistrée"}.` },
      });
    } catch (error) {
      // Le formulaire reste rempli ; une ligne par message du back
      const message = error instanceof Error ? error.message : String(error);
      setErrors(message.split(" ; "));
      setSending(false);
    }
  }

  // Affiche un champ propre au type, selon sa sorte
  function renderField(field: PieceField) {
    if (!values) return null;
    const value = values[field.name];
    if (field.kind === "bool") {
      return (
        <label key={field.name} className="admin-check">
          <input type="checkbox" checked={value === true} onChange={(e) => setField(field.name, e.target.checked)} />
          {field.label}
        </label>
      );
    }
    if (field.kind === "sockets") {
      const selected = value as number[];
      return (
        <fieldset key={field.name} className="admin-fieldset">
          <legend>{field.label}</legend>
          <div className="admin-checks">
            {sockets?.map((socket) => (
              <label key={socket.id} className="admin-check">
                <input
                  type="checkbox"
                  checked={selected.includes(socket.id)}
                  onChange={(e) =>
                    setField(
                      field.name,
                      e.target.checked ? [...selected, socket.id] : selected.filter((s) => s !== socket.id),
                    )
                  }
                />
                {socket.libelle}
              </label>
            ))}
          </div>
        </fieldset>
      );
    }
    let input;
    if (field.kind === "choice" || field.kind === "socket") {
      const options =
        field.kind === "socket"
          ? (sockets ?? []).map((s) => ({ value: String(s.id), label: s.libelle }))
          : (field.options ?? []);
      input = (
        <select value={String(value)} onChange={(e) => setField(field.name, e.target.value)}>
          <option value="">Choisir…</option>
          {options.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
      );
    } else {
      // Nombres en texte : on accepte la virgule (« 4,70 »), convertie avant l'envoi
      input = (
        <input
          type="text"
          inputMode={field.kind === "int" ? "numeric" : field.kind === "decimal" ? "decimal" : "text"}
          value={String(value)}
          onChange={(e) => setField(field.name, e.target.value)}
        />
      );
    }
    return (
      <label key={field.name} className="admin-field">
        {field.label}
        {input}
      </label>
    );
  }

  const title = isNew ? "Nouvelle pièce" : `Modifier « ${pieceName} »`;

  return (
    <AdminLayout>
      <Link to="/admin/pieces/" className="admin-back">
        ← Retour aux pièces
      </Link>
      {!values || !brands ? (
        <ApiMessage loading={loadError === null} error={loadError} />
      ) : (
        <form className="admin-form" onSubmit={handleSubmit} noValidate>
          <h2 className="admin-form-title">{title}</h2>

          <div className="admin-grid">
            <label className="admin-field">
              Type
              {/* Le type ne change pas en modification (règle du back) */}
              <select value={String(values.type)} onChange={(e) => setField("type", e.target.value)} disabled={!isNew}>
                {TYPES.map((type) => (
                  <option key={type} value={type}>
                    {TYPE_PIECE_LABELS[type]}
                  </option>
                ))}
              </select>
            </label>
            <label className="admin-field">
              Marque
              <select value={String(values.idMarque)} onChange={(e) => setField("idMarque", e.target.value)}>
                <option value="">Choisir…</option>
                {brands.map((brand) => (
                  <option key={brand.id} value={brand.id}>
                    {brand.libelle}
                  </option>
                ))}
              </select>
            </label>
            <label className="admin-field admin-field-wide">
              Nom
              <input type="text" value={String(values.nom)} onChange={(e) => setField("nom", e.target.value)} />
            </label>
            <label className="admin-field">
              Prix (€)
              <input
                type="text"
                inputMode="decimal"
                value={String(values.prix)}
                onChange={(e) => setField("prix", e.target.value)}
              />
            </label>
            <label className="admin-field">
              Image (facultatif)
              <input
                type="text"
                placeholder="/images/pieces/…"
                value={String(values.image)}
                onChange={(e) => setField("image", e.target.value)}
              />
            </label>
          </div>

          <h3 className="admin-form-subtitle">Caractéristiques : {TYPE_PIECE_LABELS[values.type as TypePiece]}</h3>
          <div className="admin-grid">{visibleFields(values.type as TypePiece, values).map(renderField)}</div>

          {errors.length > 0 && (
            <ul className="form-error admin-errors" role="alert">
              {errors.map((message) => (
                <li key={message}>{message}</li>
              ))}
            </ul>
          )}

          <div className="admin-form-actions">
            <button type="submit" className="button button-primary" disabled={sending}>
              {sending ? "Enregistrement…" : isNew ? "Créer la pièce" : "Enregistrer"}
            </button>
            <Link to="/admin/pieces/" className="button button-secondary">
              Annuler
            </Link>
          </div>
        </form>
      )}
    </AdminLayout>
  );
}
