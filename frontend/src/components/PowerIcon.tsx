// Symbole « power » de la charte Smart Shop (cercle ouvert en haut + trait vertical).
// Dessiné en SVG car le caractère Unicode ⏻ n'existe pas dans la police Inter.
// Utilisé dans le logo (à la place du « o » de « Shop ») et comme avatar de l'assistant.
// La couleur et l'épaisseur du trait viennent du CSS (classe passée en paramètre).
export default function PowerIcon({ className }: { className: string }) {
  return (
    <svg className={className} viewBox="0 0 24 24" aria-hidden="true">
      {/* Le cercle ouvert en haut */}
      <path d="M6.3 6.3a8 8 0 1 0 11.4 0" />
      {/* Le trait vertical */}
      <line x1="12" y1="3" x2="12" y2="12" />
    </svg>
  );
}
