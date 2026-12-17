import type { ApiError } from "../data/api.ts";

interface ApiMessageProps {
  loading: boolean;
  error: ApiError | null;
}

// Message affiché pendant un chargement depuis le back, ou en cas d'erreur.
// N'affiche rien quand les données sont arrivées.
export default function ApiMessage({ loading, error }: ApiMessageProps) {
  if (error) {
    // role="alert" : un lecteur d'écran annonce le message dès qu'il apparaît
    return (
      <p className="api-message api-message-error" role="alert">
        {error.message}
      </p>
    );
  }
  if (loading) return <p className="api-message">Chargement…</p>;
  return null;
}
