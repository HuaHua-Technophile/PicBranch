<p align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/fr/"><img src="docs/media/l10n/fr/banner.webp" width="1200" alt="Captures sur téléphone de PicBranch 2.9, avec le parcours récursif et le bandeau de miniatures de la visionneuse"></a>
</p>

<p align="center">
  <a href="README.md" lang="zh-Hans">简体中文</a> · <a href="README.en.md" lang="en">English</a> · <a href="README.es.md" lang="es">Español</a> · <a href="README.pt.md" lang="pt">Português</a> · <strong>Français</strong> · <a href="README.ja.md" lang="ja">日本語</a> · <a href="README.ru.md" lang="ru">Русский</a>
</p>

<h1 align="center">🖼️ PicBranch</h1>

<p align="center">
  <strong>📂 Parcourez une arborescence et passez d’un dossier à l’autre sans interrompre la lecture.</strong><br>
  Une visionneuse Android pour vos albums, les dossiers du téléphone et les partages SMB de votre NAS.
</p>

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>Télécharger la dernière version de test</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">Télécharger la version stable</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/fr/">Site du projet</a> · <a href="docs/release-2.12.md">Nouveautés de la version 2.12</a>
  <br><a href="#browse-across-folders">Parcourir les sous-dossiers</a> · <a href="#device-preview">Captures d’écran</a> · <a href="#app-language">Langue</a> · <a href="#browsing-settings">Navigation et paramètres</a>
</p>

<a name="browse-across-folders"></a>

## 🧭 Parcourir les sous-dossiers

Dans **Albums personnalisés**, utilisez le bouton **+** pour ajouter un dossier local ou un partage SMB. Dans l’explorateur, touchez **Images du dossier et de ses sous-dossiers**, l’icône de photos superposées à côté du bouton Retour. La grille rassemble les photos du dossier ouvert et de tous ses sous-dossiers. Ouvrez une photo pour parcourir cette même séquence. Touchez l’icône de dossier en surbrillance pour revenir à **Parcourir par dossier**.

### Essayer avec Earth Atlas

Triez les photos **par nom, dans l’ordre croissant**. L’album de démonstration réunit neuf photos de la NASA.

| Ce que vous voulez voir | Étapes dans l’album |
| --- | --- |
| Tout l’album | Activez le parcours à la racine d’`Earth Atlas` pour voir les **9 photos** dans une grille. |
| Les montagnes et leurs glaciers | Ouvrez `03 Mountains`, puis activez le parcours. La grille affiche les **3 photos** de ce dossier et de `Glaciers`. |
| Passer entre deux dossiers de même niveau | Depuis le parcours à la racine, ouvrez `02 Lake Baikal` dans `01 Lakes`, puis passez à `03 Namib Dunes` dans `02 Dunes`. |
| Descendre d’un niveau pendant la lecture | Depuis le parcours de `03 Mountains`, ouvrez `05 Himalayas`, puis passez à `06 Malaspina Glacier` dans `Glaciers`. |

Dans **Lecture et navigation**, choisissez un modèle d’information contenant le chemin pour voir de quel dossier provient la photo. Pour reprendre ensuite, maintenez le doigt sur l’album et choisissez de continuer la lecture. [Album, parcours et sources NASA (en chinois)](docs/demo-album.md)

<a name="device-preview"></a>

## 📱 Captures d’écran sur téléphone

<p align="center">
  <a href="docs/media/l10n/fr/explorer.webp"><img src="docs/media/l10n/fr/explorer.webp" width="480" alt="PicBranch 2.9 affiche neuf photos d’Earth Atlas, chacune avec son dossier d’origine"></a>
</p>

<p align="center">
  <strong>Parcours récursif</strong> · PicBranch 2.9 · <a href="docs/media/l10n/fr/explorer.webp">Voir l’image originale (1440 × 3200)</a><br>
  Les neuf photos affichées depuis la racine d’Earth Atlas portent chacune le nom de leur dossier d’origine.
</p>

<p align="center">
  <a href="docs/media/l10n/fr/library.webp"><img src="docs/media/l10n/fr/library.webp" width="31%" alt="Album de démonstration sur l’écran des albums personnalisés"></a>
  <a href="docs/media/l10n/fr/reader.webp"><img src="docs/media/l10n/fr/reader.webp" width="31%" alt="Photo de démonstration ouverte dans la visionneuse"></a>
</p>

Captures réalisées sur un Redmi K80 Pro en thème clair. Ouvrez une image pour la voir à sa résolution d’origine. [Capture des paramètres](docs/media/l10n/fr/settings.webp) · [Capture du choix de la langue](docs/media/l10n/fr/language.webp)

## 🗂️ Albums et sources

Les albums système s’affichent après autorisation d’Android. Lorsque l’accès aux photos est désactivé, un bouton permet de le demander depuis l’écran des albums système. Les albums personnalisés acceptent les dossiers locaux et les partages SMB 2/3. Un montage WebDAV fourni par DAVx⁵ peut apparaître comme source dans la liste lorsqu’il est importé avec le sélecteur de fichiers d’Android.

Les albums système et personnalisés gardent leurs propres tris. Le tri chronologique utilise la date de prise de vue et, à défaut, la date de modification du fichier. La visionneuse suit le tri choisi. Maintenez le doigt sur un album pour changer son titre, sa couverture ou sa visibilité. L’historique distingue les photos des albums et permet d’effacer une période. Les années sont indiquées sur deux chiffres.

