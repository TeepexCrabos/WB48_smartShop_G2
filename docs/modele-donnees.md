# SmartShop – Analyse et modèle de données v1

> Recopie du Google Doc de JOUAN (16/12/2026). Le Google Doc reste la source ; ce fichier est mis à jour avec lui. Schéma : `schemas/modele-donnees.png` (source Mermaid : `schemas/modele-donnees.mmd`).

![Modèle de données](schemas/modele-donnees.png)

16 décembre 2026 – JOUAN (analyse et BDD). Ce document fixe les règles de gestion, le dictionnaire de données, les cardinalités du MCD et le MLD PostgreSQL. Il complète le cahier des charges v0.6 et le remplace sur les points marqués « nouveau ». Les noms exacts des colonnes techniques (identifiant, suppression logique) suivent le socle ETNC.

## 1. Ce qui change par rapport au cahier des charges v0.6

- Nouveau : panier. Un vrai panier, séparé de la liste de souhaits, réservé aux clients connectés. Une commande peut contenir plusieurs configurations. À faire valider par le PO : cela change le lot 2 (page Panier côté front, routes côté back).
- Nouveau : prix d'une configuration calculé = somme des prix de ses pièces + frais de montage. Il n'est jamais saisi.
- Nouveau : configuration incomplète. Quand une pièce est supprimée (suppression logique), les configurations qui l'utilisent sont affichées « incomplètes ».

## 2. Règles de gestion

### Comptes

- RG1 – Un utilisateur s'inscrit avec son nom, son prénom, son e-mail et un mot de passe. L'e-mail est unique. Le mot de passe est stocké haché.
- RG2 – Un utilisateur a un rôle : CLIENT ou ADMIN. L'administrateur a les droits du client plus l'administration.
- RG3 – L'administrateur peut désactiver un utilisateur. Un utilisateur désactivé ne peut plus se connecter.
- RG4 – Un visiteur non connecté consulte la boutique et utilise le chatbot. Il doit se connecter pour utiliser la liste de souhaits, le panier ou commander.

### Catalogue

- RG5 – Une pièce a un nom, un prix, une marque et un seul type : processeur, carte mère, mémoire, carte graphique, alimentation, boîtier, refroidissement ou stockage.
- RG6 – Le socket, le type de mémoire, le format de carte mère, l'usage, le rôle et le statut de commande sont choisis dans des listes fermées, jamais tapés librement.
- RG7 – Un boîtier est décrit par le plus grand format de carte mère qu'il accepte (ITX < mATX < ATX) : il accepte aussi tous les formats plus petits.
- RG8 – Un refroidissement est compatible avec un ou plusieurs sockets.
- RG9 – Un processeur indique s'il supporte la DDR4, la DDR5, ou les deux.
- RG10 – Les pièces et les configurations ne sont jamais effacées : elles sont supprimées logiquement.

### Configurations

- RG11 – Une configuration contient exactement : 1 processeur, 1 carte mère, 1 kit mémoire, 0 ou 1 carte graphique, 1 alimentation, 1 boîtier, 1 refroidissement et 1 stockage.
- RG12 – Une configuration respecte les règles de compatibilité R1 à R8 (cahier des charges, section 5). Elles sont vérifiées à chaque enregistrement par l'administrateur et avant d'afficher une proposition du chatbot.
- RG13 – Le prix d'une configuration est calculé : somme des prix de ses pièces + frais de montage. Il suit les changements de prix des pièces.
- RG14 – Une configuration a un usage principal, une note sur 5 (fixée dans les données de test) et au plus une promotion à la fois (pourcentage, date de début, date de fin).
- RG15 – Le nombre de ventes d'une configuration est calculé à partir des commandes validées. Il n'est pas stocké.
- RG16 – Une configuration dont une pièce est supprimée est affichée comme incomplète. Elle ne peut être ni ajoutée à une liste de souhaits ou à un panier, ni commandée. Si elle s'y trouve déjà, elle y reste, marquée incomplète.

