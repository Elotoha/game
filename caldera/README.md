# Caldera

Jeu d’arcade Android hors ligne en paysage, à partir d’Android 7 avec OpenGL ES 3.0.

[**Télécharger Caldera 4.2**](../downloads/caldera-v4.2.apk) · [Aperçu du combat et du Kraken](kraken.mp4) · [Aperçu de l’hyperespace](hyperspace.mp4)

Les deux vidéos montrent le rendu OpenGL hors téléphone, sans les éléments dessinés par Android.

## 4.2 · Trous noirs et accès rapide

Depuis l’accueil, touche **Secteurs** pour commencer au secteur 1, à une dizaine débloquée ou au plus haut secteur atteint. Les flèches permettent toujours de sélectionner les secteurs un par un. **Course 3D** propose les mêmes raccourcis pour l’entraînement. Le premier parcours correspond au tunnel du premier boss.

Dans ces deux menus, **Défi trou noir** lance une simulation du secteur 6 sans modifier la progression. **Campagne** relance le plus haut secteur débloqué. En pause, **Quitter vers l’accueil** termine l’essai. Le bouton **Menu musique** conserve la partie en cours.

Aux secteurs 6 et 24, puis tous les 30 secteurs, un astéroïde noir déforme le ciel et attire ton vaisseau, les tirs et les rochers voisins. Détruis-le pour affaiblir son attraction. Les fragments restent noirs.

![Simulation du puits gravitationnel, sans interface Android](singularity.png)

## 4.1 · Onde temporaire et poursuite en hyperespace

Ramasse la capsule violette aux cercles concentriques pour activer **ONDE** pendant 10 secondes de combat. Une voix annonce « Gravity pulse ». La première impulsion part au ramassage, les suivantes après 4,2 et 8,4 secondes. Le compteur indique le temps restant. Ramasser une autre capsule renouvelle la durée sans cumuler les émetteurs. La pause et le passage en hyperespace suspendent le décompte.

Dans **Course 3D**, la caméra suit le vaisseau de près en bas de l’écran. Le viseur et le prochain anneau passent au vert quand tu es aligné. Le radar en haut à droite montre ta position en blanc, le prochain anneau en doré ou en vert et le rocher proche en rouge. Le bord du radar s’allume quand tu longes la paroi.

Les rochers du tunnel utilisent trois maillages irréguliers avec des cratères, une rotation sur trois axes et un éclairage qui change avec leur position. Une ombre mobile sur les parois et les renforts du tunnel aide à estimer la distance.

## 4.0 · Kraken et combat en 3D

Touche **Défi Kraken** en haut de l’accueil pour affronter le boss directement. Ce duel ne modifie ni les secteurs débloqués, ni les rangs, ni le record. En campagne, le Kraken arrive au secteur **25**, puis tous les 30 secteurs.

Le Kraken suit ton vaisseau et tourne pour interposer un de ses six bras entre tes tirs et son réacteur. L’arc bleu indique le bouclier actif. Sous la jauge du cœur, les six segments indiquent la résistance des bras. Deux bras servent de boucliers, deux pinces attirent le vaisseau à courte portée et deux émetteurs violets projettent des ondes répulsives. Chaque bras intact peut prendre la relève en défense.

Détruis le bras de garde pour ouvrir une brèche. Tu as environ une demi-seconde avant que le bras suivant commence à déployer son bouclier. Change de côté pour prendre de vitesse la rotation du Kraken. Les bras détruits ne repoussent pas.

La caméra reste au-dessus du combat. Le vaisseau, les astéroïdes, les étoiles ennemies et le Kraken sont des maillages 3D. Le rendu utilise une carte de profondeur pour les ombres, des lumières mobiles pour les tirs et les explosions, des reflets du ciel sur le métal et un volume de gaz pour les déflagrations. Le diamant simule la réfraction et trois réflexions internes. Les impacts produisent un bref éclat sans dessiner de fissures. À la rupture, huit morceaux reprennent chacun une partie de la géométrie du rocher.

