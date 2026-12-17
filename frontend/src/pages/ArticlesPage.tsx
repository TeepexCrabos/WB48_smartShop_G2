import { Navigate, useSearchParams } from "react-router";
import ProductCard from "../components/ProductCard.tsx";
import ProductActions from "../components/ProductActions.tsx";
import Pagination from "../components/Pagination.tsx";
import ApiMessage from "../components/ApiMessage.tsx";
import type { ConfigResume, Page } from "../data/types.ts";
import type { User } from "../data/User.ts";
import { useApi } from "../data/useApi.ts";
import "../styles/Articles.css";

// 6 PC par page, comme le back (GET /api/configs?size=6) : une grille de 3 colonnes sur 2 lignes
const PRODUCTS_PER_PAGE = 6;

interface ArticlesPageProps {
  user: User | null;
  cartIds: number[];     // identifiants des PC au panier
  wishlistIds: number[]; // identifiants des PC dans la liste de souhaits
  onAddToCart: (id: number) => void;
  onAddToWishlist: (id: number) => void;
}

// Liste paginée des PC (route « /articles/ »), lue dans le back page par page.
export default function ArticlesPage({
  user,
  cartIds,
  wishlistIds,
  onAddToCart,
  onAddToWishlist,
}: ArticlesPageProps) {
  // Le numéro de page est gardé dans l'adresse : /articles/?page=2
  // Avantage par rapport à un useState : en revenant d'une fiche avec « Précédent »
  // du navigateur, on retombe sur la bonne page.
  const [searchParams, setSearchParams] = useSearchParams();

  // Page demandée dans l'adresse ; 1 si elle est absente ou invalide (ex. ?page=abc)
  const page = Math.max(Math.floor(Number(searchParams.get("page"))) || 1, 1);

  // Le back compte les pages à partir de 0 : la page 1 du site est la page 0 du back
  const { data, error, loading } = useApi<Page<ConfigResume>>(
    `/configs/?page=${page - 1}&size=${PRODUCTS_PER_PAGE}`,
  );

  function changePage(newPage: number) {
    setSearchParams({ page: String(newPage) });
    window.scrollTo(0, 0); // revenir en haut pour voir le début de la nouvelle page
  }

  // Page trop grande (ex. ?page=99) : on va à la dernière page qui existe
  if (data && data.page.totalPages > 0 && page > data.page.totalPages) {
    return <Navigate to={`/articles/?page=${data.page.totalPages}`} replace />;
  }

  return (
    <section className="articles">
      <div className="container">
        <h1 className="section-title">Articles</h1>
        {data && (
          <p className="section-subtitle">
            {data.page.totalElements} tours PC prêtes à l’emploi · page {page} sur{" "}
            {Math.max(data.page.totalPages, 1)}
          </p>
        )}

        <ApiMessage loading={loading} error={error} />

        {data && data.content.length === 0 && (
          <p className="api-message">Aucune tour PC dans le catalogue pour le moment.</p>
        )}

        {data && (
          <>
            <div className="articles-grid">
              {data.content.map((config, index) => (
                <ProductCard key={config.id} config={config} index={index}>
                  <ProductActions
                    isLoggedIn={user !== null}
                    inCart={cartIds.includes(config.id)}
                    inWishlist={wishlistIds.includes(config.id)}
                    incomplete={config.incomplete}
                    onAddToCart={() => onAddToCart(config.id)}
                    onAddToWishlist={() => onAddToWishlist(config.id)}
                  />
                </ProductCard>
              ))}
            </div>

            {data.page.totalPages > 1 && (
              <Pagination page={page} pageCount={data.page.totalPages} onChange={changePage} />
            )}
          </>
        )}
      </div>
    </section>
  );
}
