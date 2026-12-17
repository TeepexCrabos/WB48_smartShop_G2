import ApiMessage from "../components/ApiMessage.tsx";
import AdminLayout from "../components/AdminLayout.tsx";
import type { CommandeAdmin } from "../data/adminTypes.ts";
import { useApi } from "../data/useApi.ts";
import { formatDate, formatPrice } from "../rules/format.ts";

// Administration : commandes validées (route « /admin/commandes/ »), en lecture seule.
// L'admin ne peut ni modifier ni annuler une commande. Les paniers en cours n'y sont pas.
export default function AdminOrdersPage() {
  const { data: orders, error, loading } = useApi<CommandeAdmin[]>("/admin/commandes/");

  return (
    <AdminLayout>
      {!orders ? (
        <ApiMessage loading={loading} error={error} />
      ) : orders.length === 0 ? (
        <p className="admin-empty">Aucune commande validée pour l'instant.</p>
      ) : (
        <>
          <p className="section-subtitle">
            {orders.length} commande{orders.length > 1 ? "s" : ""} validée
            {orders.length > 1 ? "s" : ""}, les plus récentes d'abord. Cliquez sur une commande
            pour voir les PC achetés.
          </p>
          <div className="admin-orders">
            {orders.map((order) => (
              // <details> : bloc dépliable sans JavaScript, le <summary> reste toujours visible
              <details key={order.id} className="admin-order">
                <summary className="admin-order-summary">
                  <span className="admin-order-id">Commande n° {order.id}</span>
                  <span>{order.client}</span>
                  <span>{formatDate(order.dateValidation)}</span>
                  <span>
                    {order.lignes.length} PC
                  </span>
                  <span className="admin-order-total">{formatPrice(order.total)}</span>
                </summary>
                <table className="admin-table">
                  <thead>
                    <tr>
                      <th>PC</th>
                      <th className="admin-number">Prix payé</th>
                    </tr>
                  </thead>
                  <tbody>
                    {order.lignes.map((line, index) => (
                      <tr key={index}>
                        <td>{line.nomConfiguration}</td>
                        <td className="admin-number">{formatPrice(line.prixUnitairePaye)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </details>
            ))}
          </div>
        </>
      )}
    </AdminLayout>
  );
}
