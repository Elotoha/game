# Caldera

Jeu d’arcade Android hors ligne en paysage, à partir d’Android 7.

[Télécharger Caldera 1.3](../downloads/caldera-v1.3.apk)

Sur la moitié gauche, pose le pouce puis déplace-le pour appliquer une poussée. Relâche pour dériver ou pousse à contre-sens pour freiner. Sur la moitié droite, maintiens pour tirer et glisse pour orienter le canon. Le point de départ de chaque geste sert de centre au joystick.

Chaque secteur a un thème (magma, cristal ou basalte). Une double sonnerie annonce les arrivées par les bords. Les roches bleues sont plus rapides et enlèvent deux points de coque. Les dorées résistent trois fois plus longtemps. Les fragments sont protégés pendant 0,58 seconde. Les étoiles roses poursuivent le vaisseau dans les secteurs pairs.

Détruis toutes les cibles avant la fin du compte à rebours. La limite diminue de deux secondes à chaque secteur, de 42 à 30 secondes. À zéro, l’un des trois adversaires suivants rejoint les cibles restantes. Détruis-les pour passer au secteur suivant, sans nouvelle limite de temps. Les destructions espacées de moins de 2,4 secondes multiplient le score jusqu’à ×8.

- Le Traqueur indique sa trajectoire avant de charger. Esquive sur le côté puis profite de son ralentissement pour riposter.
- La Vipère zigzague puis ralentit brièvement.
- Le Vortex attire le vaisseau par impulsions. Éloigne-toi des anneaux violets ou utilise un bouclier.

Un transport doré peut traverser le secteur une seule fois. Cinq tirs simples suffisent pour récupérer 1 500 points et faire apparaître deux capsules, bouclier et missiles. Tu peux aussi le laisser passer.

Approche-toi des capsules pour les attirer. Les effets peuvent se cumuler.

- M améliore la vitesse, la poussée et la rotation jusqu’à trois fois par partie.
- III active le tir triple pendant 9 secondes.
- » double la cadence pendant 9 secondes.
- P lance des boules de plasma à courte portée pendant 9 secondes.
- ▲ lance automatiquement des missiles guidés pendant 9 secondes.
- ◈ pulvérise les roches au contact pendant 4 secondes.
- + répare un point de coque.

Orbit accompagne l’accueil. Les flèches sous Décoller permettent de préécouter et de mémoriser le morceau de jeu parmi Éclipse, Orbit et Redline. La musique s’arrête en pause et reprend au même endroit.

Le bouton en haut à droite met le jeu en pause. Le son se règle au même endroit dans les menus.

## Compilation

Depuis ce dossier, définir ANDROID_HOME (SDK 35 avec Build Tools 35.0.0), KEYSTORE (chemin vers une clé de signature) et STOREPASS (mot de passe du magasin et de la clé). Exécuter `bash build.sh` avec un JDK 17 ou 21. Le script écrit et vérifie l’APK dans downloads. Une signature différente impose de désinstaller la version précédente.

Les fichiers Ogg sont inclus. Pour régénérer la musique et les effets, exécuter `python score.py` avec NumPy, SciPy et FFmpeg incluant libvorbis.

Les rotations des maillages texturés sont précalculées avec `rocks.py` (ModernGL, EGL, NumPy, Pillow et SciPy). Chaque planche contient 64 vues. Les annonces anglaises ont été synthétisées avec Piper et la [voix Lessac medium](https://huggingface.co/rhasspy/piper-voices/tree/main/en/en_US/lessac/medium). Pour les régénérer, lancer `python voices.py chemin/en_US-lessac-medium.onnx` avec le fichier de configuration du modèle à côté du fichier ONNX.

Pour recréer Éclipse, lancer `python eclipse.py` avec pyFluidSynth, la banque TimGM6mb, NumPy, SciPy et FFmpeg. Pour les animations de feu, lancer `python fire.py` avec Pillow, NumPy et SciPy.
