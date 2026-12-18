# Smart Shop : consignes propres au front

Ce fichier ne contient que ce qui concerne le front (`frontend/`). Pour tout le reste (projet, stack du back, conventions du kit, comptes de test, règles de travail), voir le [`CLAUDE.md` à la racine](../CLAUDE.md), qui fait foi. Ce que le front doit faire : [`LISEZMOI.md`](LISEZMOI.md). Modèle de données : [`docs/modele-donnees.md`](../docs/modele-donnees.md).

## Périmètre et façon de travailler
- Ne modifier que `frontend/` (le reste du dépôt appartient aux autres membres du groupe), sauf demande explicite.
- Ne jamais ajouter de dépendance, faire un commit ou un push sans accord explicite. Ne jamais toucher à `main`.
- L'auteur est étudiant : code simple et lisible, sans abstraction inutile. Avancer par petites étapes (une page ou une fonctionnalité à la fois).
- Interface en français.
- En cas de règle ambiguë (voir « Points à confirmer »), poser la question au lieu de deviner.

## Technique
- React + TypeScript (Vite), `useState` / `useEffect`, pas de bibliothèque d'état globale. Routage : `react-router` 7.18.5.
- Dossiers de `src/` (LISEZMOI) : `components`, `data` (données, types, sauvegarde navigateur, appels à l'API), `rules` (règles : validation, affichage des prix, réponses rapides du ChatBot), `pages`, `styles`.
- Styles : CSS simple avec variables pour la charte. Petits écrans : deux paliers, 1000 px et 700 px, en fin de chaque fichier CSS.
- Prix : sans centimes s'ils sont entiers, sinon avec deux décimales (« 1 349 € », « 1 349,50 € »).
- Données : toujours celles du back, par `api()` (`src/data/api.ts`), jamais de données inventées. Adresses en `/api/...` : proxy Vite en dev (`vite.config.ts`), nginx dans Docker. Types des réponses dans `src/data/types.ts` (noms des champs du back, en français).
- Client connecté (avec son jeton JWT) dans `localStorage` : il reste connecté dans un nouvel onglet, et la déconnexion vaut pour tous les onglets. Panier et liste de souhaits gardés en base par le back (`/api/panier/`, `/api/liste-souhaits/`, `src/data/useCustomerLists.ts`) ; copie de la dernière liste reçue dans `localStorage` (`smartshop.panier.<email>`, `smartshop.souhaits.<email>`) pour l'affichage hors ligne (règle 5).
- Jeton expiré : `api()` le renouvelle tout seul. Si le back refuse, `App.tsx` déconnecte le client et affiche « Votre session a expiré ». Si le serveur ne répond pas, le client reste connecté (hors ligne, règle 5).
- Adresses de l'API toujours avec le `/` final (`/configs/3/`).

## Identité visuelle
- Logo : « Smart Shop » écrit en entier, le « o » de « Shop » remplacé par le symbole du bouton power, en cyan.
- Couleurs : bleu nuit `#0F172A`, cyan `#06B6D4`, blanc. Nuances de la maquette : `#1E293B` (bleu nuit clair), `#F1F5F9` (fond gris clair), `#E2E8F0` (bordures), `#475569` (texte secondaire), `#94A3B8` (texte secondaire sur fond sombre).
- Police : Inter (hébergée avec le site, `public/fonts/`).
- Accroche (une seule ligne) : « La tour PC qui vous correspond, configurée avec vous par notre assistant. »
- Maquette de l'accueil (validée, référence visuelle) : https://www.figma.com/design/HN6pHpgJTzNrSM5w3P7KVI

## Routes
Toutes les routes se terminent par « / » (définitions de routes, `Link` et `navigate`).

| Route | Page |
|---|---|
| `/` | Accueil |
| `/articles/` | Articles (6 PC par page, comme le back) |
| `/articles/:id/` | Fiche détaillée d'un PC |
| `/chatbot/` | ChatBot |
| `/souhaits/` | Liste de souhaits |
| `/panier/` | Panier |
| `/panier/achat/` | Achat (paiement simulé, commande enregistrée par le back) |
| `/commandes/` | Mes commandes (historique du client) |
| `/connexion/` | Connexion |
| `/inscription/` | Créer un compte |
| `/admin/` | Renvoie vers `/admin/pieces/` |
| `/admin/pieces/` | Admin : liste des pièces |
| `/admin/pieces/nouvelle/` | Admin : créer une pièce |
| `/admin/pieces/:id/` | Admin : modifier une pièce |
| `/admin/configs/` | Admin : liste des configurations |
| `/admin/configs/nouvelle/` | Admin : créer une configuration |
| `/admin/configs/:id/` | Admin : modifier une configuration |
| `/admin/commandes/` | Admin : toutes les commandes (lecture seule) |
| `/admin/utilisateurs/` | Admin : comptes (désactiver, réactiver) |

Routes `/admin/...` : réservées au rôle ADMIN. Un client est renvoyé à l'accueil, un visiteur vers `/connexion/`.

## Header (menu)
- Toujours visibles : Accueil, Articles, ChatBot. Onglet actif souligné en cyan.
- Liste de souhaits, Panier et Mes commandes : visibles seulement si le client est connecté (Panier avec compteur d'articles).
- Connexion : visible seulement si le client n'est pas connecté ; sinon, afficher son prénom (le back ne renvoie pas le nom) et « Déconnexion ».

## Pages
**Accueil** (maquette validée) : header sombre ; hero centré avec l'accroche et deux boutons (« Voir les articles » en cyan, « Parler à l'assistant » en contour) ; section « Promotions saisonnières » (bandeau + 3 cartes avec ancien prix barré et pastille de réduction) ; section « Les meilleurs produits » : 6 produits présentés par groupes de 3 dans un carrousel à onglets façon « Promotions et évènements » de Steam (flèches + points de pagination). Ne pas afficher la notion de « rentabilité » aux clients.

**Articles** : miniatures avec image, nom, prix et 1 à 2 infos clés (ex. processeur, carte graphique) ; lien vers la fiche. Chaque miniature a une option « liste de souhaits » et une option « panier ». 6 PC par page (grille 3 × 2).

**Fiche détaillée** : toutes les informations de la machine ; mêmes deux options (liste de souhaits et panier). Rendu 3D du PC : optionnel.

**ChatBot** : deux modes, une seule conversation. Les réponses viennent de l'IA du back (`src/data/chat.ts`, `src/data/useChat.ts`). L'assistant finit sa réponse par `[RECHERCHE]` ou `[ANALYSE]` : le site enlève ce repère et appelle `/api/chat/proposer/` ou `/api/chat/analyser/`. L'identifiant, le mode et la dernière proposition sont dans `sessionStorage` (`smartshop.chat`) ; les messages sont relus dans le back.
- « Je sais ce dont j'ai besoin » : le client saisit un prompt détaillé et reçoit une série de configs adaptées. S'il fournit déjà sa config : pistes d'amélioration et problèmes de compatibilité. Une partie « pensez à préciser » aide à bien rédiger le prompt.
- « Je cherche une config adaptée… » : série de questions pour construire un prompt assez détaillé.

**Liste de souhaits** : cartes semi-détaillées. Chaque produit peut être ajouté au panier ou retiré de la liste.

**Panier** : cartes semi-détaillées (nom, prix, quelques infos), retrait d'un article, bouton « Acheter ».

**Achat** : procédure type Amazon / Steam (récapitulatif, paiement simulé, confirmation). Aucune transaction réelle, mais la commande est enregistrée par le back (`POST /api/panier/valider/`).

**Mes commandes** : commandes validées du client (numéro, date, PC et prix payés, total). Si un PC coûte plus cher aujourd'hui, l'écart est mis en valeur. Lien vers la fiche seulement si le PC est encore en vente, sinon « Plus en vente ».

**Connexion** : formulaire de connexion avec un lien vers « Créer un compte » (nom, prénom, mail, mot de passe).

## Règles métier
1. Le panier et la liste de souhaits ne sont utilisables que si le client est connecté. Sinon, leurs boutons mènent à `/connexion/` et leurs routes redirigent vers `/connexion/`.
2. Pas de doublon dans le panier : une config déjà au panier ne peut pas être ajoutée une seconde fois tant qu'elle s'y trouve (bouton grisé « Déjà au panier »). Même règle pour la liste de souhaits.
3. Un produit peut être à la fois dans la liste de souhaits et dans le panier. L'ajouter au panier depuis la liste de souhaits ne le retire pas de la liste.
4. Achat simulé : si la procédure est complétée, les produits achetés sont retirés du panier et de la liste de souhaits. Si elle est abandonnée, rien ne change.
5. Mémoire hors connexion : si la base de données est injoignable, les pages Panier et Liste de souhaits affichent la dernière liste mémorisée. Chaque ajout ou retrait est sauvegardé dans le navigateur (localStorage) et conservé d'une session à l'autre. Tant que la base est injoignable, ajouter ou retirer une config est impossible (message d'indisponibilité).

## Points à confirmer avec le groupe
- Achat simulé : page `/panier/achat/` (choix actuel) ou fenêtre ?
- Achat impossible quand la base est injoignable ; mémoire hors connexion appliquée au panier et à la liste de souhaits.
- Questions du mode « Je cherche une config adaptée… » (Trello : 8 questions validées par le lead dev).
