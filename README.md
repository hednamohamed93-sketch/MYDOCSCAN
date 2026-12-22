MYDOCSCAN — projet Android source

Le projet contient une première version Android native :
- import d'images depuis le téléphone
- capture caméra (aperçu caméra Android)
- ajout/retrait et rotation de pages
- création de PDF multipages
- stockage privé local
- liste, renommage, suppression et partage des PDF

IMPORTANT :
Cette version est une base fonctionnelle initiale. La capture caméra Android renvoie un aperçu compressé standard. Le recadrage avancé, OCR, verrouillage biométrique et correction automatique des bords ne sont pas encore inclus.

Pour compiler :
1. Ouvrir le dossier dans Android Studio.
2. Laisser Gradle synchroniser.
3. Build > Build APK(s).
APK debug : app/build/outputs/apk/debug/app-debug.apk

Le workflow GitHub Actions est fourni pour compiler dans le cloud après avoir mis le projet dans un dépôt GitHub. Le wrapper Gradle doit être généré/ajouté si Android Studio le demande.
