# Caldera

Jeu d’arcade Android hors ligne en paysage, à partir d’Android 7.

[Télécharger Caldera 1.0](../downloads/caldera-v1.0.apk)

Sur la moitié gauche, pose le pouce puis déplace-le pour appliquer une poussée. Relâche pour dériver ou pousse à contre-sens pour freiner. Sur la moitié droite, maintiens pour tirer et glisse pour orienter le canon. Le point de départ de chaque geste sert de centre au joystick.

Les bords communiquent. La glace est rapide et fragile, le minerai doré résiste aux tirs et la roche volcanique se situe entre les deux. Détruis les fragments à moins de 2,4 secondes d’intervalle pour multiplier les points jusqu’à ×8. Approche-toi des capsules pour les attirer.

- III active le tir triple pendant 9 secondes.
- » double la cadence pendant 9 secondes.
- ◈ pulvérise les roches au contact pendant 4 secondes.
- + répare un point de coque.

Le bouton en haut à droite met le jeu en pause. Le son se règle au même endroit dans les menus.

## Compilation

Depuis ce dossier, définir ANDROID_HOME (SDK 35 avec Build Tools 35.0.0), KEYSTORE (chemin vers une clé de signature) et STOREPASS (mot de passe du magasin et de la clé). Exécuter `bash build.sh` avec un JDK 17 ou 21. Le script écrit et vérifie l’APK dans downloads. Une signature différente impose de désinstaller la version précédente.

Les fichiers Ogg sont inclus. Pour régénérer la musique et les effets, exécuter `python score.py` avec NumPy, SciPy et FFmpeg incluant libvorbis.
