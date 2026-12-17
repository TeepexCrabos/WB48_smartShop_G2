interface PaginationProps {
  page: number;      // page affichée, en commençant à 1
  pageCount: number; // nombre total de pages
  onChange: (page: number) => void;
}

// Boutons « Précédent », numéros de page, « Suivant ».
export default function Pagination({ page, pageCount, onChange }: PaginationProps) {
  // Une seule page : pas besoin de pagination
  if (pageCount <= 1) return null;

  // Liste des numéros de page : [1, 2, 3, ...]
  const pageNumbers = Array.from({ length: pageCount }, (_, index) => index + 1);

  return (
    <nav className="pagination" aria-label="Pagination">
      <button className="pagination-button" onClick={() => onChange(page - 1)} disabled={page === 1}>
        ‹ Précédent
      </button>

      {pageNumbers.map((number) => (
        <button
          key={number}
          className={number === page ? "pagination-button active" : "pagination-button"}
          onClick={() => onChange(number)}
          aria-current={number === page ? "page" : undefined}
        >
          {number}
        </button>
      ))}

      <button
        className="pagination-button"
        onClick={() => onChange(page + 1)}
        disabled={page === pageCount}
      >
        Suivant ›
      </button>
    </nav>
  );
}