## 🎛️ Navigation et paramètres <a name="browsing-settings"></a>

### 🖼️ Présentation et explorateur de fichiers

<details>
<summary>Affichage, champs, recherche et vidéo</summary>

- **Accueil et explorateur.** Les cartes **Albums système / Albums personnalisés** et **Explorateur de fichiers de second niveau** permettent de changer de vue et d’ouvrir les réglages. Chacun mémorise ses propres valeurs pour la grille et la liste, y compris les tailles du nom et des détails. La grille propose deux, trois ou quatre colonnes, les rapports 1:1, 3:4 et 2:3, et un aperçu de l’espacement. Les listes offrent trois densités.
- **Champs et miniatures.** Choisissez les champs à afficher et faites-les glisser pour les réordonner. Dans l’explorateur, le nom et l’extension se déplacent ensemble. Les titres occupent une, deux ou trois lignes et les plus longs s’estompent sur la dernière ligne. L’aperçu suit les champs, la densité et la position du texte. Les miniatures de l’explorateur utilisent par défaut trois colonnes et un texte ombré de 13 sp et 10 sp. L’écart de 1 px laisse les colonnes extérieures au bord de la zone sûre. Une couverture affichée en entier peut utiliser une couleur échantillonnée, une couleur choisie ou un fond transparent.
- **Dossiers et vidéo.** Dans un sous-dossier, touchez un élément du chemin pour remonter à ce niveau. La vue par dossier affiche les fichiers accessibles. Les vidéos se lisent de 0,5× à 2×. L’option d’affichage des vidéos dans les albums les inclut dans le parcours récursif. Leur miniature est marquée dans le coin supérieur droit.
- **Recherche.** Cherchez un album par nom ou emplacement, un élément de l’historique par photo ou album et un fichier dans le dossier ou le parcours actif. Recherchez aussi des options dans les paramètres et modifiez-y directement le filtre de base ou l’échantillonnage du zoom. Les champs de durée, de modèle, de séparateur ou de couleur RGB s’appliquent également depuis le clavier.
- **Thème et restauration.** Choisissez le thème Système, Clair, Sombre ou Noir, la couleur système ou l’une des sept couleurs fixes, un fond personnalisé, la police et la taille du texte. La restauration d’un panneau s’applique à ce panneau. La restauration globale conserve les albums importés, leurs fichiers et l’historique de lecture.

</details>

### 🎞️ Lecture, gestes et rendu

Feuilletez les photos une à une ou faites-les défiler en continu à l’horizontale ou à la verticale. Le bandeau de miniatures et la barre de progression permettent d’atteindre une photo. Le diaporama avance automatiquement. Si le chargement échoue, réessayez depuis la visionneuse. Choisissez le zoom par défaut, la position de départ, les transitions et le comportement aux extrémités de l’album. Les réglages de pression simple et double illustrent les zones tactiles.

Les réglages d’image affichent côte à côte la photo d’origine et l’effet obtenu. Le rendu permet de régler la transparence, le fond, le filtre de base et l’échantillonnage. Les effets, le miroir ou la rotation modifient l’affichage de la photo.

<a name="app-language"></a>

## 🌐 Langue de l’application

En bas des **Paramètres**, dans la section **Langue de l’application**, choisissez l’une des sept langues ou sélectionnez **Système**. L’interface et les messages de l’application suivent ce choix. Sur Android 13 ou ultérieur, la langue peut aussi être réglée dans les paramètres Android de PicBranch.

<a name="install-or-build"></a>

## 📦 Installation et vérification

Android 8.0 ou version ultérieure. Téléchargez l’APK et son fichier `.sha256`, comparez la somme de contrôle SHA‑256, puis installez l’application. La version stable se met à jour sur l’installation existante. La version de test conserve ses propres paramètres et son propre historique. La suppression d’une photo dans PicBranch efface le fichier d’origine à l’emplacement où il est stocké.

```powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.12.apk
```

## 🧪 Versions et vérifications du projet

Chaque mise à jour de `main` actualise la version de test après la compilation, les tests unitaires et Lint. Le numéro court du commit identifie le résultat dans GitHub Actions. Les étiquettes `v` déclenchent la publication des versions stables.

[Conception de l’explorateur et vérifications (en chinois)](docs/explorer-redesign.md) · [Audit et résultats (en chinois)](docs/audit-20261203.md)

## 🛠️ En savoir plus sur PicBranch

[Guide d’utilisation (en chinois)](docs/usage.md) · [Album de démonstration et crédits des images de la NASA](docs/demo-album.md) · [Signaler un problème](https://github.com/HuaHua-Technophile/PicBranch/issues)

[Comparaisons et captures de référence de la version 2.9 (texte anglais, captures en chinois)](https://github.com/HuaHua-Technophile/PicBranch/blob/9d06117/README.en.md#device-preview)

<details>
<summary>Compiler depuis le code source</summary>

Utilisez JDK 17, Android SDK Platform 35 et Build Tools 35.0.0.

```bash
./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug
```

```powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
```

[Architecture (en chinois)](docs/architecture.md) · [Guide de vérification (en chinois)](docs/verification.md) · [CI Android](https://github.com/HuaHua-Technophile/PicBranch/actions/workflows/android.yml?query=branch%3Amain)

</details>
