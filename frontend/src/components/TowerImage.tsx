// Image provisoire d'une tour PC, dessinée en SVG comme sur la maquette.
// À remplacer par les vraies photos des PC quand elles existeront.
export default function TowerImage() {
  return (
    <svg className="tower-image" viewBox="0 0 120 150" width="120" height="150" aria-hidden="true">
      {/* Boîtier */}
      <rect x="2" y="2" width="116" height="146" rx="10" className="tower-case" />
      {/* Panneau vitré */}
      <rect x="14" y="14" width="92" height="92" rx="4" className="tower-panel" />
      {/* Ventilateur */}
      <circle cx="60" cy="60" r="24" className="tower-line" />
      <circle cx="60" cy="60" r="6" className="tower-dot" />
      {/* Barres lumineuses et bouton */}
      <line x1="14" y1="122" x2="68" y2="122" className="tower-bar" />
      <line x1="14" y1="132" x2="48" y2="132" className="tower-bar-dim" />
      <circle cx="100" cy="128" r="6" className="tower-line" />
    </svg>
  );
}
