# Front Smart Shop

Dossier du site React (Vite + React 19 + TypeScript), à générer avec le kit React
(modèle « Socle Routeur React ») directement dans ce dossier.

Dossiers attendus sous `src/` : `components`, `data`, `rules`, `pages`, `styles`.
Respecter la section 0 de kits/kit-react/GUIDE.md.

## Ce que le front doit faire (cahier des charges v0.6 : prompt front + modèle de données)

Plan du site : [`docs/schemas/plan-du-site.png`](../docs/schemas/plan-du-site.png).

- **Menu** : Accueil · Articles · ChatBot · Liste de souhaits et Panier (si connecté) · Connexion (sinon le prénom) · Admin (ADMIN).
- **Accueil** (`/`) : promotions saisonnières, meilleures ventes, mieux notées.
- **Articles** (`/articles`) : miniatures (image, nom, prix, 1-2 infos), 6 par page, ♡ ajouter aux souhaits, 🛒 ajouter au panier, prix = pièces + frais de montage, configs « incomplètes » non ajoutables, fiche complète `/articles/:id`.
- **ChatBot** (`/chatbot`) : 3 modes — « Je sais ce dont j'ai besoin » (+ « Pensez à préciser »), « Je cherche une config adaptée… » (questions), « Que penses-tu de ma config ? » (priorité 2).
- **Liste de souhaits** (`/souhaits`) : cartes semi-détaillées ; copie dans `localStorage` conservée d'une session à l'autre ; si l'API ne répond pas, la liste s'affiche en lecture seule.
- **Panier** (`/panier`) : une config au plus une fois, sans quantité, prix actuel ; « Valider » crée la commande VALIDÉE (prix figé) et retire les configs de la liste de souhaits ; refusé si une config est incomplète.
- Modèle de données : [`docs/modele-donnees.md`](../docs/modele-donnees.md).
- Technique : React simple (useState, useEffect), **react-router 7.18.5**, données en JSON.
