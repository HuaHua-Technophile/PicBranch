<p align="center">
  <a href="README.md" lang="zh-Hans">简体中文</a> · <a href="README.en.md" lang="en">English</a> · <a href="README.es.md" lang="es">Español</a> · <a href="README.pt.md" lang="pt">Português</a> · <a href="README.fr.md" lang="fr">Français</a> · <strong>日本語</strong> · <a href="README.ru.md" lang="ru">Русский</a>
</p>

<h1 align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/ja/"><img src="docs/media/readme-banner.webp" width="1200" alt="PicBranch"></a>
</h1>

<p align="center">
  <strong>フォルダーや NAS の写真を見られる Android アプリ。</strong><br>
  フォルダーごとに写真を探すことも、サブフォルダーを含めて続けてめくることもできます。
</p>

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>最新のテスト版をダウンロード</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">安定版をダウンロード</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/ja/">プロジェクトサイト</a> · <a href="docs/release-2.9.md">2.9 の更新内容</a>
</p>

## 実機スクリーンショット

<p align="center">
  <a href="docs/media/l10n/ja/library.webp"><img src="docs/media/l10n/ja/library.webp" width="31%" alt="カスタムアルバムに表示されたサンプルアルバム"></a>
  <a href="docs/media/l10n/ja/explorer.webp"><img src="docs/media/l10n/ja/explorer.webp" width="31%" alt="ファイルブラウザーに Earth Atlas の写真 9 枚が表示され、各写真に元のフォルダー名が付いている"></a>
  <a href="docs/media/l10n/ja/reader.webp"><img src="docs/media/l10n/ja/reader.webp" width="31%" alt="ビューアーで開いたサンプル写真"></a>
</p>

Redmi K80 Pro のライトテーマで撮影。画像を開くと元の解像度で確認できます。 [設定画面のスクリーンショット](docs/media/l10n/ja/settings.webp) · [言語設定のスクリーンショット](docs/media/l10n/ja/language.webp)

## アルバムを開いて、次の写真へ

- **いつもの写真を開く** — システムアルバム、端末内のフォルダー、NAS の SMB 2/3 共有を閲覧できます。
- **フォルダーをまたいで閲覧** — ファイルブラウザーで現在のフォルダーを開くか、サブフォルダー内の写真もまとめて順番に表示できます。
- **自分に合った表示で見る** — ページめくり、横スクロール、縦スクロールを切り替えられます。タップ領域や画像の色調を調整し、前回の続きから閲覧できます。

## アプリの言語

**設定 → アプリの言語** で 7 言語から選ぶか、**システム設定** を選択します。画面とアプリ内のメッセージには選んだ言語が適用されます。

## インストールと検証

Android 8.0 以上に対応しています。APK と対応する `.sha256` ファイルをダウンロードし、SHA‑256 チェックサムを照合してからインストールしてください。安定版は上書き更新でき、テスト版は別の設定と閲覧履歴を持ちます。

```powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.9.apk
```

## PicBranch の詳しい情報

[使い方（中国語）](docs/usage.md) · [サンプルアルバムと NASA 画像の出典](docs/demo-album.md) · [問題を報告](https://github.com/HuaHua-Technophile/PicBranch/issues)

<details>
<summary>ソースコードからビルド</summary>

JDK 17、Android SDK Platform 35、Build Tools 35.0.0 を用意してください。

```bash
./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug
```

```powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
```

[アーキテクチャ（中国語）](docs/architecture.md) · [検証手順（中国語）](docs/verification.md) · [Android CI](https://github.com/HuaHua-Technophile/PicBranch/actions/workflows/android.yml?query=branch%3Amain)

</details>
