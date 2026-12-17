# Règles de compatibilité Smart Shop

<!--
Document lu par le RAG du chatbot (lot 3). Le chargement découpe ce fichier en un morceau par titre de niveau 2 (« ## »).
Règle d'écriture : chaque morceau doit se comprendre seul, sans « voir plus haut », car le RAG n'en envoie
que quelques-uns au modèle. On répète donc le contexte (ce qu'est une configuration, les unités) dans chaque morceau.
Les exemples chiffrés viennent du catalogue de test (init/InitData) : les mettre à jour si le catalogue change.
-->

## Ce qu'est une configuration Smart Shop

Smart Shop vend uniquement des tours PC complètes, appelées configurations, jamais de pièces à l'unité.
Une configuration contient toujours exactement : 1 processeur (CPU), 1 carte mère, 1 kit de mémoire vive (RAM),
0 ou 1 carte graphique (GPU), 1 alimentation, 1 boîtier, 1 refroidissement du processeur et 1 stockage.
Le prix d'une configuration est la somme des prix de ses pièces, plus les frais de montage.
Une configuration du catalogue respecte toujours les huit règles de compatibilité R1 à R8.
Le conseiller ne propose que des configurations du catalogue, ou la plus proche si aucune ne correspond exactement.

## R1 – Le socket du processeur doit être celui de la carte mère

Règle R1 de compatibilité Smart Shop : le socket du processeur est identique au socket de la carte mère.
Le socket est le support physique dans lequel on pose le processeur : un processeur ne rentre que dans une carte mère
du même socket. Sockets du catalogue : AM4 et AM5 pour AMD, LGA1700 et LGA1851 pour Intel.
Exemple conforme : le AMD Ryzen 5 7600 (socket AM5) avec la carte mère Gigabyte B650 GAMING X AX (socket AM5).
Exemple refusé : un Intel Core i5-14400F (socket LGA1700) sur une carte mère AM5.
Si un client décrit sa propre configuration avec deux sockets différents, il faut changer le processeur ou la carte mère.

## R2 – Le type de mémoire (DDR4 ou DDR5) doit être accepté par la carte mère et par le processeur

Règle R2 de compatibilité Smart Shop : le kit de mémoire vive (RAM) est du type accepté par la carte mère,
et le processeur supporte ce type. Une barrette DDR4 ne rentre pas dans un emplacement DDR5, et inversement.
Une carte mère accepte un seul type ; certains processeurs acceptent les deux.
Exemples : le AMD Ryzen 5 5600G n'accepte que la DDR4 ; les Ryzen 7000 et 9000 (AM5) n'acceptent que la DDR5 ;
l'Intel Core i5-14400F accepte DDR4 et DDR5, c'est la carte mère qui décide (MSI PRO B760M-A WIFI DDR4 : DDR4).
Exemple refusé : un kit DDR5 sur la carte mère MSI B550M PRO-VDH WIFI, qui est en DDR4.

## R3 – La mémoire doit tenir dans la carte mère (nombre de barrettes et capacité)

Règle R3 de compatibilité Smart Shop : le nombre de barrettes du kit de mémoire vive est inférieur ou égal
au nombre d'emplacements (slots) de la carte mère, et la capacité totale est inférieure ou égale au maximum
accepté par la carte mère.
Exemple conforme : un kit de 2 barrettes de 32 Go (64 Go) sur la Gigabyte B650 GAMING X AX (4 slots, 192 Go maximum).
Point d'attention : la carte mère ITX ASUS ROG STRIX B650-I n'a que 2 slots et accepte 96 Go au maximum.
Conseil : 16 Go suffisent pour la bureautique, 32 Go pour le jeu, 64 Go pour le montage vidéo, la 3D et le streaming.

## R4 – Le format de la carte mère doit être accepté par le boîtier

Règle R4 de compatibilité Smart Shop : le boîtier accepte le format de la carte mère.
Les formats, du plus petit au plus grand : ITX (mini), mATX (micro), ATX (standard).
Un boîtier est décrit par le plus grand format qu'il accepte, et il accepte aussi tous les formats plus petits :
un boîtier ATX accepte ATX, mATX et ITX ; un boîtier mATX accepte mATX et ITX ; un boîtier ITX accepte seulement ITX.
Exemple conforme : carte mère mATX MSI B550M PRO-VDH WIFI dans le boîtier Fractal Design Pop Mini Air (mATX).
Exemple refusé : une carte mère ATX dans le boîtier Cooler Master NR200P, qui est un boîtier ITX.

## R5 – La carte graphique doit tenir dans le boîtier (longueur)

Règle R5 de compatibilité Smart Shop : la longueur de la carte graphique, en millimètres, est inférieure ou égale
à la longueur de carte graphique maximale du boîtier.
Les cartes graphiques puissantes sont longues : l'ASUS TUF GeForce RTX 5080 mesure 348 mm.
Exemple conforme : la RTX 5080 (348 mm) dans le Lian Li O11 Dynamic EVO (jusqu'à 426 mm).
Exemple refusé : la RTX 5080 (348 mm) dans le Cooler Master NR200P (336 mm maximum).
Une configuration sans carte graphique n'est pas concernée par cette règle.

## R6 – Une carte graphique est obligatoire si le processeur n'a pas de partie graphique

Règle R6 de compatibilité Smart Shop : si le processeur n'a pas de partie graphique intégrée, la configuration
doit avoir une carte graphique, sinon l'écran reste noir.
Les processeurs Intel dont le nom finit par F (exemple : Core i5-14400F) n'ont pas de partie graphique.
Les processeurs avec partie graphique (exemples : AMD Ryzen 5 5600G, Ryzen 5 7600) peuvent se passer de carte
graphique pour la bureautique, la vidéo et les petits jeux, mais pas pour le jeu récent ni la 3D.
Exemple : la configuration « Bureau Essentiel » n'a pas de carte graphique, car son Ryzen 5 5600G affiche l'image seul.

## R7 – L'alimentation doit être assez puissante

Règle R7 de compatibilité Smart Shop : la puissance de l'alimentation, en watts (W), respecte deux conditions.
Condition 1 : puissance ≥ (TDP du processeur + TDP de la carte graphique + 75 W) × 1,3.
Le TDP est la consommation d'une pièce en charge ; les 75 W couvrent la carte mère, la mémoire, le stockage
et les ventilateurs ; le × 1,3 garde 30 % de marge pour les pics de consommation et la durée de vie.
Condition 2 : puissance ≥ alimentation recommandée par le fabricant de la carte graphique.
Exemple « Gamer 1440p » : Ryzen 5 7600 (65 W) + RTX 5070 (250 W) : (65 + 250 + 75) × 1,3 = 507 W,
et NVIDIA recommande 650 W pour la RTX 5070 : l'alimentation Corsair RM750e (750 W) convient.
Exemple « Gamer 4K Ultime » : (120 + 360 + 75) × 1,3 = 721,5 W et 850 W recommandés : alimentation de 1000 W.
Sans carte graphique, on compte 0 W pour elle : un PC de bureautique se contente de 450 W.

## R8 – Le refroidissement doit convenir au socket et tenir dans le boîtier

Règle R8 de compatibilité Smart Shop : le refroidissement du processeur est compatible avec le socket du processeur,
et il tient dans le boîtier.
Deux types de refroidissement : le ventirad (refroidissement à air, un radiateur et un ventilateur posés sur le
processeur) et le watercooling (un liquide amène la chaleur vers un radiateur fixé sur le boîtier).
Ventirad : sa hauteur en millimètres est inférieure ou égale à la hauteur de ventirad maximale du boîtier.
Exemple : le Noctua NH-D15 G2 (168 mm) tient dans le Fractal Design North (170 mm maximum).
Watercooling : la taille du radiateur (240 mm, 360 mm) est inférieure ou égale au radiateur maximal du boîtier.
Exemple : l'Arctic Liquid Freezer III 360 tient dans le Lian Li O11 Dynamic EVO (radiateur de 360 mm maximum),
mais pas dans le NZXT H5 Flow (280 mm maximum).

## Conseil – Bureautique, études et usage familial

Pour la bureautique (traitement de texte, navigation, visioconférence, études) et l'usage familial (photos, films),
un processeur avec partie graphique suffit : pas besoin de carte graphique (règle R6).
16 Go de mémoire et un SSD NVMe de 500 Go à 1 To rendent le PC rapide. Une alimentation de 450 à 650 W suffit.
Configurations du catalogue : « Bureau Essentiel » (la moins chère) et « Polyvalent Famille » (évolutive :
son alimentation de 650 W permet d'ajouter une carte graphique plus tard).

## Conseil – Jeu en 1080p (Full HD)

Pour jouer en 1080p (Full HD) dans les jeux récents, la carte graphique compte le plus : une RTX 5060 ou une
RX 9060 XT suffit. Un processeur 6 à 10 cœurs et 16 à 32 Go de mémoire évitent les ralentissements.
Configuration du catalogue : « Gamer 1080p » (Core i5-14400F, RTX 5060, 32 Go DDR4).
Pour un PC de jeu discret sous la télévision, voir le conseil « Petit PC de salon ».

## Conseil – Jeu en 1440p

Le 1440p (QHD) est plus exigeant que le 1080p : il faut une carte graphique de milieu de gamme supérieur,
avec au moins 12 Go de mémoire vidéo (VRAM), comme la RTX 5070. 32 Go de DDR5 sont conseillés.
Configuration du catalogue : « Gamer 1440p » (Ryzen 5 7600, RTX 5070 12 Go, 32 Go DDR5), à moins de 1 500 €.
C'est la configuration à proposer pour un budget d'environ 1 500 € en 1440p.

## Conseil – Jeu en 4K

La 4K demande la carte graphique la plus puissante (RTX 5080, 16 Go de VRAM) et un processeur rapide en jeu :
le Ryzen 7 7800X3D est le meilleur processeur de jeu du catalogue. Il faut une alimentation puissante (règle R7)
et un bon refroidissement. Configuration du catalogue : « Gamer 4K Ultime », la plus chère.

## Conseil – Streaming (jouer et diffuser en même temps)

Pour streamer, le processeur doit encoder la vidéo pendant que le jeu tourne : beaucoup de cœurs aident
(Core Ultra 7 265K, 20 cœurs), ainsi que 64 Go de mémoire pour garder ouverts le jeu, OBS et le navigateur.
Configuration du catalogue : « Streamer Pro » (Core Ultra 7 265K, RX 9070 XT 16 Go, 64 Go DDR5).

## Conseil – Création (montage vidéo, rendu 3D)

Pour le montage vidéo 4K et le rendu 3D, le nombre de cœurs du processeur et la quantité de mémoire comptent
le plus : 16 cœurs (Ryzen 9 9950X) et 64 Go de mémoire. Un SSD NVMe rapide de 2 To accélère le travail sur les
fichiers vidéo. Configuration du catalogue : « Studio Création ».

## Conseil – Petit PC de salon

Un PC de salon doit être petit et discret : carte mère ITX, boîtier ITX (règle R4), ventirad bas profil
(règle R8) et alimentation compacte au format SFX. Il sert aux films, au streaming et aux jeux en 1080p sur la télévision.
Configuration du catalogue : « Salon Compact » (Ryzen 5 7600, RX 9060 XT 16 Go, boîtier Cooler Master NR200P).

## Conseil – Ma pièce est-elle compatible ? Pièce que le catalogue ne connaît pas

Un client demande si sa propre pièce est compatible (sa carte graphique, son processeur, sa carte mère,
sa mémoire, son boîtier), mais ce modèle n'est pas dans le catalogue Smart Shop, par exemple une ancienne
carte graphique ou une pièce d'occasion.
Le conseiller ne connaît pas ses caractéristiques (socket, longueur, consommation) : il la signale comme
« non vérifiable » au lieu de deviner. Il indique quelles règles le client doit vérifier lui-même (R1 socket,
R2 type de mémoire, R5 longueur de la carte graphique, R7 puissance de l'alimentation), puis propose la
configuration du catalogue la plus proche du besoin.
Il signale aussi les pièces manquantes : une configuration a toujours un processeur, une carte mère, de la mémoire,
une alimentation, un boîtier, un refroidissement et un stockage, et une carte graphique si le processeur n'a pas
de partie graphique (règle R6).
