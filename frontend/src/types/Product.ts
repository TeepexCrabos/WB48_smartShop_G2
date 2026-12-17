// Un PC (une « config ») tel que le front l'affiche.
// Le format exact renvoyé par le back reste à confirmer avec le groupe.
export interface Product {
  id: number;
  name: string;
  cpu: string;      // processeur, ex. « Core i5-12400F »
  gpu: string;      // carte graphique, ex. « RX 6600 »
  ram: string;      // ex. « 16 Go »
  storage: string;  // ex. « SSD 1 To »
  price: number;    // prix actuel en euros
  oldPrice?: number; // prix avant promotion (absent si le PC n'est pas en promo)
  rating: number;   // note moyenne des clients, sur 5
  highlight?: string; // mise en avant sur l'accueil : « Meilleure vente » ou « Mieux noté »
}
