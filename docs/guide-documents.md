---
titre: Guide de génération de documents clairs et graphiques — Smart Shop
date: 2026-12-16
source: adapté du guide du projet OpenFront WB48 (mêmes règles générales, sans la partie propre au jeu)
public: toute l'équipe Smart Shop et toute session Claude du projet
---

# Générer des documents clairs et graphiques (Smart Shop)

**Règle d'or : tout compte rendu ou rapport contient des graphiques.** Un `.md` seul n'est jamais le
livrable final d'une analyse : il complète un document visuel.

## 1. Choisir le bon format

| Besoin | Format |
|---|---|
| Rapport chiffré (tests du chatbot, temps de réponse, prix du catalogue, avancement) | Page HTML autonome, graphiques SVG inline, publiée en Artifact privé |
| Compte rendu, plan, guide, revue de code | Claude Doc (exportable en PDF, Word, Markdown) |
| Cahier des charges | `.docx` versionné `v0.x` (numérotation choisie par Florian) dans `cahier-des-charges/` |
| Schémas (plan du site, MCD, architecture Docker) | Mermaid `.mmd` → SVG + PNG, intégrés au document qui en parle |
| Support de soutenance | PowerPoint aux couleurs de Smart Shop (section 5.2) |
| Mémo pour une session suivante, note technique | `.md` court (une page au plus) |

## 2. Structure d'un document

1. **Sur-titre** : type de document et date, en petites capitales.
2. **Titre** : une phrase qui donne la conclusion, pas le sujet
   (« Le chatbot répond en 40 s sans GPU, le streaming rend l'attente acceptable », pas « Tests du chatbot »).
3. **Chapeau** : deux lignes de contexte (version, machine, données utilisées).
4. **Encadré verdict** : la réponse en trois phrases au plus.
5. **Cartes chiffres clés** : 4 à 6 nombres.
6. **Sections** : **une section = une question = un graphique = une phrase de conclusion.** Le titre de section est lui-même une conclusion.
7. **Ce qui a marché / ce qui a manqué** (deux colonnes, vert / rouge).
8. **Recommandations numérotées.**
9. **Encadré limites** : ce que les données ne permettent pas de dire.
10. **Pied** : source des données, outil et commit utilisés.

Écriture : phrases complètes en français courant, vocabulaire du site (configuration, liste de souhaits,
boutique, assistant), pas de jargon de code dans les documents destinés au jury.

## 3. Mise en page

- Colonne de lecture centrée de 900 à 1040 px, paragraphes limités à 70 caractères.
- Fond doux, cartes blanches à bordure fine, pas d'ombres ; grands espaces entre sections.
- Grilles responsives (`repeat(auto-fit,minmax(260px,1fr))`), tableaux défilants sur mobile.
- Chiffres en police mono, `tabular-nums`, alignés à droite dans les tableaux.
- **Thème sombre automatique** (`prefers-color-scheme:dark`) : aucune couleur en dur, toujours `var(--…)`.

## 4. Graphiques

| Question | Graphique |
|---|---|
| Combien de temps répond le chatbot ? | Barres par mode / par question, seuil annoté (ex. 30 s) |
| Où part le budget d'une configuration ? | Barres empilées par pièce (CPU, GPU, RAM…) |
| Les configurations couvrent-elles tous les usages et budgets ? | Nuage de points prix × usage |
| Quelles règles R1 à R8 bloquent le plus ? | Barres horizontales triées |
| Où en est le projet ? | Gantt des lots avec jalons, ou barres de cartes Trello par liste |
| Un seul chiffre important | Carte chiffre clé, pas de graphique |

Règles : pas de camembert ni de 3D ; SVG inline généré par script (pas de bibliothèque JS en ligne) pour que la
page marche **hors connexion**, au vidéoprojecteur ; annoter les moments clés directement sur le graphique ;
légende collée au graphique ; chaque figure = titre court + SVG + légende qui dit quoi en conclure.
Lire le skill **dataviz** avant un nouveau type de graphique.

## 5. Couleurs

### 5.1 Rapports et comptes rendus (palette « encre et papier »)

| Rôle | Clair | Sombre |
|---|---|---|
| `--bg` fond | `#EDF1F0` | `#0F181C` |
| `--paper` cartes | `#FFFFFF` | `#16232A` |
| `--ink` texte | `#13222A` | `#E3ECEC` |
| `--muted` légendes | `#55666E` | `#97A9AE` |
| `--line` grilles | `#CBD6D6` | `#2A3B42` |
| Série 1 | `#1C6E8C` bleu | `#5BB3D3` |
| Série 2 | `#C0520E` orange | `#F08A4B` |
| Série 3 | `#7A4FA0` violet | `#B892DD` |
| Série 4 | `#3D8A6E` vert | `#6CC7A4` |
| Série 5 / autres | `#7D8A90` gris | `#A8B4B8` |
| Positif | `#4E7D3A` | `#86B96C` |
| Négatif | `#B23A3A` | `#E07474` |

Une couleur = une même chose dans tout le document (un usage, un lot, un membre) ; rouge et vert réservés au
négatif / positif ; cinq séries au plus, le reste en « autres » gris.

### 5.2 Ce qui se montre (site, PowerPoint, affiches)

Identité Smart Shop (doc « identité de groupe ») : bleu nuit `#0F172A`, cyan `#06B6D4`, blanc ;
police Inter ; logo « Smart Shop » en toutes lettres, le « o » de Shop en symbole power cyan.

## 6. Typographie des rapports

Titres : Bricolage Grotesque 800 ; texte : Source Sans 3, 17 px ; chiffres et étiquettes : JetBrains Mono 11-13 px.
Toujours des polices de repli système (`ui-sans-serif, system-ui`) : la page reste propre sans internet.

## 7. Images

Partir des **vraies captures du site**, ne jamais redessiner l'interface. Images intégrées en base64 dans la page.
Fichiers de moins de 15 Mo.

## 8. Export et publication

1. **Vérifier** 3 à 5 chiffres clés contre les données ; une seule prévisualisation.
2. **Données personnelles** : aucun vrai e-mail ni mot de passe dans un document ; comptes de démo seulement.
3. **Publier** : page HTML → Artifact privé (Florian décide du partage) ; Claude Doc → export PDF/Word ;
   impression : `break-inside:avoid` sur les figures.
4. **Ranger** sources et générateurs dans `docs/<sujet>/`, avec un `resume.md` d'une page.

## 9. Liste de contrôle avant de livrer

- [ ] Le titre et chaque titre de section disent une conclusion.
- [ ] Le verdict tient en trois phrases en haut de page.
- [ ] Au moins un graphique par section, avec titre, légende et phrase de conclusion.
- [ ] Les moments clés sont annotés sur les graphiques.
- [ ] Une couleur fixe par série ; rouge / vert seulement pour négatif / positif.
- [ ] Aucune couleur en dur : le thème sombre fonctionne.
- [ ] La page marche hors connexion (SVG inline, images en base64).
- [ ] Encadré « limites » présent si les données sont estimées.
- [ ] Aucune donnée personnelle réelle.

## 10. Économie pendant la production

Regarder la taille d'un fichier avant de le lire ; réutiliser un générateur existant ; scripts qui impriment
des résumés courts ; une seule prévisualisation, retouches par petites modifications.
