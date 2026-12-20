# Notes (Android)

L'app Notes d'Hadrien Rose : **la webapp Notes** (`notes.hadrien-rose.com`, protégée par Cloudflare Access) dans une
WebView, telle quelle : le Fil, les Listes, les Courses et « À voir », hors ligne grâce à son service worker. Tout ce
qui change dans la webapp arrive dans l'app sans nouvelle APK ; l'APK n'apporte que ce qu'une WebView ne fait pas seule.

Ce dépôt est public et ne contient **aucun secret** : pas de clé d'API, pas de jeton, pas de clé de signature (elle vit
dans les secrets GitHub et hors dépôt). L'app n'ouvre rien sans le login de son propriétaire.

## Ce que fait l'app

- `MainActivity` : la fenêtre ne va que sur `notes.hadrien-rose.com` et le login Cloudflare Access ; la page ne charge
  que son propre site (le login Cloudflare charge ce qu'il veut) ; tout autre lien s'ouvre dans le navigateur. Les
  règles sont dans `Rules` et testées en JVM (`RulesTest`).
- **L'onglet « Dossiers »** de Notes affiche Point dossiers de Prisme (`chat.hadrien-rose.com/point`) dans un cadre :
  la page Notes peut charger Prisme, et la fenêtre peut aller sur `/point` et le retour du login Access (« Se connecter
  à Prisme ») ; Retour ramène alors à Notes. Tout autre lien de Prisme s'ouvre dans le navigateur.
- **Les photos et fichiers** (`onShowFileChooser`) : le sélecteur d'Android (galerie, fichiers) avec l'appareil photo
  à côté. La photo s'écrit dans le cache de l'app par `PhotoProvider` (un dossier, un motif de nom, non exporté) ; pas
  de permission CAMERA : l'appareil photo du téléphone prend la photo pour l'app.
- **« Partager → Notes »** depuis une autre app : un texte ou un lien ouvre `/partager?title=…&text=…` (la forme GET de
  la webapp) ; des photos (20 au plus, 15 Mo chacune) sont rendues à la page par le pont `NotesNative`, qui en fait le
  même POST multipart que le `share_target` du manifeste : le service worker le reçoit (`receiveShare`) et ouvre
  `/partager?recu=<n>`.
- **Les téléchargements** (Télécharger le .md, une photo, « Tout exporter ») sont des liens `blob:` qu'une WebView ne
  sait pas enregistrer : un petit script posé dans la page les passe à l'app par morceaux, qui les écrit dans
  **Téléchargements** (MediaStore, sans permission).
- **Les raccourcis** (appui long sur l'icône) : Fil Général, Courses, Nouvelle checklist (ceux du manifeste), et
  « Vérifier les mises à jour ».
- **La mise à jour** (`Updater`, comme Dictée et Apprendre) : à l'ouverture, au plus une fois par jour, l'app lit
  `version.json` de la dernière release ; une version plus récente → « Nouvelle version x.y — Mettre à jour » ; l'APK
  est téléchargée, son SHA-256 comparé à celui publié et sa signature à celle de l'app installée, puis l'installeur
  d'Android demande confirmation.

## Installer

1. Télécharger l'APK de la [dernière release](https://github.com/hadrien-rose/notes-android/releases/latest) sur le
   téléphone et l'ouvrir ; Android demande d'autoriser l'installation depuis le navigateur (« sources inconnues »).
2. Ouvrir Notes : le login Cloudflare Access s'affiche. **Se connecter par code reçu par e-mail** : Google refuse les
   connexions depuis une WebView.

Les mises à jour suivantes se font depuis l'app (la première demande l'autorisation « sources inconnues » pour Notes).

## Construire

```
export ANDROID_HOME=~/android-sdk
./gradlew test assembleRelease      # clé de débogage sans NOTES_KEYSTORE*, clé de release avec
```

La CI (`.github/workflows/release.yml`) fait la même chose à chaque push sur `main`, après un scan de secrets (gitleaks
sur tout l'historique, aucun fichier de clé), et publie la release que l'app installée propose d'installer.

**La clé de signature est propre à Notes** (alias `notes`) : sa copie de référence est hors dépôt, sur le Mac
d'Hadrien (`~/.android-keys/notes-release.jks` et `notes-signing.env`), et dans les secrets GitHub du dépôt
(`KEYSTORE_B64`, `KEYSTORE_PASS`, `KEY_ALIAS`, `KEY_PASS`). La perdre = plus de mise à jour possible sans réinstaller.
