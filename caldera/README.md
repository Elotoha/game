# Caldera

Jeu d’arcade Android hors ligne en paysage, à partir d’Android 7.

[Télécharger Caldera 1.9](../downloads/caldera-v1.9.apk)

Au menu, les flèches autour du secteur permettent de choisir le départ. Le plus haut secteur atteint est sauvegardé localement dès son arrivée. Installe les mises à jour par-dessus la version existante pour conserver cette progression. La 1.4 ne mémorisait pas le secteur. La première migration depuis une ancienne version débloque donc les secteurs 1 à 7. Un départ depuis un secteur remet le score à zéro et fournit les équipements correspondants.

En pause, choisis Menu musique, change de morceau et touche Reprendre pour poursuivre exactement la partie en cours. Cette reprise en mémoire dure tant que l’application reste ouverte. Pendant les transitions, tu peux manœuvrer sans danger.

Sur la moitié gauche, pose le pouce puis déplace-le pour appliquer une poussée. Relâche pour dériver ou pousse à contre-sens pour freiner. Sur la moitié droite, maintiens pour tirer et glisse pour orienter le canon. Le point de départ de chaque geste sert de centre au joystick.

Chaque secteur a un thème (magma, cristal ou basalte). Une double sonnerie annonce les arrivées par les bords. Les roches bleues sont plus rapides et enlèvent deux points de coque. Les gros astéroïdes demandent 20 impacts simples en gris, 40 en bleu et 80 en or. Les fragments gardent les mêmes rapports de résistance. Les fragments sont protégés pendant 0,58 seconde. Les étoiles arrivent en formation de trois puis quatre dans les secteurs pairs ordinaires à partir du quatrième.

Le vaisseau gagne un équipement permanent pour le reste de la partie aux secteurs 2, 3 et 4. Les deux canons latéraux tirent en même temps que le canon principal. À partir du secteur 3, une tourelle lance-flammes rétractable vise la cible la plus proche à portée sur 360° et tire par courtes rafales. Toutes les 4,2 secondes, les émetteurs envoient une onde qui inflige cinq dégâts et repousse les rochers. Les plus gros astéroïdes subissent un seul dégât et 5 % de la poussée habituelle. Ils conservent leur rotation.

Un boss apparaît tous les cinq secteurs. Le Colosse alterne avec Glacier, qui émet une onde avant sa charge. À partir du secteur 10, un traqueur peut le rejoindre. Le couloir rouge annonce sa charge. Écarte-toi latéralement pour éviter de perdre deux points de coque. Sa destruction rapporte 5 000 points et répare un point de coque.

Détruis toutes les cibles avant la fin du compte à rebours. La limite passe de 42 à 30 secondes dans les secteurs ordinaires. Les boss disposent de 48 secondes. À zéro, un traqueur rejoint les cibles restantes, ou deux à partir du secteur 8. Détruis-les pour passer au secteur suivant, sans nouvelle limite de temps. Les destructions espacées de moins de 2,4 secondes multiplient le score jusqu’à ×8.

- Le Traqueur indique sa trajectoire avant de charger. Esquive sur le côté puis profite de son ralentissement pour riposter.
- La Vipère zigzague puis ralentit brièvement.
- Le Vortex attire le vaisseau par impulsions. Éloigne-toi des anneaux violets ou utilise un bouclier.

- Le Sismique envoie des sphères qui grossissent et perdent de la force. Elles repoussent aussi les astéroïdes.
- Les robots éclatent au contact des rochers. La Ruche remplace chaque robot détruit après un court délai. Détruis le porteur pour arrêter les renforts.

Un transport doré peut traverser le secteur une seule fois. Trente-huit tirs simples suffisent pour récupérer 1 500 points et faire apparaître deux capsules, bouclier et missiles. Tu peux aussi le laisser passer.

Approche-toi des capsules pour les attirer. Les effets peuvent se cumuler.

- M améliore la vitesse, la poussée et la rotation jusqu’à trois fois par partie.
- III active le tir triple pendant 9 secondes.
- » double la cadence pendant 9 secondes.
- L active le laser pendant 9 secondes. Maintiens le rayon sur la même cible pour augmenter sa puissance. Si tu perds la cible, maintiens le tir et retrouve-la dans les deux secondes pour conserver la charge. Le cercle doré indique le délai restant. Relâche et réappuie pour changer de cible, après une destruction ou si le premier tir reste une seconde dans le vide. Laser et plasma se remplacent mutuellement.
- P lance des boules de plasma à courte portée pendant 9 secondes.
- ▲ lance automatiquement des missiles guidés pendant 9 secondes.
- ◈ protège la coque et endommage les roches au contact pendant 4 secondes.
- + répare un point de coque.

Orbit ouvre le menu d’accueil. Les flèches sous Décoller permettent de choisir et de mémoriser le premier morceau de la partie. Par défaut, la playlist commence par Course contre le destin, puis enchaîne Gravity Well Toll, Éclipse, Orbit, Redline et Seismic avant de revenir au début. La musique s’arrête en pause et reprend au même endroit.

Le bouton en haut à droite met le jeu en pause. Le son se règle au même endroit dans les menus.

## Compilation

Depuis ce dossier, définir ANDROID_HOME (SDK 35 avec Build Tools 35.0.0), KEYSTORE (chemin vers une clé de signature) et STOREPASS (mot de passe du magasin et de la clé). Exécuter `bash build.sh` avec un JDK 17 ou 21. Le script écrit et vérifie l’APK dans downloads. Une signature différente impose de désinstaller la version précédente.

Les fichiers Ogg sont inclus. Pour régénérer la musique et les effets, exécuter `python score.py` avec NumPy, SciPy et FFmpeg incluant libvorbis.

Les rotations des maillages texturés sont précalculées avec `rocks.py` (ModernGL, EGL, NumPy, Pillow et SciPy). Chaque planche contient 64 vues. Les annonces anglaises ont été synthétisées avec Piper et la [voix Lessac medium](https://huggingface.co/rhasspy/piper-voices/tree/main/en/en_US/lessac/medium). Pour les régénérer, lancer `python voices.py chemin/en_US-lessac-medium.onnx` avec le fichier de configuration du modèle à côté du fichier ONNX.

Pour recréer Seismic (176 BPM), lancer `python seismic.py` avec NumPy, SciPy et FFmpeg. Pour recréer Éclipse, lancer `python eclipse.py` avec pyFluidSynth, la banque TimGM6mb, NumPy, SciPy et FFmpeg. Pour les animations de feu, lancer `python fire.py` avec Pillow, NumPy et SciPy.
