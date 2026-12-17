# Smart Shop : consignes pour le front

Projet de groupe (5 personnes) : site de vente de tours PC pré-construites. Ce fichier décrit la partie **front**, développée dans `frontend/`. Ne modifier que `frontend/` (le reste du dépôt appartient aux autres membres du groupe), sauf demande explicite.

## Façon de travailler
- L'auteur est étudiant : code simple et lisible, sans abstraction inutile ; expliquer brièvement les choix importants.
- Lire le code existant avant de modifier, et respecter ses conventions.
- Avancer par petites étapes (une page ou une fonctionnalité à la fois).
- Ne jamais ajouter de dépendance, faire un commit ou un push sans accord explicite. Ne jamais toucher à `main`.
- Interface en français ; identifiants du code en anglais (sauf si l'existant fait autrement).
- En cas de règle ambiguë (voir « Points à confirmer »), poser la question au lieu de deviner.

## Stack
- React + TypeScript (template Vite), IDE WebStorm.
- Privilégier `useState`, `useEffect` et les bases de React. Pas de bibliothèque d'état globale (Redux, Zustand...). Un Context React simple est possible si le partage d'état l'exige, après accord.
- Routage : `react-router` version 7.18.5.
- Données au format JSON : appels vers le back du groupe ; en attendant, fichiers JSON mockés dans `src/data/`.
- Styles : CSS simple avec variables CSS pour la charte (proposé, à adapter à l'existant).
- Structure proposée : `src/pages/`, `src/components/`, `src/types/`, `src/data/`, `src/hooks/`.

## Identité visuelle
- Logo : « Smart Shop » écrit en entier, le « o » de « Shop » remplacé par le symbole du bouton power, en cyan.
- Couleurs : bleu nuit `#0F172A`, cyan `#06B6D4`, blanc. Nuances de la maquette : `#1E293B` (bleu nuit clair), `#F1F5F9` (fond gris clair), `#E2E8F0` (bordures), `#475569` (texte secondaire), `#94A3B8` (texte secondaire sur fond sombre).
- Police : Inter.
- Accroche (une seule ligne) : « La tour PC qui vous correspond, configurée avec vous par notre assistant. »
- Maquette de l'accueil (validée, référence visuelle) : https://www.figma.com/design/HN6pHpgJTzNrSM5w3P7KVI
- Plan du site FigJam (pas encore à jour de la liste de souhaits) : https://www.figma.com/board/1LqULueuAiVxg74bObpeDX

## Routes
Toutes les routes se terminent par « / » (définitions de routes, `Link` et `navigate`).

| Route | Page |
|---|---|
| `/` | Accueil |
| `/articles/` | Articles (liste paginée) |
| `/articles/:id/` | Fiche détaillée d'un PC |
| `/chatbot/` | ChatBot |
| `/liste-de-souhaits/` | Liste de souhaits (proposé) |
| `/panier/` | Panier |
| `/panier/achat/` | Achat simulé (proposé) |
| `/connexion/` | Connexion |
| `/inscription/` | Créer un compte (proposé) |

## Header (menu)
- Toujours visibles : Accueil, Articles, ChatBot. Onglet actif souligné en cyan.
- Liste de souhaits et Panier : visibles seulement si le client est connecté (Panier avec compteur d'articles).
- Connexion : visible seulement si le client n'est pas connecté ; sinon, afficher son nom + prénom à la place.

## Pages
**Accueil** (maquette validée) : header sombre ; hero centré avec l'accroche et deux boutons (« Voir les articles » en cyan, « Parler à l'assistant » en contour) ; section « Promotions saisonnières » (bandeau + 3 cartes avec ancien prix barré et pastille de réduction) ; section « Les meilleurs produits » : 6 produits présentés par groupes de 3 dans un carrousel à onglets façon « Promotions et évènements » de Steam (flèches + points de pagination). Ne pas afficher la notion de « rentabilité » aux clients.

**Articles** : miniatures avec image, nom, prix et 1 à 2 infos clés (ex. processeur, carte graphique) ; lien vers la fiche. Chaque miniature a une option « liste de souhaits » et une option « panier ». Pagination par pages de x produits (proposé : 12 par page, grille 4 × 3).

**Fiche détaillée** : toutes les informations de la machine ; mêmes deux options (liste de souhaits et panier). Rendu 3D du PC : optionnel.

**ChatBot** : deux modes.
- « Je sais ce dont j'ai besoin » : le client saisit un prompt détaillé et reçoit une série de configs adaptées. S'il fournit déjà sa config : pistes d'amélioration et problèmes de compatibilité. Une partie « pensez à préciser » aide à bien rédiger le prompt.
- « Je cherche une config adaptée… » : série de questions pour construire un prompt assez détaillé (questions à définir plus tard).

**Liste de souhaits** : cartes semi-détaillées. Chaque produit peut être ajouté au panier ou retiré de la liste.

**Panier** : cartes semi-détaillées (nom, prix, quelques infos), retrait d'un article, bouton « Acheter ».

**Achat simulé** : procédure type Amazon / Steam (récapitulatif, paiement simulé, confirmation). Aucune transaction réelle.

**Connexion** : formulaire de connexion avec un lien vers « Créer un compte » (nom, prénom, mail, mot de passe).

## Règles métier
1. Le panier et la liste de souhaits ne sont utilisables que si le client est connecté. Sinon, leurs boutons mènent à `/connexion/` et leurs routes redirigent vers `/connexion/`.
2. Pas de doublon dans le panier : une config déjà au panier ne peut pas être ajoutée une seconde fois tant qu'elle s'y trouve (bouton grisé « Déjà au panier »). Même règle pour la liste de souhaits (proposé).
3. Un produit peut être à la fois dans la liste de souhaits et dans le panier. L'ajouter au panier depuis la liste de souhaits ne le retire pas de la liste.
4. Achat simulé : si la procédure est complétée, les produits achetés sont retirés du panier et de la liste de souhaits. Si elle est abandonnée, rien ne change.
5. Mémoire hors connexion : si la base de données est injoignable, les pages Panier et Liste de souhaits affichent la dernière liste mémorisée. Chaque ajout ou retrait est sauvegardé dans le navigateur (localStorage) et conservé d'une session à l'autre. Tant que la base est injoignable, ajouter ou retirer une config est impossible (message d'indisponibilité).

## Points à confirmer avec le groupe
- Onglet « Liste de souhaits » dans le header, visible seulement si connecté.
- Routes proposées : `/liste-de-souhaits/`, `/panier/achat/` (page ou fenêtre ?), `/inscription/`.
- Achat impossible quand la base est injoignable ; liste de souhaits sans doublon ; mémoire hors connexion appliquée au panier et à la liste de souhaits.
- Nombre de produits par page, format des JSON échangés avec le back, mécanisme de connexion (en attendant, état « connecté » simulé dans le front), comportement après création de compte.
- Questions du mode « Je cherche une config adaptée… ».
