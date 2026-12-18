import type { CSSProperties, ReactNode } from "react";
import "../styles/Festive.css";

// ============================================================================
// Décor de Noël des « Promotions saisonnières » (accueil). Il entoure un élément
// (le bandeau ou une carte de PC) et lui ajoute :
// - en bas, un tas de neige POSÉ DANS l'élément : coupé par ses coins arrondis,
//   le bord de l'élément repasse par-dessus ;
// - des flocons (petits points blancs) qui tombent du haut jusqu'en bas,
//   seulement pendant que la souris est sur l'élément.
// Les guirlandes, elles, sont dessinées pour toute la ligne d'éléments à la fois
// (components/Garlands.tsx) : une seule grande guirlande relie les éléments voisins.
// Tout est décoratif : aria-hidden, et aucun clic n'est capté (pointer-events: none).
// Le style est dans Festive.css.
// ============================================================================

// Flocons : positions « au hasard », mais toujours les mêmes d'un affichage à l'autre
// (calculées une fois pour toutes, sans Math.random)
const FLAKES = Array.from({ length: 22 }, (_, i) => ({
  left: (i * 37 + 11) % 100,             // position horizontale, en %
  size: 2 + (i % 3),                     // 2 à 4 px
  duration: 3.5 + ((i * 7) % 10) / 4,    // 3,5 à 5,75 s pour traverser l'élément
  delay: -((i * 13) % 50) / 10,          // départs décalés (négatif : déjà en route)
}));

interface FestiveDecorProps {
  children: ReactNode;
  className?: string; // classe en plus pour l'enveloppe (ex. place dans la grille)
  style?: CSSProperties;
}

export default function FestiveDecor({ children, className = "", style }: FestiveDecorProps) {
  return (
    <div className={`festive ${className}`} style={style}>
      {children}

      {/* Intérieur de l'élément : neige au fond et flocons, coupés par les coins arrondis */}
      <div className="festive-inside" aria-hidden="true">
        {FLAKES.map((flake, i) => (
          <span
            key={i}
            className="flake"
            style={{
              left: `${flake.left}%`,
              width: flake.size,
              height: flake.size,
              animationDuration: `${flake.duration}s`,
              animationDelay: `${flake.delay}s`,
            }}
          />
        ))}
        <svg className="snow-pile" viewBox="0 0 400 40" preserveAspectRatio="none">
          {/* Deux couches : la neige du fond, bleutée et dans l'ombre, puis celle de devant */}
          <path d="M0 40 L0 14 C40 2 80 10 120 8 C170 5 200 18 250 12 C300 6 340 2 400 10 L400 40 Z" fill="#93c5fd" />
          <path d="M0 40 L0 22 C50 12 90 24 140 19 C190 14 230 26 280 20 C330 14 370 20 400 18 L400 40 Z" fill="url(#snow-gradient)" />
          <defs>
            <linearGradient id="snow-gradient" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0" stopColor="#ffffff" />
              <stop offset="1" stopColor="#dbeafe" />
            </linearGradient>
          </defs>
        </svg>
      </div>
    </div>
  );
}
