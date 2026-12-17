// Bandeau affiché quand le serveur ne répond pas et que la page montre
// la dernière liste gardée dans le navigateur (règle 5 : mémoire hors connexion).
export default function OfflineBanner() {
  return (
    <div className="offline-banner" role="status">
      <strong>Hors ligne : liste en lecture seule.</strong> Le serveur ne répond pas pour le
      moment. Voici la dernière liste enregistrée ; vous pourrez la modifier dès son retour.
    </div>
  );
}
