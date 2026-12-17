import { useEffect, useState } from "react";
import ApiMessage from "../components/ApiMessage.tsx";
import AdminLayout from "../components/AdminLayout.tsx";
import { api, ApiError } from "../data/api.ts";
import type { UtilisateurAdmin } from "../data/adminTypes.ts";

interface AdminUsersPageProps {
  currentLogin: string; // e-mail de l'admin connecté : il ne peut pas se désactiver lui-même
}

// Administration : comptes utilisateurs (route « /admin/utilisateurs/ »).
// Seule action possible : désactiver ou réactiver un compte. Un compte désactivé ne peut
// plus se connecter. Pas de suppression, pas de changement de rôle.
export default function AdminUsersPage({ currentLogin }: AdminUsersPageProps) {
  const [users, setUsers] = useState<UtilisateurAdmin[] | null>(null);
  const [loadError, setLoadError] = useState<ApiError | null>(null);
  // Compte en cours d'enregistrement (son bouton est grisé), et erreur de la dernière action
  const [savingId, setSavingId] = useState<number | null>(null);
  const [actionError, setActionError] = useState("");

  // Chargement de la liste, une fois à l'ouverture de l'écran
  useEffect(() => {
    let ignore = false;
    api<UtilisateurAdmin[]>("/admin/utilisateurs/")
      .then((list) => {
        if (!ignore) setUsers(list);
      })
      .catch((error: unknown) => {
        if (!ignore) setLoadError(error instanceof ApiError ? error : new ApiError(0, String(error)));
      });
    return () => {
      ignore = true;
    };
  }, []);

  // PATCH /api/admin/utilisateurs/{id}/actif/ avec { actif: true ou false }.
  // Le back renvoie le compte modifié : on remplace la ligne dans la liste.
  async function toggleActive(account: UtilisateurAdmin) {
    setSavingId(account.id);
    setActionError("");
    try {
      const updated = await api<UtilisateurAdmin>(`/admin/utilisateurs/${account.id}/actif/`, {
        method: "PATCH",
        body: { actif: !account.actif },
      });
      setUsers((list) => list?.map((u) => (u.id === updated.id ? updated : u)) ?? null);
    } catch (error) {
      // Message du back, déjà écrit pour l'utilisateur
      setActionError(error instanceof Error ? error.message : String(error));
    } finally {
      setSavingId(null);
    }
  }

  return (
    <AdminLayout>
      {!users ? (
        <ApiMessage loading={loadError === null} error={loadError} />
      ) : (
        <>
          <p className="section-subtitle">
            {users.length} compte{users.length > 1 ? "s" : ""}. Un compte désactivé ne peut plus se
            connecter.
          </p>
          {actionError && (
            <p className="form-error" role="alert">
              {actionError}
            </p>
          )}
          <div className="admin-table-wrapper">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Nom</th>
                  <th>E-mail</th>
                  <th>Rôle</th>
                  <th>État</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {users.map((account) => {
                  const isMe = account.email.toLowerCase() === currentLogin.toLowerCase();
                  return (
                    <tr key={account.id} className={account.actif ? "" : "admin-row-inactive"}>
                      <td>
                        {account.prenom} {account.nom}
                        {isMe && <span className="admin-me"> (vous)</span>}
                      </td>
                      <td>{account.email}</td>
                      <td>{account.role === "ADMIN" ? "Administrateur" : "Client"}</td>
                      <td>
                        <span className={account.actif ? "admin-badge admin-badge-ok" : "admin-badge admin-badge-off"}>
                          {account.actif ? "Actif" : "Désactivé"}
                        </span>
                      </td>
                      <td className="admin-actions">
                        {/* Le back refuse qu'un admin se désactive lui-même : pas de bouton sur sa ligne */}
                        {!isMe && (
                          <button
                            className="button button-secondary button-small"
                            onClick={() => toggleActive(account)}
                            disabled={savingId === account.id}
                          >
                            {account.actif ? "Désactiver" : "Réactiver"}
                          </button>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </>
      )}
    </AdminLayout>
  );
}
