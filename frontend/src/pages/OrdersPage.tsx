import { useEffect, useState } from "react";
import { Link } from "react-router";
import ApiMessage from "../components/ApiMessage.tsx";
import { api, ApiError } from "../data/api.ts";
import { currentPrice, type Commande, type ConfigDetail } from "../data/types.ts";
import { useApi } from "../data/useApi.ts";
import { formatDate, formatPrice } from "../rules/format.ts";
import "../styles/Lists.css";

// État de la fiche d'un PC acheté, lu dans le back au chargement de la page :
// - ConfigDetail : la fiche existe (on a aussi son prix actuel) ;
// - "removed"    : 404, le PC n'est plus en vente (le lien mènerait à une page vide) ;
// - "unknown"    : le serveur n'a pas répondu, on ne peut pas savoir.
type ConfigState = ConfigDetail | "removed" | "unknown";

// Historique des commandes du client connecté (route « /commandes/ »).
// Le back renvoie ses commandes validées, de la plus récente à la plus ancienne,
// avec les prix payés le jour de l'achat (ils ne changent plus ensuite).
export default function OrdersPage() {
  const { data: orders, error, loading } = useApi<Commande[]>("/commandes/");

  // Fiche actuelle de chaque PC acheté, rangée par identifiant
  const [configs, setConfigs] = useState<Record<number, ConfigState>>({});

  useEffect(() => {
    if (!orders) return;
    // Chaque PC n'est lu qu'une fois, même s'il apparaît dans plusieurs commandes
    const ids = [...new Set(orders.flatMap((order) => order.lignes.map((line) => line.idConfiguration)))];
    let ignore = false;
    Promise.all(
      ids.map((id) =>
        api<ConfigDetail>(`/configs/${id}/`)
          .then((config): ConfigState => config)
          .catch((reason: unknown): ConfigState =>
            reason instanceof ApiError && reason.status === 404 ? "removed" : "unknown",
          ),
      ),
    ).then((states) => {
      if (ignore) return;
      const byId: Record<number, ConfigState> = {};
      ids.forEach((id, index) => (byId[id] = states[index]));
      setConfigs(byId);
    });
    return () => {
      ignore = true;
    };
  }, [orders]);

  if (!orders) {
    return (
      <section className="list-page">
        <div className="container">
          <h1 className="section-title">Mes commandes</h1>
          <ApiMessage loading={loading} error={error} />
        </div>
      </section>
    );
  }

  if (orders.length === 0) {
    return (
      <section className="list-page">
        <div className="container">
          <h1 className="section-title">Mes commandes</h1>
          <div className="list-empty">
            <p>Vous n’avez pas encore passé de commande.</p>
            <Link to="/articles/" className="button button-primary">
              Voir les articles
            </Link>
          </div>
        </div>
      </section>
    );
  }

  return (
    <section className="list-page">
      <div className="container">
        <h1 className="section-title">Mes commandes</h1>
        <p className="section-subtitle">
          {orders.length} commande{orders.length > 1 ? "s" : ""}
        </p>

        <div className="orders">
          {orders.map((order) => (
            <article key={order.id} className="order-card">
              <header className="order-header">
                <h2 className="order-title">Commande n° {order.id}</h2>
                <span className="order-date">du {formatDate(order.dateValidation)}</span>
              </header>

              {order.lignes.map((line) => {
                const state = configs[line.idConfiguration];
                // Prix actuel, seulement si la fiche existe encore
                const nowPrice = typeof state === "object" ? currentPrice(state) : null;
                // Le PC coûte plus cher aujourd'hui : on met l'écart en valeur.
                // Calcul en centimes, arrondi : 743,30 - 543,30 doit donner 200, pas 199,9999…
                const saving = nowPrice !== null && nowPrice > line.prixUnitairePaye
                  ? Math.round(nowPrice * 100 - line.prixUnitairePaye * 100) / 100
                  : 0;
                return (
                  <div key={line.idConfiguration} className="order-line">
                    <div className="order-line-name">
                      {/* Lien vers la fiche seulement si elle existe encore
                          (pendant la vérification, ou si le serveur ne répond pas, le nom reste un lien) */}
                      {state === "removed" ? (
                        <>
                          <span>{line.nomConfiguration}</span>
                          <span className="order-badge order-badge-off">Plus en vente</span>
                        </>
                      ) : (
                        <Link to={`/articles/${line.idConfiguration}/`} className="order-link">
                          {line.nomConfiguration}
                        </Link>
                      )}
                    </div>
                    <div className="order-line-price">
                      <span>{formatPrice(line.prixUnitairePaye)}</span>
                      {saving > 0 && nowPrice !== null && (
                        <span className="order-saving">
                          Prix actuel {formatPrice(nowPrice)} · vous avez économisé {formatPrice(saving)}
                        </span>
                      )}
                    </div>
                  </div>
                );
              })}

              <p className="order-total">
                <span>Total payé</span>
                <span>{formatPrice(order.total)}</span>
              </p>
            </article>
          ))}
        </div>
      </div>
    </section>
  );
}
