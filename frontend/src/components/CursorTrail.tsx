import { useEffect, useRef } from "react";

// ============================================================================
// Traînée de petits pixels cyan qui suit la souris (fond du hero de l'accueil).
//
// Principe :
// - un <canvas> (une « toile » sur laquelle on dessine en JavaScript) couvre le hero ;
// - à chaque mouvement de souris, on crée quelques petits pixels autour du curseur,
//   éparpillés au hasard, tout le long du trajet (même si la souris va vite) ;
// - environ 60 fois par seconde, on redessine les pixels : chacun s'efface et dérive
//   un peu, puis disparaît. Quand il n'y a plus de pixel, le dessin s'arrête.
//
// Seulement à la souris (pas au doigt), et rien si le système demande de réduire
// les animations. Aucune bibliothèque : uniquement les outils du navigateur.
// ============================================================================

const PIXEL_SIZE = 3;   // taille d'un pixel, en px
const GRID = 3;         // les pixels sont posés sur une grille de 3 px : effet « pixel art »
const SPREAD = 14;      // éparpillement autour du trajet, en px (dans chaque direction)
const STEP = 6;         // un groupe de pixels tous les 6 px de trajet
const PER_STEP = 2;     // nombre de pixels par groupe
const LIFETIME = 600;   // durée de vie d'un pixel, en millisecondes
const MAX_PIXELS = 400; // limite, pour ne jamais ralentir la page

// Un pixel de la traînée
interface Pixel {
  x: number;     // position de départ, en px dans le canvas
  y: number;
  dx: number;    // petite dérive (px par milliseconde)
  dy: number;
  born: number;  // moment de sa création (performance.now())
}

export default function CursorTrail() {
  const canvasRef = useRef<HTMLCanvasElement>(null);

  useEffect(() => {
    const canvas = canvasRef.current;
    const context = canvas?.getContext("2d");
    if (!canvas || !context) return;

    const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");
    // Couleur des pixels : la propriété « color » du canvas, définie dans le CSS
    const color = getComputedStyle(canvas).color;

    let pixels: Pixel[] = [];
    let last: { x: number; y: number } | null = null; // dernière position de la souris
    let frame = 0; // numéro de l'animation en cours (0 = arrêtée)

    // Le canvas prend la taille du hero (en pixels réels de l'écran, pour rester net)
    function resize() {
      if (!canvas || !context) return;
      const ratio = window.devicePixelRatio || 1;
      canvas.width = Math.round(canvas.clientWidth * ratio);
      canvas.height = Math.round(canvas.clientHeight * ratio);
      context.setTransform(ratio, 0, 0, ratio, 0, 0); // on dessine ensuite en px CSS
      pixels = [];
    }

    // Quelques pixels éparpillés autour du point (x, y)
    function spawn(x: number, y: number, now: number) {
      for (let i = 0; i < PER_STEP; i++) {
        const px = x + (Math.random() * 2 - 1) * SPREAD;
        const py = y + (Math.random() * 2 - 1) * SPREAD;
        pixels.push({
          // Arrondi à la grille : les pixels restent alignés comme sur un vieil écran
          x: Math.round(px / GRID) * GRID,
          y: Math.round(py / GRID) * GRID,
          dx: (Math.random() * 2 - 1) * 0.01,
          dy: (Math.random() * 2 - 1) * 0.01,
          born: now,
        });
      }
      // Trop de pixels : on retire les plus anciens
      if (pixels.length > MAX_PIXELS) pixels = pixels.slice(-MAX_PIXELS);
    }

    // Dessin d'une image de l'animation
    function draw(now: number) {
      if (!canvas || !context) return;
      context.clearRect(0, 0, canvas.clientWidth, canvas.clientHeight);
      context.fillStyle = color;
      // On garde seulement les pixels encore vivants
      pixels = pixels.filter((pixel) => now - pixel.born < LIFETIME);
      for (const pixel of pixels) {
        const age = now - pixel.born;
        // Opacité : 1 à la naissance, 0 à la fin de sa vie
        context.globalAlpha = 1 - age / LIFETIME;
        const x = Math.round((pixel.x + pixel.dx * age) / GRID) * GRID;
        const y = Math.round((pixel.y + pixel.dy * age) / GRID) * GRID;
        context.fillRect(x, y, PIXEL_SIZE, PIXEL_SIZE);
      }
      context.globalAlpha = 1;
      // Encore des pixels : image suivante ; sinon on s'arrête (rien ne tourne pour rien)
      frame = pixels.length > 0 ? requestAnimationFrame(draw) : 0;
    }

    function handleMove(event: PointerEvent) {
      if (!canvas || event.pointerType !== "mouse" || reducedMotion.matches) return;
      const box = canvas.getBoundingClientRect();
      const x = event.clientX - box.left;
      const y = event.clientY - box.top;
      // Souris hors du hero : on oublie la dernière position
      if (x < 0 || y < 0 || x > box.width || y > box.height) {
        last = null;
        return;
      }
      const now = performance.now();
      // Souris rapide : on remplit le trajet entre l'ancienne et la nouvelle position,
      // pour que la traînée reste continue au lieu de faire des « trous »
      const from = last ?? { x, y };
      const distance = Math.hypot(x - from.x, y - from.y);
      const steps = Math.max(1, Math.ceil(distance / STEP));
      for (let i = 1; i <= steps; i++) {
        spawn(from.x + ((x - from.x) * i) / steps, from.y + ((y - from.y) * i) / steps, now);
      }
      last = { x, y };
      if (frame === 0) frame = requestAnimationFrame(draw);
    }

    // On n'écoute la souris que lorsque le hero est visible à l'écran
    let listening = false;
    function listen(visible: boolean) {
      if (visible === listening) return;
      listening = visible;
      last = null;
      if (visible) window.addEventListener("pointermove", handleMove, { passive: true });
      else window.removeEventListener("pointermove", handleMove);
    }

    const resizeObserver = new ResizeObserver(resize);
    resizeObserver.observe(canvas);
    const visibilityObserver = new IntersectionObserver(([entry]) => listen(entry.isIntersecting));
    visibilityObserver.observe(canvas);

    // Nettoyage quand on quitte l'accueil
    return () => {
      resizeObserver.disconnect();
      visibilityObserver.disconnect();
      listen(false);
      cancelAnimationFrame(frame);
    };
  }, []);

  // aria-hidden : purement décoratif, ignoré par les lecteurs d'écran
  return <canvas ref={canvasRef} className="cursor-trail" aria-hidden="true" />;
}