Les anciens boss, les autres ennemis, plusieurs effets et l’interface conservent leurs graphismes Android en surimpression.

## Commandes et progression

Au menu, les flèches autour du secteur permettent de choisir le départ. Le plus haut secteur atteint est sauvegardé localement dès son arrivée. Installe les mises à jour par-dessus la version existante pour conserver cette progression. La 1.4 ne mémorisait pas le secteur. La première migration depuis une ancienne version débloque donc les secteurs 1 à 7. Un départ depuis un secteur remet le score à zéro et fournit les équipements correspondants.

En pause, choisis Menu musique, change de morceau et touche Reprendre pour poursuivre exactement la partie en cours. Cette reprise en mémoire dure tant que l’application reste ouverte. Pendant les transitions, tu peux manœuvrer sans danger.

Sur la moitié gauche, pose le pouce puis déplace-le pour appliquer une poussée. Relâche pour dériver ou pousse à contre-sens pour freiner. Sur la moitié droite, maintiens pour tirer et glisse pour orienter le canon. Le point de départ de chaque geste sert de centre au joystick.

Chaque secteur a un thème (magma, cristal ou basalte). Une double sonnerie annonce les arrivées par les bords. Les roches bleues sont plus rapides et enlèvent deux points de coque. Les gros astéroïdes demandent 20 impacts simples en gris, 40 en bleu et 80 en or. Les fragments gardent les mêmes rapports de résistance. Les fragments sont protégés pendant 0,58 seconde. Les étoiles arrivent en formation de trois puis quatre dans les secteurs pairs ordinaires à partir du quatrième.

Tous les dix secteurs, quatre rencontres spéciales reviennent. Avalanche (4) fait entrer cinq rochers gris en quinconce. Essaim (7) réunit des étoiles, un Faucon, un Scarabée et un Sismique sans aucun rocher. Diamant (8) te donne 59 secondes pour briser un seul cristal et ses fragments, avec NOVA pendant 20 secondes, les missiles rapides et le plasma pendant 9 secondes. À taille égale, le diamant résiste quatre fois plus que l’or (320, 128 puis 64 points de vie). Ruée vers l’or (9) te donne 59 secondes pour détruire trois rochers en or et leurs fragments.

Le vaisseau gagne un équipement permanent pour le reste de la partie aux secteurs 2 et 3. Les deux canons latéraux tirent en même temps que le canon principal. À partir du secteur 3, une tourelle lance-flammes rétractable vise la cible la plus proche à portée sur 360° et tire par courtes rafales. Dès le secteur 8, elle tire en continu tant qu’une cible est à portée.

Un boss apparaît tous les cinq secteurs. Aux secteurs ordinaires de boss, le Colosse alterne avec Glacier, qui émet une onde avant sa charge. À partir du secteur 10, un traqueur peut le rejoindre. Le couloir rouge annonce sa charge. Écarte-toi latéralement pour éviter de perdre deux points de coque. Sa destruction rapporte 5 000 points et répare un point de coque.

Tous les quinze secteurs, le Titan arrive seul. Il détache une plaque de blindage qui file vers toi puis revient. Reste hors de sa trajectoire au retour. Quatre capsules se libèrent à mesure que le Titan perd ses 570 points de vie. Chaque boss détruit laisse une capsule NOVA.

Détruis toutes les cibles avant la fin du compte à rebours. La limite passe de 42 à 30 secondes dans les secteurs ordinaires. Les boss disposent de 48 secondes, sauf le Titan et Janus qui en ont 59. À zéro, un traqueur rejoint les cibles restantes, ou deux à partir du secteur 8. Détruis-les pour passer au secteur suivant, sans nouvelle limite de temps. Les destructions espacées de moins de 2,4 secondes multiplient le score jusqu’à ×8.

