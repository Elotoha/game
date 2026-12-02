# Astral Relay

Une course spatiale 3D sans fin, en paysage et jouable hors ligne. Faites pivoter le tunnel autour de votre vaisseau, traversez des passages à ciel ouvert et esquivez les parois à pleine vitesse.

## Télécharger sur Android

La version 1.4.0 est destinée aux téléphones ARM64 sous Android 7.0 ou plus récent. [**Télécharger l’APK 1.4.0**](https://raw.githubusercontent.com/Elotoha/game/main/downloads/astral-relay-v1.4.0-android-arm64.apk)

Ouvrez le fichier téléchargé sur le téléphone. Si Android le demande, autorisez l’installation depuis l’application qui ouvre le fichier. Cette version de test est signée avec la même clé que la 1.0.0. [Empreintes SHA-256](../downloads/SHA256SUMS)

Chaque version publiée dispose d’une branche et d’un APK portant son numéro.

- 1.4.0 · [Sources](https://github.com/Elotoha/game/tree/versions/astral-relay-v1.4.0) · [APK ARM64](https://raw.githubusercontent.com/Elotoha/game/main/downloads/astral-relay-v1.4.0-android-arm64.apk)
- 1.3.0 · [Sources](https://github.com/Elotoha/game/tree/versions/astral-relay-v1.3.0) · [APK ARM64](https://raw.githubusercontent.com/Elotoha/game/main/downloads/astral-relay-v1.3.0-android-arm64.apk)
- 1.2.0 · [Sources](https://github.com/Elotoha/game/tree/versions/astral-relay-v1.2.0) · [APK ARM64](https://raw.githubusercontent.com/Elotoha/game/main/downloads/astral-relay-v1.2.0-android-arm64.apk)
- 1.1.0 · [Sources](https://github.com/Elotoha/game/tree/versions/astral-relay-v1.1.0) · [APK ARM64](https://raw.githubusercontent.com/Elotoha/game/main/downloads/astral-relay-v1.1.0-android-arm64.apk)
- 1.0.0 · [Sources](https://github.com/Elotoha/game/tree/versions/astral-relay-v1.0.0) · [APK ARM64](https://raw.githubusercontent.com/Elotoha/game/main/downloads/astral-relay-v1.0.0-android-arm64.apk) · [APK ARM64 et x86-64](https://raw.githubusercontent.com/Elotoha/game/main/downloads/astral-relay-v1.0.0-android.apk)

## Piloter

- Sur **écran tactile**, posez le doigt dans la zone de jeu, puis faites-le glisser à gauche ou à droite. Plus le doigt s’écarte de son point de départ, plus le tunnel tourne vite. Revenez au point de départ ou relâchez pour freiner. Le vaisseau reste horizontal.
- À la **souris**, cliquez et faites glisser de la même façon.
- Au **clavier**, maintenez la flèche gauche ou droite. Échap met en pause et Entrée lance une partie.

Les pans de mur orange épousent la paroi du tunnel. Au fil de la course, les murs se rapprochent et prennent davantage de place sur la circonférence. Le cadran suit la rotation et indique de quel côté se trouve le passage libre. Les cristaux cyan sont des cellules d’énergie et les anneaux verts déclenchent un turbo. Trois cellules déclenchent un turbo et restaurent un point de bouclier. Les passages ouverts alternent avec les tunnels, avec les embranchements désactivés pour cette version.

En course, *Redline Impact* (drum and bass, 188 BPM) et *Blackout Engine* (hard techno, 158 BPM) alternent. Le menu joue *Redshift Relay*.

Pour écouter Deezer, passez en **Musique externe** depuis le menu ou la pause, puis lancez votre playlist dans l’application Deezer et revenez au jeu. Ce réglage coupe la bande-son du jeu et garde les effets sonores.

## Lancer et compiler

Avec Godot 4.6.3, importez les ressources puis lancez le jeu depuis la racine du dépôt.

```sh
godot --headless --editor --path astral-relay --import --quit
godot --path astral-relay
```

Pour vérifier le joystick tactile, le freinage, les collisions et la progression des murs, lancez `godot --headless --path astral-relay --script tests/flight_test.gd`.

Pour exporter sur Android, installez les modèles d’export Godot 4.6.3, OpenJDK 17 et les outils du SDK Android (plateforme 36, Build-Tools 36.0.0 et Platform-Tools). Renseignez les chemins du JDK et du SDK dans les paramètres d’export Android de l’éditeur. [Documentation Godot](https://docs.godotengine.org/fr/4.6/tutorials/export/exporting_for_android.html)

```sh
astral-relay/tools/export-android.sh
adb install -r astral-relay/build/android/astral-relay.apk
```
