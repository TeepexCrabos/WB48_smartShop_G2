import { useParams } from "react-router";

// Fiche détaillée d'un PC (route « /articles/:id/ »).
// Page provisoire : affiche seulement l'identifiant lu dans l'adresse.
export default function ArticleDetailPage() {
  // useParams lit la partie « :id » de l'adresse, par exemple « 3 » dans /articles/3/
  const { id } = useParams();

  return (
    <section className="page">
      <h1>Fiche du PC n° {id}</h1>
    </section>
  );
}