### Liste de souhaits, panier et commandes

- RG17 – Une configuration apparaît au plus une fois dans la liste de souhaits d'un client, sans quantité ni note.
- RG18 – Le panier est une commande au statut PANIER. Un client a au plus un panier.
- RG19 – Une configuration apparaît au plus une fois dans une commande, sans quantité (les clients sont des particuliers).
- RG20 – Tant que la commande est un panier, le prix affiché est le prix actuel calculé (RG13).
- RG21 – La validation du panier est refusée si une de ses configurations est incomplète.
- RG22 – À la validation : le prix de chaque ligne est figé (prix payé), le statut passe à VALIDÉE, la date de validation est enregistrée, et les configurations commandées sont retirées de la liste de souhaits. Aucun paiement n'est demandé (achat simulé).

## 3. Dictionnaire de données

| Entité | Attributs | Remarques |
|---|---|---|
| UTILISATEUR | id, nom, prénom, email, mot_de_passe, rôle, actif, date_création | Une seule table pour client et admin (RG2) |
| MARQUE | id, nom | Choisie dans une liste par l'admin |
| SOCKET | id, libellé | Référentiel des sockets (AM4, AM5, LGA1700…) |
| PIÈCE | id, nom, prix, image, type_pièce, supprimé | Partie commune à tous les types |
| PROCESSEUR | supporte_ddr4, supporte_ddr5, tdp_w, graphique_intégré, nb_cœurs, fréquence_ghz | R1, R2, R6, R7 |
| CARTE_MÈRE | type_mémoire, format, nb_slots_ram, ram_max_go, chipset | R1 à R4 |
| MÉMOIRE | type_mémoire, nb_barrettes, capacité_totale_go, fréquence_mhz | Un kit (R2, R3) |
| CARTE_GRAPHIQUE | longueur_mm, tdp_w, alim_recommandée_w, vram_go | R5, R7 |
| ALIMENTATION | puissance_w, certification | R7 |
| BOÎTIER | format_max, longueur_gpu_max_mm, hauteur_ventirad_max_mm, radiateur_max_mm | R4, R5, R8 (RG7) |
| REFROIDISSEMENT | type (AIR / WATERCOOLING), hauteur_mm, taille_radiateur_mm | R8 ; sockets via RG8 |
| STOCKAGE | type (NVME / SATA / HDD), capacité_go | Affichage |
| CONFIGURATION | id, nom, description, usage_principal, frais_montage, image, note, promo_pourcentage, promo_début, promo_fin, supprimé | Prix et nombre de ventes calculés (RG13, RG15) |
| COMMANDE | id, statut (PANIER / VALIDÉE), date_création, date_validation | Le panier est une commande (RG18) |
| LIGNE_COMMANDE | prix_unitaire_payé | Vide tant que c'est un panier (RG20, RG22) |

Données calculées, jamais stockées : prix d'une configuration, total d'une commande, nombre de ventes, consommation totale (R7).

## 4. MCD : associations et cardinalités (notation Merise)

La cardinalité est écrite à côté de l'entité concernée : « UTILISATEUR (0,n) » se lit « un utilisateur participe à 0 à n commandes ».

| Association | Entité A | Card. A | Card. B | Entité B |
|---|---|---|---|---|
| passer | UTILISATEUR | (0,n) | (1,1) | COMMANDE |
| contenir (ligne de commande, porte prix_unitaire_payé) | COMMANDE | (1,n) | (0,n) | CONFIGURATION |
| souhaiter (liste de souhaits) | UTILISATEUR | (0,n) | (0,n) | CONFIGURATION |
| avoir pour processeur (idem carte mère, mémoire, alimentation, boîtier, refroidissement, stockage) | CONFIGURATION | (1,1) | (0,n) | PROCESSEUR… |
| avoir pour carte graphique | CONFIGURATION | (0,1) | (0,n) | CARTE_GRAPHIQUE |
| être fabriquée par | PIÈCE | (1,1) | (0,n) | MARQUE |
| avoir pour socket | PROCESSEUR / CARTE_MÈRE | (1,1) | (0,n) | SOCKET |
| être compatible avec | REFROIDISSEMENT | (1,n) | (0,n) | SOCKET |