- Le Traqueur indique sa trajectoire avant de charger. Esquive sur le côté puis profite de son ralentissement pour riposter.
- La Vipère zigzague puis ralentit brièvement.
- Le Vortex attire le vaisseau par impulsions. Éloigne-toi des anneaux violets ou utilise un bouclier.
- Le Faucon anticipe tes déplacements pour intercepter ta trajectoire.
- Le Scarabée se scinde en deux petits poursuivants rapides à sa destruction.
- Le Sismique envoie des sphères qui grossissent et perdent de la force. Elles traversent ton vaisseau sans dégâts et l’accélèrent vers l’extérieur du nuage, surtout près du centre. Elles repoussent aussi les astéroïdes.
- Les robots éclatent au contact des rochers. La Ruche remplace chaque robot détruit après un court délai. Détruis le porteur pour arrêter les renforts.

Un transport doré peut traverser le secteur une seule fois. Trente-huit tirs simples suffisent pour récupérer 1 500 points et faire apparaître deux capsules, bouclier et missiles. Tu peux aussi le laisser passer.

Approche-toi des capsules pour les attirer. Les effets peuvent se cumuler.

- M améliore la vitesse, la poussée et la rotation jusqu’à trois fois par partie.
- III active le tir triple pendant 9 secondes.
- » double la cadence pendant 9 secondes.
- L active le laser pendant 9 secondes. Maintiens le rayon sur la même cible pour augmenter sa puissance. Si tu perds la cible, maintiens le tir et retrouve-la dans les deux secondes pour conserver la charge. Le cercle doré indique le délai restant. Si tu gardes le bouton enfoncé, le laser repart une demi-seconde après son extinction. Laser et plasma se remplacent mutuellement.
- P lance des boules de plasma à courte portée pendant 9 secondes.
- ▲ arme les missiles guidés pendant 9 secondes. Maintiens le tir pour les lancer. Relâcher coupe les prochains départs, les missiles déjà en vol continuent à poursuivre leur cible. Dès le secteur 6, la cadence augmente.
- ◎ déclenche les ondes gravitationnelles pendant 10 secondes. Les gros astéroïdes subissent un seul dégât par onde et 5 % de la poussée habituelle. Ils conservent leur rotation.
- ★ appelle NOVA pendant 20 secondes. Ce compagnon orbite autour du vaisseau et vise les menaces proches, même quand tu ne tires pas. Une nouvelle capsule renouvelle la durée.
- ◈ protège la coque et endommage les roches au contact pendant 4 secondes.
- + répare un point de coque.

Orbit ouvre le menu d’accueil. Les flèches sous Décoller permettent de choisir et de mémoriser le premier morceau de la partie. Par défaut, la playlist commence par Course contre le destin, puis enchaîne Gravity Well Toll, Ignite the Drive, Éclipse, Orbit, Redline et Seismic avant de revenir au début. La musique s’arrête en pause et reprend au même endroit.

Le bouton en haut à droite met le jeu en pause. Le son se règle au même endroit dans les menus.

## Compilation

Depuis ce dossier, définir ANDROID_HOME (SDK 35 avec Build Tools 35.0.0), KEYSTORE (chemin vers une clé de signature) et STOREPASS (mot de passe du magasin et de la clé). Exécuter `bash build.sh` avec un JDK 17 ou 21. Le script écrit et vérifie l’APK dans downloads. Une signature différente impose de désinstaller la version précédente.

Les fichiers Ogg sont inclus. Pour régénérer la musique et les effets, exécuter `python score.py` avec NumPy, SciPy et FFmpeg incluant libvorbis.

