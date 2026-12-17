// Client connecté, tel que le front en a besoin pour l'affichage.
// Le format exact renvoyé par le back reste à confirmer avec le groupe.
export interface User {
  firstName: string;
  lastName: string;
  email: string; // unique (RG1) : sert aussi de clé pour son panier et sa liste de souhaits
}
