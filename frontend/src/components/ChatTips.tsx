// Aide pour bien rédiger sa demande, à côté de la conversation (mode libre)
export default function ChatTips() {
  return (
    <aside className="chat-tips">
      <h2 className="chat-tips-title">Pensez à préciser</h2>
      <ul>
        <li>
          {/* \u00A0 : espaces insécables, « 1 500 € » ne sera pas coupé en fin de ligne */}
          <strong>Votre budget</strong>, par exemple {"« 1\u00A0500\u00A0€ maximum »"}.
        </li>
        <li>
          <strong>L’usage principal</strong> : jeux, montage vidéo, 3D, bureautique…
        </li>
        <li>
          <strong>Pour le jeu</strong> : la définition de votre écran (1080p, 1440p ou 4K) et les
          jeux visés.
        </li>
        <li>
          <strong>Vos contraintes</strong> : silence, taille du boîtier, évolutivité.
        </li>
        <li>
          <strong>Votre PC actuel</strong>, si vous en avez un : processeur, carte graphique,
          mémoire.
        </li>
      </ul>
    </aside>
  );
}
