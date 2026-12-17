import { Link } from "react-router";
import ApiMessage from "../components/ApiMessage.tsx";
import { currentPrice, type Commande, type ConfigResume, type Page } from "../data/types.ts";
import { useApi } from "../data/useApi.ts";
import { formatDate, formatPrice } from "../rules/format.ts";
import "../styles/Lists.css";

// Tout le catalogue en une seule page (une dizaine de tours), comme la page ChatBot
const CATALOGUE_PATH = "/configs/?page=0&size=100";

// Historique des commandes du client connecté (route « /commandes/ »).
// Le back renvoie ses commandes validées, de la plus récente à la plus ancienne,
// avec les prix payés le jour de l'achat (ils ne changent plus ensuite).
export default function OrdersPage() {
  const { data: orders, error, loading } = useApi<Commande[]>("/commandes/");

  // Catalogue actuel, lu en une seule requête (au lieu d'une par PC acheté) :
  // il donne le prix d'aujourd'hui, et dit si le PC est encore en vente.
  const { data: catalogue } = useApi<Page<ConfigResume>>(CATALOGUE_PATH);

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
                const config = catalogue?.content.find((item) => item.id === line.idConfiguration);
                // Absent du catalogue : le PC n'est plus en vente. On ne l'affirme que si on a bien reçu
                // tout le catalogue (pas d'erreur, et une seule page).
                const removed = catalogue !== null && catalogue.page.totalPages <= 1 && !config;
                // Prix actuel, seulement si le PC est encore en vente
                const nowPrice = config ? currentPrice(config) : null;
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
                      {removed ? (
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