Dans le menu, les rotations des maillages texturés sont précalculées avec `rocks.py` (ModernGL, EGL, NumPy, Pillow et SciPy). Chaque planche contient 64 vues. Les annonces anglaises ont été synthétisées avec Piper et la [voix Lessac medium](https://huggingface.co/rhasspy/piper-voices/tree/main/en/en_US/lessac/medium). Pour les régénérer, lancer `python voices.py chemin/en_US-lessac-medium.onnx` avec le fichier de configuration du modèle à côté du fichier ONNX.

Pour recréer Seismic (176 BPM), lancer `python seismic.py` avec NumPy, SciPy et FFmpeg. Pour recréer Éclipse, lancer `python eclipse.py` avec pyFluidSynth, la banque TimGM6mb, NumPy, SciPy et FFmpeg. Pour les animations de feu, lancer `python fire.py` avec Pillow, NumPy et SciPy.

Pour recalculer l’ancien diamant précalculé, lancer `python diamond.py` depuis ce dossier avec Pillow et g++ (C++17, OpenMP). Le moteur de rendu de `diamond.cpp` trace les rayons dans un octaèdre tronqué, avec réfraction par canal, réflexions internes, absorption et reflets du ciel du jeu. Les 64 vues de `assets/rock3.webp` gardent une transparence partielle. Depuis la 4.0, les combats utilisent le maillage et le programme de rendu de `BattleMesh.java` et `assets/battle.frag`.

## 2.2 · Son
Les morceaux s’enchaînent en fondu. Iron Crown accompagne les boss. Les dix dernières secondes ajoutent des percussions. Le mixage laisse la place aux annonces et aux grosses explosions. Les matériaux ont leurs propres sons. Les missiles, impacts et fractures importantes déclenchent des vibrations. Régénérer les sons et Iron Crown avec `python ambience.py`.

## 2.3 · Systèmes
Tous les cinq secteurs, le ciel change. Orée, Éclipse, Anneaux, Épaves, Horizon et Supernova reviennent après trente secteurs. Les étoiles suivent l’inertie en parallaxe. `python galaxy.py` régénère les nébuleuses et les astres avec Pillow et NumPy.

## 2.4 · Fractures
Les gris se divisent de façon irrégulière. Les bleus gagnent de la vitesse sous les impacts. L’or est plus lourd et le diamant dévie une partie du laser en deux rayons alliés. Les grosses explosions éclairent le champ de bataille. Le diamant principal et les boss déclenchent un court ralenti.

## 2.5 · Évolutions
Reprendre un bonus actif de laser, plasma, missiles ou NOVA le fait progresser jusqu’au niveau III. Dès le secteur 12, laser, plasma et NOVA commencent au niveau II. Le laser charge plus vite puis se divise sur les roches. Le plasma explose et propage ses arcs. Les missiles III partent par trois. Les ondes du bonus temporaire deviennent doubles au secteur 11 et neutralisent temporairement les traqueurs et les étoiles au 16. Le feu persiste dès le 13.
NOVA récupère des capsules, passe au double canon puis se dédouble. Avec un point de coque, le compagnon se sacrifie pour absorber un impact.

## 2.6 · Boss
À 70 % et 35 % de coque, un blindage saute, un drone est annoncé et le cycle d’attaque accélère. Vise le réacteur exposé à la dernière phase pour doubler les dégâts des canons, du plasma ou du laser. La carcasse se désintègre en plusieurs explosions pendant un peu plus de deux secondes.

## 2.7 · Défis et rangs
Après les premiers boss viennent Tempête (11), Gravité (12), Convoi royal (13), Champ de mines (16), Marée sismique (21), Survie (22), Apocalypse (23, deux mini-boss) et David et Goliath (26). Le cycle se répète tous les trente secteurs. Survis 45 secondes au secteur 22. Dans le convoi, trois transports passent successivement.
Chaque seconde restante vaut 100 points, une coque sans impact en rapporte 5 000. Le meilleur rang local de chaque secteur est visible au menu. Le rang S+ demande zéro impact, un combo d’au moins quatre et aucune prolongation.

## 2.8 · Commandes
Ouvre Réglages depuis l’accueil ou la pause pour ajuster les volumes de la musique, des effets et des voix, les vibrations, la rotation, la taille des joysticks, le mode gaucher et l’assistance à la visée. Le chevron indique la dérive. Sur une manette Android, le stick gauche pilote et le droit vise et tire. A et R1 tirent, Start lance la partie ou bascule la pause.

## 3.1 · Commandes et équilibrage

Depuis l’accueil, touche **Course 3D** pour piloter sans modifier la campagne ni le record. Oriente le joystick de poussée dans le plan du tunnel. Relâche pour freiner. Le réticule indique la trajectoire du centre du vaisseau à l’approche du prochain anneau. L’anneau passe du doré au vert lorsque tu es aligné. Les obstacles rocheux se détruisent en maintenant le tir. L’avertissement d’impact signale les rochers sur ta trajectoire.

Le décor, les anneaux, les obstacles, les tirs et le vaisseau sont des maillages rendus par OpenGL ES 3.0 avec une caméra de poursuite et un tampon de profondeur. Le HUD reste en surimpression Android.

Les missiles, le laser, le feu continu, les ondes, la surcharge et les salves de NOVA sont moins puissants qu’en 3.0. Le plasma conserve ses dégâts contre le diamant. Les secteurs Diamant et David et Goliath le fournissent au départ.

## Hyperespace
À la fin de chaque secteur de boss, garde la direction pour déplacer le vaisseau dans le tunnel et maintiens le tir pour briser les obstacles. La musique Pursuit dure vingt secondes. Chaque anneau rapporte 500 points, plus 50 par passage consécutif supplémentaire dans la limite de 250, et rétablit une unité d’avance. Chaque rocher détruit rapporte 250 points. Les parois et les collisions réduisent l’avance. Si elle tombe à zéro, le portail de secours conserve le secteur débloqué, le score antérieur et la coque.

| Anneaux franchis | Gain supplémentaire |
|---|---|
| 5 | Missiles pendant 6 secondes |
| 9 | NOVA pendant 12 secondes |
| 14 | NOVA III |
| 17 | Un point de réparation |

Pour recréer Pursuit, exécuter `python pursuit.py` avec NumPy, SciPy et FFmpeg.

## 3.2 · Janus

Janus apparaît seul au secteur 20 puis tous les 30 secteurs. Il te poursuit en permanence et accélère à mesure que sa coque se fissure. Les chevrons signalent les lanceurs qui vont tirer.

- Son missile arrière part à l’opposé de ton vaisseau et peut revenir par l’autre bord. Il encaisse 12 impacts simples et retire deux points de coque.
- À 35 % de coque restante, Janus alterne les tirs arrière avec des paires de missiles perpendiculaires. Chacun supporte six impacts simples. Le cercle doré décompte une seconde de vol rectiligne. Les arcs rouges marquent le passage au guidage, limité à 68° par seconde. Dévie au dernier moment pour forcer le missile à dépasser ta position.

## Tests de simulation
Avec un JDK, depuis ce répertoire, exécuter dans un terminal

```sh
out=$(mktemp -d)
javac -d "$out" Arena.java Kraken.java Triangles.java BattleMesh.java BattleFrame.java TunnelMesh.java TunnelFrame.java tests/*.java
java -ea -cp "$out" fr.elotoha.caldera.DiamondTest
java -ea -cp "$out" fr.elotoha.caldera.CampaignTest
java -ea -cp "$out" fr.elotoha.caldera.PassageTest
java -ea -cp "$out" fr.elotoha.caldera.JanusTest
java -ea -cp "$out" fr.elotoha.caldera.KrakenTest
java -ea -cp "$out" fr.elotoha.caldera.BattleTest
java -ea -cp "$out" fr.elotoha.caldera.PulseTest
java -ea -cp "$out" fr.elotoha.caldera.TunnelFrameTest
java -ea -cp "$out" fr.elotoha.caldera.SingularityTest
```
