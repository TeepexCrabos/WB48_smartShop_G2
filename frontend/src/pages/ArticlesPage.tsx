import { useSearchParams } from "react-router";
import ProductCard from "../components/ProductCard.tsx";
import ProductActions from "../components/ProductActions.tsx";
import Pagination from "../components/Pagination.tsx";
import type { Product } from "../data/Product.ts";
import type { User } from "../data/User.ts";
import productsData from "../data/products.json";
import "../styles/Articles.css";

// Données de test en attendant le back
const products: Product[] = productsData;

// 6 PC par page, comme le back (GET /api/configs?taille=6) : une grille de 3 colonnes sur 2 lignes
const PRODUCTS_PER_PAGE = 6;

interface ArticlesPageProps {
  user: User | null;
  cartIds: number[];     // identifiants des PC au panier
  wishlistIds: number[]; // identifiants des PC dans la liste de souhaits
  onAddToCart: (id: number) => void;
  onAddToWishlist: (id: number) => void;
}

// Liste paginée des PC (route « /articles/ »).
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

  const pageCount = Math.ceil(products.length / PRODUCTS_PER_PAGE);

  // Page demandée dans l'adresse ; 1 si elle est absente ou invalide (ex. ?page=abc)
  let page = Number(searchParams.get("page")) || 1;
  page = Math.min(Math.max(page, 1), pageCount);

  // Les PC de la page affichée
  const start = (page - 1) * PRODUCTS_PER_PAGE;
  const visibleProducts = products.slice(start, start + PRODUCTS_PER_PAGE);

  function changePage(newPage: number) {
    setSearchParams({ page: String(newPage) });
    window.scrollTo(0, 0); // revenir en haut pour voir le début de la nouvelle page
  }

  return (
    <section className="articles">
      <div className="container">
        <h1 className="section-title">Articles</h1>
        <p className="section-subtitle">
          {products.length} tours PC prêtes à l’emploi · page {page} sur {pageCount}
        </p>

        <div className="articles-grid">
          {visibleProducts.map((product) => (
            <ProductCard key={product.id} product={product}>
              <ProductActions
                isLoggedIn={user !== null}
                inCart={cartIds.includes(product.id)}
                inWishlist={wishlistIds.includes(product.id)}
                onAddToCart={() => onAddToCart(product.id)}
                onAddToWishlist={() => onAddToWishlist(product.id)}
              />
            </ProductCard>
          ))}
        </div>

        <Pagination page={page} pageCount={pageCount} onChange={changePage} />
      </div>
    </section>
  );
}
