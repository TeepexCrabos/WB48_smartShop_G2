import { useEffect, useState } from "react";
import { Link, useLocation } from "react-router";
import ApiMessage from "../components/ApiMessage.tsx";
import AdminLayout from "../components/AdminLayout.tsx";
import { api, ApiError } from "../data/api.ts";
import type { PieceAdmin, SuppressionPiece } from "../data/adminTypes.ts";
import { TYPE_PIECE_LABELS, type TypePiece } from "../data/types.ts";
import { formatPrice } from "../rules/format.ts";

// Ordre des types dans le filtre et dans le tableau (celui d'une configuration)
const TYPES = Object.keys(TYPE_PIECE_LABELS) as TypePiece[];

// Administration : pièces (route « /admin/pieces/ »).
// Tableau filtrable par type ; créer, modifier, supprimer et restaurer une pièce.
// La suppression est logique : la pièce reste dans la liste, marquée « Supprimée ».
export default function AdminPiecesPage() {
  const [pieces, setPieces] = useState<PieceAdmin[] | null>(null);
  const [loadError, setLoadError] = useState<ApiError | null>(null);

  // Filtres : type choisi ("" = tous) et affichage des pièces supprimées
  const [typeFilter, setTypeFilter] = useState<TypePiece | "">("");
  const [showDeleted, setShowDeleted] = useState(false);

  // Message après une action (vert) ou erreur du back (rouge).
  // Après une création ou une modification, le formulaire revient ici avec son message.
  const location = useLocation();
  const [notice, setNotice] = useState<string>((location.state as { notice?: string } | null)?.notice ?? "");
  const [actionError, setActionError] = useState("");
  const [busyId, setBusyId] = useState<number | null>(null);

  useEffect(() => {
    let ignore = false;
    api<PieceAdmin[]>("/admin/pieces/")
      .then((list) => {
        if (!ignore) setPieces(list);
      })
      .catch((error: unknown) => {
        if (!ignore) setLoadError(error instanceof ApiError ? error : new ApiError(0, String(error)));
      });
    return () => {
      ignore = true;
    };
  }, []);

  // Remplace une pièce dans la liste (après une suppression ou une restauration)
  function replacePiece(updated: PieceAdmin) {
    setPieces((list) => list?.map((p) => (p.id === updated.id ? updated : p)) ?? null);
  }

  async function deletePiece(piece: PieceAdmin) {
    // Confirmation : la suppression rend incomplètes les configurations qui utilisent la pièce
    const ok = window.confirm(
      `Supprimer « ${piece.nom} » ?\n\nLes configurations qui l'utilisent deviendront incomplètes : ` +
        "elles ne pourront plus être ajoutées au panier ni commandées, jusqu'à la restauration de la pièce.",
    );
    if (!ok) return;
    setBusyId(piece.id);
    setNotice("");
    setActionError("");
    try {
      const result = await api<SuppressionPiece>(`/admin/pieces/${piece.id}/`, { method: "DELETE" });
      replacePiece({ ...piece, supprime: true });
      const n = result.nbConfigurationsIncompletes;
      setNotice(
        `« ${piece.nom} » supprimée. ` +
          (n === 0
            ? "Aucune configuration n'est touchée."
            : `${n} configuration${n > 1 ? "s deviennent incomplètes" : " devient incomplète"}.`),
      );
    } catch (error) {
      setActionError(error instanceof Error ? error.message : String(error));
    } finally {
      setBusyId(null);
    }
  }

  async function restorePiece(piece: PieceAdmin) {
    setBusyId(piece.id);
    setNotice("");
    setActionError("");
    try {
      const restored = await api<PieceAdmin>(`/admin/pieces/${piece.id}/restore/`, { method: "PATCH" });
      replacePiece(restored);
      setNotice(`« ${piece.nom} » restaurée : ses configurations redeviennent complètes.`);
    } catch (error) {
      setActionError(error instanceof Error ? error.message : String(error));
    } finally {
      setBusyId(null);
    }
  }

  // Pièces affichées : filtre par type et par état, triées par type puis par nom
  const shown = (pieces ?? [])
    .filter((piece) => typeFilter === "" || piece.type === typeFilter)
    .filter((piece) => showDeleted || !piece.supprime)
    .sort((a, b) => TYPES.indexOf(a.type) - TYPES.indexOf(b.type) || a.nom.localeCompare(b.nom));

  return (
    <AdminLayout>
      {!pieces ? (
        <ApiMessage loading={loadError === null} error={loadError} />
      ) : (
        <>
          <div className="admin-toolbar">
            <label className="admin-filter">
              Type
              <select value={typeFilter} onChange={(e) => setTypeFilter(e.target.value as TypePiece | "")}>
                <option value="">Tous les types</option>
                {TYPES.map((type) => (
                  <option key={type} value={type}>
                    {TYPE_PIECE_LABELS[type]}
                  </option>
                ))}
              </select>
            </label>
            <label className="admin-check">
              <input type="checkbox" checked={showDeleted} onChange={(e) => setShowDeleted(e.target.checked)} />
              Afficher les pièces supprimées
            </label>
            <Link to="/admin/pieces/nouvelle/" className="button button-primary button-small admin-new">
              Nouvelle pièce
            </Link>
          </div>

          {notice && (
            <p className="admin-notice" role="status">
              {notice}
            </p>
          )}
          {actionError && (
            <p className="form-error" role="alert">
              {actionError}
            </p>
          )}

          <p className="section-subtitle">
            {shown.length} pièce{shown.length > 1 ? "s" : ""} affichée{shown.length > 1 ? "s" : ""}
          </p>
          <div className="admin-table-wrapper">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Pièce</th>
                  <th>Type</th>
                  <th className="admin-number">Prix</th>
                  <th>État</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {shown.map((piece) => (
                  <tr key={piece.id} className={piece.supprime ? "admin-row-inactive" : ""}>
                    <td>
                      <span className="admin-cell-main">{piece.nom}</span>
                      <span className="admin-cell-sub">{piece.marque}</span>
                    </td>
                    <td>{TYPE_PIECE_LABELS[piece.type]}</td>
                    <td className="admin-number">{formatPrice(piece.prix)}</td>
                    <td>
                      {piece.supprime ? (
                        <span className="admin-badge admin-badge-off">Supprimée</span>
                      ) : (
                        <span className="admin-badge admin-badge-ok">Disponible</span>
                      )}
                    </td>
                    <td className="admin-actions">
                      <Link to={`/admin/pieces/${piece.id}/`} className="button button-secondary button-small">
                        Modifier
                      </Link>
                      {piece.supprime ? (
                        <button
                          className="button button-secondary button-small"
                          onClick={() => restorePiece(piece)}
                          disabled={busyId === piece.id}
                        >
                          Restaurer
                        </button>
                      ) : (
                        <button
                          className="button button-secondary button-small admin-danger"
                          onClick={() => deletePiece(piece)}
                          disabled={busyId === piece.id}
                        >
                          Supprimer
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </AdminLayout>
  );
}
