import { useLayoutEffect, useRef, useState, type CSSProperties } from "react";

// ============================================================================
// Guirlandes de Noël posées sur les éléments décorés (.festive) d'une grille.
// Les éléments qui sont sur la même ligne partagent UNE seule grande guirlande :
// elle est accrochée sur le haut de chaque élément et pend plus bas entre deux
// éléments, là où rien ne la porte. Chaque ligne de la grille a sa guirlande.
//
// À placer dans la grille (qui doit être en position: relative). Le composant mesure
// la place des éléments, et recommence quand leur taille change (fenêtre redimensionnée,
// passage sur téléphone...). Le dessin est en SVG ; le style est dans Festive.css.
// ============================================================================

// Couleurs des ampoules : les bleus du site (cyan, cyan clair, bleu ciel, bleu glacier)
const BULB_COLORS = ["#06b6d4", "#67e8f9", "#38bdf8", "#e0f2fe"];

const HOOK_UP = 4;      // les points d'accroche sont 4 px au-dessus du bord des éléments
const DIP = 14;         // creux d'un arc posé sur un élément (px sous le bord)
const GAP_DIP = 26;     // creux d'un arc entre deux éléments : il pend plus bas
const ARC_WIDTH = 90;   // largeur visée d'un arc sur un élément (px)
const OVERHANG = 6;     // la guirlande dépasse un peu des éléments, à gauche et à droite

// Un élément mesuré : sa place dans la grille (px)
interface Box {
  left: number;
  right: number;
  top: number;
}

// Un arc de guirlande : de (x0, y) à (x1, y), avec son creux
interface Arc {
  x0: number;
  x1: number;
  y: number;    // hauteur des deux points d'accroche
  dip: number;  // profondeur du creux sous les points d'accroche
  gap: boolean; // arc tendu entre deux éléments
}

// Point de l'arc pour t entre 0 et 1. Chaque arc est une courbe de Bézier dont le point
// de contrôle est placé à 2 × creux : la courbe passe ainsi pile au creux en son milieu.
function pointOnArc(arc: Arc, t: number) {
  const control = 2 * arc.dip;
  return {
    x: arc.x0 + (arc.x1 - arc.x0) * t,
    y: arc.y + 2 * (1 - t) * t * control,
  };
}

// Les arcs d'une ligne d'éléments (triés de gauche à droite)
function arcsForRow(row: Box[]): Arc[] {
  const arcs: Arc[] = [];
  row.forEach((box, index) => {
    const y = box.top - HOOK_UP;
    const left = index === 0 ? box.left - OVERHANG : box.left;
    const right = index === row.length - 1 ? box.right + OVERHANG : box.right;
    // Arcs posés sur l'élément : autant que la largeur le permet
    const count = Math.max(1, Math.round((right - left) / ARC_WIDTH));
    const width = (right - left) / count;
    for (let i = 0; i < count; i++) {
      arcs.push({ x0: left + i * width, x1: left + (i + 1) * width, y, dip: DIP, gap: false });
    }
    // Arc tendu jusqu'à l'élément suivant de la ligne
    const next = row[index + 1];
    if (next) arcs.push({ x0: right, x1: next.left, y, dip: GAP_DIP, gap: true });
  });
  return arcs;
}

export default function Garlands() {
  const svgRef = useRef<SVGSVGElement>(null);
  const [rows, setRows] = useState<Box[][]>([]);
  const [size, setSize] = useState({ width: 0, height: 0 });

  // Mesure des éléments, puis regroupement par ligne (même haut = même ligne)
  useLayoutEffect(() => {
    const grid = svgRef.current?.parentElement;
    if (!grid) return;

    function measure() {
      if (!grid) return;
      // offsetLeft / offsetTop : place dans la grille, sans les animations (apparition en fondu)
      const boxes = [...grid.querySelectorAll<HTMLElement>(":scope > .festive")].map((element) => ({
        left: element.offsetLeft,
        right: element.offsetLeft + element.offsetWidth,
        top: element.offsetTop,
      }));
      const byTop = new Map<number, Box[]>();
      for (const box of boxes) {
        const row = byTop.get(box.top) ?? [];
        row.push(box);
        byTop.set(box.top, row);
      }
      setRows([...byTop.values()].map((row) => row.sort((a, b) => a.left - b.left)));
      setSize({ width: grid.offsetWidth, height: grid.offsetHeight });
    }

    measure();
    // Nouvelle mesure dès que la grille ou un de ses éléments change de taille
    const observer = new ResizeObserver(measure);
    observer.observe(grid);
    grid.querySelectorAll(":scope > .festive").forEach((element) => observer.observe(element));
    return () => observer.disconnect();
  }, []);

  return (
    <svg
      ref={svgRef}
      className="garlands"
      width={size.width}
      height={size.height}
      aria-hidden="true"
    >
      {rows.map((row) => {
        const arcs = arcsForRow(row);
        // Le fil : un chemin continu, arc après arc
        const wire = arcs
          .map((arc, i) => `${i === 0 ? `M${arc.x0} ${arc.y}` : ""} Q${(arc.x0 + arc.x1) / 2} ${arc.y + 2 * arc.dip} ${arc.x1} ${arc.y}`)
          .join(" ");
        // Les ampoules : 3 par arc posé, 1 au creux d'un arc tendu entre deux éléments
        let n = 0;
        const bulbs = arcs.flatMap((arc) =>
          (arc.gap ? [0.5] : [0.25, 0.5, 0.75]).map((t) => {
            const point = pointOnArc(arc, t);
            const index = n++;
            return {
              ...point,
              color: BULB_COLORS[index % BULB_COLORS.length],
              second: index % 2 === 1, // une ampoule sur deux s'allume à la 2e image
            };
          }),
        );
        return (
          <g key={row[0].top} className="garland">
            <path className="garland-wire" d={wire} />
            {bulbs.map((bulb, i) => (
              <g
                key={i}
                className={bulb.second ? "bulb bulb-second" : "bulb"}
                transform={`translate(${bulb.x} ${bulb.y})`}
                style={{ "--bulb": bulb.color } as CSSProperties}
              >
                {/* Culot sombre accroché au fil, puis le verre coloré en dessous */}
                <rect className="bulb-socket" x="-2.5" y="-1" width="5" height="5" rx="1" />
                <ellipse className="bulb-glass" cx="0" cy="10" rx="4.5" ry="6.5" />
              </g>
            ))}
          </g>
        );
      })}
    </svg>
  );
}
