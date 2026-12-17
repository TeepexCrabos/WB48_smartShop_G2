import { useEffect, useState } from "react";
import { Link, useLocation } from "react-router";
import ApiMessage from "../components/ApiMessage.tsx";
import AdminLayout from "../components/AdminLayout.tsx";
import { api, ApiError } from "../data/api.ts";
import type { ConfigAdmin } from "../data/adminTypes.ts";
import { USAGE_LABELS } from "../data/types.ts";
import { formatDate, formatPrice } from "../rules/format.ts";

// Date du jour au format du back (AAAA-MM-JJ), pour savoir si une promotion est en cours.
// Deux dates à ce format se comparent comme du texte : « 2026-11-17 » < « 2026-12-17 ».
function today(): string {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return `${now.getFullYear()}-${month}-${day}`;
}

// Mention ajoutée après une promotion qui n'est pas en cours
function promoState(config: ConfigAdmin): string {
  if (config.promoFin && config.promoFin < today()) return " (terminée)";
  if (config.promoDebut && config.promoDebut > today()) return " (à venir)";
  return "";
}

// Administration : configurations, c'est-à-dire les tours PC du catalogue
// (route « /admin/configs/ »). Créer, modifier, supprimer et restaurer.
// Attention : ce sont les routes /api/admin/configs/, pas /api/configs/ (la boutique,
// qui ne montre pas les configurations supprimées).
export default function AdminConfigsPage() {
  const [configs, setConfigs] = useState<ConfigAdmin[] | null>(null);
  const [loadError, setLoadError] = useState<ApiError | null>(null);
  const [showDeleted, setShowDeleted] = useState(false);

  // Message après une action (le formulaire revient ici avec le sien), ou erreur du back
  const location = useLocation();
  const [notice, setNotice] = useState<string>((location.state as { notice?: string } | null)?.notice ?? "");
  const [actionError, setActionError] = useState("");
  const [busyId, setBusyId] = useState<number | null>(null);

  useEffect(() => {
    let ignore = false;
    api<ConfigAdmin[]>("/admin/configs/")
      .then((list) => {
        if (!ignore) setConfigs(list);
      })
      .catch((error: unknown) => {
        if (!ignore) setLoadError(error instanceof ApiError ? error : new ApiError(0, String(error)));
      });
    return () => {
      ignore = true;
    };
  }, []);

  function replaceConfig(updated: ConfigAdmin) {
    setConfigs((list) => list?.map((c) => (c.id === updated.id ? updated : c)) ?? null);
  }

  async function deleteConfig(config: ConfigAdmin) {
    const ok = window.confirm(
      `Supprimer « ${config.nom} » ?\n\nElle disparaîtra de la boutique. Vous pourrez la restaurer.`,
    );
    if (!ok) return;
    setBusyId(config.id);
    setNotice("");
    setActionError("");
    try {
      // Réponse 204 : pas de contenu
      await api(`/admin/configs/${config.id}/`, { method: "DELETE" });
      replaceConfig({ ...config, supprime: true });
      setNotice(`« ${config.nom} » supprimée : elle n'apparaît plus dans la boutique.`);
    } catch (error) {
      setActionError(error instanceof Error ? error.message : String(error));
    } finally {
      setBusyId(null);
    }
  }

  async function restoreConfig(config: ConfigAdmin) {
    setBusyId(config.id);
    setNotice("");
    setActionError("");
    try {
      const restored = await api<ConfigAdmin>(`/admin/configs/${config.id}/restore/`, { method: "PATCH" });
      replaceConfig(restored);
      setNotice(`« ${config.nom} » restaurée : elle est de nouveau dans la boutique.`);
    } catch (error) {
      setActionError(error instanceof Error ? error.message : String(error));
    } finally {
      setBusyId(null);
    }
  }

  const shown = (configs ?? [])
    .filter((config) => showDeleted || !config.supprime)
    .sort((a, b) => a.nom.localeCompare(b.nom));

  return (
    <AdminLayout>
      {!configs ? (
        <ApiMessage loading={loadError === null} error={loadError} />
      ) : (
        <>
          <div className="admin-toolbar">
            <label className="admin-check">
              <input type="checkbox" checked={showDeleted} onChange={(e) => setShowDeleted(e.target.checked)} />
              Afficher les configurations supprimées
            </label>
            <Link to="/admin/configs/nouvelle/" className="button button-primary button-small admin-new">
              Nouvelle configuration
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
            {shown.length} configuration{shown.length > 1 ? "s" : ""} affichée{shown.length > 1 ? "s" : ""}
          </p>
          <div className="admin-table-wrapper">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Configuration</th>
                  <th>Usage</th>
                  <th className="admin-number">Prix total</th>
                  <th>État</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {shown.map((config) => (
                  <tr key={config.id} className={config.supprime ? "admin-row-inactive" : ""}>
                    <td>
                      <span className="admin-cell-main">{config.nom}</span>
                      {/* Champ absent (undefined) quand il n'y a pas de promotion */}
                      {config.promoPourcentage != null && (
                        <span className="admin-cell-sub">
                          Promotion -{config.promoPourcentage} % du {formatDate(config.promoDebut ?? "")} au{" "}
                          {formatDate(config.promoFin ?? "")}
                          {promoState(config)}
                        </span>
                      )}
                    </td>
                    <td>{USAGE_LABELS[config.usagePrincipal]}</td>
                    <td className="admin-number">{formatPrice(config.prixTotal)}</td>
                    <td>
                      {/* Une configuration peut être à la fois incomplète et supprimée */}
                      <span className="admin-badges">
                        {config.supprime && <span className="admin-badge admin-badge-off">Supprimée</span>}
                        {config.incomplete && <span className="admin-badge admin-badge-warn">Incomplète</span>}
                        {!config.supprime && !config.incomplete && (
                          <span className="admin-badge admin-badge-ok">En vente</span>
                        )}
                      </span>
                    </td>
                    <td className="admin-actions">
                      <Link to={`/admin/configs/${config.id}/`} className="button button-secondary button-small">
                        Modifier
                      </Link>
                      {config.supprime ? (
                        <button
                          className="button button-secondary button-small"
                          onClick={() => restoreConfig(config)}
                          disabled={busyId === config.id}
                        >
                          Restaurer
                        </button>
                      ) : (
                        <button
                          className="button button-secondary button-small admin-danger"
                          onClick={() => deleteConfig(config)}
                          disabled={busyId === config.id}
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
