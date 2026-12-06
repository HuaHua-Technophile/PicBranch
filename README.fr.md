<p align="center">
  <a href="README.md" lang="zh-Hans">简体中文</a> · <a href="README.en.md" lang="en">English</a> · <a href="README.es.md" lang="es">Español</a> · <a href="README.pt.md" lang="pt">Português</a> · <strong>Français</strong> · <a href="README.ja.md" lang="ja">日本語</a> · <a href="README.ru.md" lang="ru">Русский</a>
</p>

<h1 align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/fr/"><img src="docs/media/readme-banner.webp" width="1200" alt="PicBranch"></a>
</h1>

<p align="center">
  <strong>Une visionneuse de photos Android pour vos dossiers et les partages de votre NAS.</strong><br>
  Parcourez vos photos dossier par dossier ou faites défiler toute une arborescence.
</p>

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>Télécharger la dernière version de test</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">Télécharger la version stable</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/fr/">Site du projet</a> · <a href="docs/release-2.9.md">Nouveautés de la version 2.9</a>
</p>

## Captures d’écran

<p align="center">
  <a href="docs/media/l10n/fr/library.webp"><img src="docs/media/l10n/fr/library.webp" width="31%" alt="Album de démonstration sur l’écran des albums personnalisés"></a>
  <a href="docs/media/l10n/fr/explorer.webp"><img src="docs/media/l10n/fr/explorer.webp" width="31%" alt="L’explorateur affiche neuf photos d’Earth Atlas, chacune avec son dossier d’origine"></a>
  <a href="docs/media/l10n/fr/reader.webp"><img src="docs/media/l10n/fr/reader.webp" width="31%" alt="Photo de démonstration ouverte dans la visionneuse"></a>
</p>

Captures réalisées sur un Redmi K80 Pro en thème clair. Ouvrez une image pour la voir à sa résolution d’origine. [Capture des paramètres](docs/media/l10n/fr/settings.webp) · [Capture du choix de la langue](docs/media/l10n/fr/language.webp)

## De l’album à la photo suivante

- **Ouvrez vos albums et dossiers** — Parcourez les albums système, les dossiers de votre téléphone et les partages SMB 2/3 d’un NAS.
- **Passez d’un dossier à l’autre** — Dans l’explorateur, ouvrez un dossier ou rassemblez ses photos et celles de ses sous-dossiers en une seule séquence.
- **Adaptez la visionneuse à vos habitudes** — Passez d’une photo à l’autre ou faites défiler les images en continu, à l’horizontale ou à la verticale. Ajustez les zones tactiles et le rendu, puis reprenez votre album là où vous l’aviez laissé.

## Langue de l’application

Dans **Paramètres → Langue de l’application**, choisissez l’une des sept langues ou sélectionnez **Système**. L’interface et les messages de l’application suivent ce choix.

## Installation et vérification

Android 8.0 ou version ultérieure. Téléchargez l’APK et son fichier `.sha256`, comparez la somme de contrôle SHA‑256, puis installez l’application. La version stable se met à jour sur l’installation existante. La version de test conserve ses propres paramètres et son propre historique.

```powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.9.apk
```

## En savoir plus sur PicBranch

[Guide d’utilisation (en chinois)](docs/usage.md) · [Album de démonstration et crédits des images de la NASA](docs/demo-album.md) · [Signaler un problème](https://github.com/HuaHua-Technophile/PicBranch/issues)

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