Héritage : PIÈCE est spécialisée en 8 sous-types avec la contrainte XT (exclusion + totalité) : chaque pièce est exactement d'un type. En JPA : héritage JOINED (une table commune + une table par type, liées par le même identifiant).
Note : une commande au statut PANIER peut être vide ; la cardinalité (1,n) s'applique aux commandes validées.

## 5. MLD (PostgreSQL)

Notation : souligné = clé primaire, # = clé étrangère.
- utilisateur (id, nom, prenom, email UNIQUE, mot_de_passe, role, actif, date_creation)
- marque (id, nom UNIQUE)
- socket (id, libelle UNIQUE)
- piece (id, nom, prix, image, type_piece, supprime, #id_marque)
- processeur (#id, #id_socket, supporte_ddr4, supporte_ddr5, tdp_w, graphique_integre, nb_coeurs, frequence_ghz)
- carte_mere (#id, #id_socket, type_memoire, format, nb_slots_ram, ram_max_go, chipset)
- memoire (#id, type_memoire, nb_barrettes, capacite_totale_go, frequence_mhz)
- carte_graphique (#id, longueur_mm, tdp_w, alim_recommandee_w, vram_go)
- alimentation (#id, puissance_w, certification)
- boitier (#id, format_max, longueur_gpu_max_mm, hauteur_ventirad_max_mm, radiateur_max_mm)
- refroidissement (#id, type, hauteur_mm, taille_radiateur_mm)
- refroidissement_socket (#id_refroidissement, #id_socket)
- stockage (#id, type, capacite_go)
- configuration (id, nom, description, usage_principal, frais_montage, image, note, promo_pourcentage, promo_debut, promo_fin, supprime, #id_processeur, #id_carte_mere, #id_memoire, #id_carte_graphique (NULL autorisé), #id_alimentation, #id_boitier, #id_refroidissement, #id_stockage)
- liste_souhaits (#id_utilisateur, #id_configuration)
- commande (id, statut, date_creation, date_validation, #id_utilisateur)
- ligne_commande (#id_commande, #id_configuration, prix_unitaire_paye)
Dans les tables de sous-types, id est à la fois clé primaire et clé étrangère vers piece(id).

## 6. Contraintes à poser en base

- Listes fermées (RG6) : CHECK sur role, statut, type_memoire, format, format_max, usage_principal, type (refroidissement, stockage), type_piece.
- Prix et frais de montage ≥ 0 ; note entre 0 et 5 ; promo_pourcentage entre 0 et 100.
- Promotion : les trois champs sont tous remplis ou tous vides, et promo_debut ≤ promo_fin.
- Processeur : au moins un des deux booléens supporte_ddr4 / supporte_ddr5 est vrai.
- Commande : si statut = 'VALIDEE', date_validation n'est pas vide.
- Un seul panier par client (RG18) : index unique partiel sur commande(id_utilisateur) limité à statut = 'PANIER'.
- Clés étrangères de configuration en NOT NULL, sauf id_carte_graphique (RG11).
Règles vérifiées par le back-end (pas par la base) : R1 à R8 (RG12), configuration incomplète (RG16, RG21), transaction de validation du panier (RG22).

## 7. Points encore ouverts

- Simplifications à assumer à l'oral ou à revoir : un seul stockage par configuration, un seul usage principal, note fixée dans les données de test.
- Panier : à valider par le PO (impact sur le lot 2 et le Front prompt).
- Le cahier des charges v0.6 n'intègre pas encore le panier, le prix calculé ni la configuration incomplète.
- Mémoire du chatbot et vecteurs du RAG : en mémoire, hors base (cahier des charges, section 6).
