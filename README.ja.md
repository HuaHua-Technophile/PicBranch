<p align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/ja/"><img src="docs/media/l10n/ja/banner.webp" width="1200" alt="PicBranch 2.9 の横長バナー。右側にサブフォルダーを含む写真一覧とサムネイル帯付きの閲覧画面"></a>
</p>

<p align="center">
  <a href="README.md" lang="zh-Hans">简体中文</a> · <a href="README.en.md" lang="en">English</a> · <a href="README.es.md" lang="es">Español</a> · <a href="README.pt.md" lang="pt">Português</a> · <a href="README.fr.md" lang="fr">Français</a> · <strong>日本語</strong> · <a href="README.ru.md" lang="ru">Русский</a>
</p>

<h1 align="center">🖼️ PicBranch</h1>

<p align="center">
  <strong>📂 サブフォルダーまでまとめて表示し、フォルダーをまたいで写真を続けてめくれます。</strong><br>
  端末のアルバム、ローカルフォルダー、NAS の SMB 共有を閲覧できる Android 写真ビューアーです。
</p>

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>最新のテスト版をダウンロード</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">安定版をダウンロード</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/ja/">プロジェクトサイト</a> · <a href="docs/release-2.12.md">2.12 の更新内容</a>
  <br><a href="#browse-across-folders">サブフォルダーもまとめて閲覧</a> · <a href="#device-preview">実機スクリーンショット</a> · <a href="#app-language">アプリの言語</a> · <a href="#browsing-settings">閲覧と設定ガイド</a>
</p>

<a name="browse-across-folders"></a>

## 🧭 サブフォルダーもまとめて閲覧

**カスタムアルバム**で **＋** を押して、ローカルフォルダーや SMB 共有を追加します。ファイルブラウザーの戻るボタンの横にある **サブフォルダー内の画像も表示**（重なった写真のアイコン）をタップすると、開いているフォルダーとすべてのサブフォルダーの写真が一つの一覧に表示されます。写真を開いた後も同じ順番で閲覧できます。強調表示されたフォルダーアイコンで **フォルダー別に表示** に戻れます。

### Earth Atlas で試す

ファイルブラウザーで **名前の昇順**に並べ替えます。実機スクリーンショットでは、NASA の写真 9 枚を使っています。

| 見たい範囲 | 操作 |
| --- | --- |
| アルバム全体 | `Earth Atlas` の一番上のフォルダーで重なった写真のアイコンをタップすると、**9 枚**を一つの一覧に表示できます。 |
| 山と氷河だけ | `03 Mountains` を開いて同じアイコンをタップすると、`Glaciers` を含む **3 枚**を表示します。 |
| 同じ階層の別フォルダーに移る | アルバム全体の一覧から `01 Lakes` の `02 Lake Baikal` を開き、次の写真に進むと `02 Dunes` の `03 Namib Dunes` に移ります。 |
| 一つ深い階層に移る | `03 Mountains` の一覧から `05 Himalayas` を開き、次へ進むと `Glaciers` の `06 Malaspina Glacier` に移ります。 |

**閲覧と操作**でパスを含む情報テンプレートを選ぶと、写真がどのフォルダーにあるかを確認できます。あとで続きを見るにはアルバムを長押しし、閲覧の再開を選びます。[サンプルの使い方と NASA 画像の出典（中国語）](docs/demo-album.md)

<a name="device-preview"></a>

## 📱 実機スクリーンショット

<p align="center">
  <a href="docs/media/l10n/ja/explorer.webp"><img src="docs/media/l10n/ja/explorer.webp" width="480" alt="PicBranch 2.9 で Earth Atlas のルートから写真 9 枚を一覧に表示し、各サムネイルに元のフォルダー名を表示"></a>
</p>

<p align="center">
  <strong>サブフォルダーを含む一覧</strong> · PicBranch 2.9 · <a href="docs/media/l10n/ja/explorer.webp">原寸画像を表示（1440 × 3200）</a><br>
  Earth Atlas の最上位フォルダーとその配下にある写真 9 枚をまとめて表示。各サムネイルに元のフォルダー名が表示されます。
</p>

<p align="center">
  <a href="docs/media/l10n/ja/library.webp"><img src="docs/media/l10n/ja/library.webp" width="31%" alt="カスタムアルバムに表示されたサンプルアルバム"></a>
  <a href="docs/media/l10n/ja/reader.webp"><img src="docs/media/l10n/ja/reader.webp" width="31%" alt="ビューアーで開いたサンプル写真"></a>
</p>

Redmi K80 Pro のライトテーマで撮影。画像を開くと元の解像度で確認できます。 [設定画面のスクリーンショット](docs/media/l10n/ja/settings.webp) · [言語設定のスクリーンショット](docs/media/l10n/ja/language.webp)

## 🗂️ アルバムと写真の保存先

システムアルバムを表示するには Android の写真アクセス許可が必要です。未許可の場合はシステムアルバムの画面に許可ボタンが表示されます。カスタムアルバムにはローカルフォルダーや SMB 2/3 共有を追加できます。DAVx⁵ の WebDAV マウントを Android のファイル選択画面から追加した場合は、カスタムアルバムの一覧に保存先を表示できます。

システムアルバムとカスタムアルバムでは、並べ替えを別々に記憶します。撮影日時がない場合はファイルの更新日時を使い、閲覧画面にも選んだ順番が反映されます。アルバムの長押しで名前、表紙、表示の有無を設定できます。履歴は写真別・アルバム別に切り替えられ、期間を指定して削除できます。日付の年は 2 桁で表示されます。

<a name="app-language"></a>

## 🌐 アプリの言語

**設定** の一番下にある **アプリの言語** で 7 言語から選ぶか、**システム** を選択します。画面とアプリ内のメッセージには選んだ言語が適用されます。 Android 13 以降では、Android のアプリ設定から PicBranch の言語を変更することもできます。

<a name="browsing-settings"></a>

## 🎛️ 閲覧と設定ガイド

### 🖼️ 表示とファイルブラウザー

<details>
<summary>表示項目、検索、動画の設定</summary>

- **アルバム一覧とファイルブラウザー。** 設定のホームと第 2 階層のカードでは表示形式を切り替えたり、表示の詳細設定を開いたりできます。グリッドとリストそれぞれで、名前と詳細の文字サイズを記憶します。グリッドは 2〜4 列と 1:1・3:4・2:3 の比率を選べます。リストの表示密度は 3 段階で、設定は見本に反映されます。
- **表示する項目とサムネイル。** 項目の表示と順序を選びます。ファイル名と拡張子はまとめてドラッグできます。名前の行数は 1〜3 行で、収まらない文字は最終行の端で薄くなります。サムネイルの文字は写真に重ねるか、写真の下に表示できます。ファイルブラウザーの初期値は 3 列、名前 13 sp、詳細 10 sp です。1 px の間隔を選ぶと外側の列が画面のセーフエリアに接します。表紙の余白には自動抽出色、指定色、透過を使えます。
- **フォルダーと動画。** サブフォルダーのパスをタップして上の階層へ戻れます。フォルダー別の表示にはアクセス可能なファイルが並びます。動画は 0.5〜2 倍速で再生でき、アルバムの動画表示を有効にするとまとめて表示する一覧に含まれます。動画のサムネイルには右上に印が付きます。
- **検索。** アルバムは名前や場所、履歴は写真やアルバム、ファイルブラウザーは現在の範囲内のファイル名を検索できます。設定の検索結果から基本フィルターや拡大時のサンプリングを変更できます。スライドショーの秒数、区切り文字、カスタムテンプレート、RGB 値はキーボードからも確定できます。
- **外観と初期化。** システム設定、ライト、ダーク、黒のテーマを選べます。テーマ色、背景画像、フォント、文字サイズ、間隔を調整できます。パネルごとの初期化に加えて、追加したアルバム、ファイル、閲覧履歴を保ったままアプリ全体の設定を初期化できます。

</details>

### 🎞️ 閲覧、タップ操作、画像調整

ページめくり、横方向と縦方向の連続表示を切り替えられます。フィルムストリップ、進行バー、スライドショーで閲覧を進め、読み込みに失敗した場合は画面上から再試行できます。初期倍率や位置、ページ切り替え、アルバムの端での動作を設定できます。シングルタップとダブルタップの設定には操作範囲の見本があります。

画像調整では元の写真と調整後を並べて確認できます。描画設定には透過部分の色、背景、基本フィルター、サンプリングの選択肢があります。色調、反転、回転は写真の表示に反映されます。

[2.9 の操作比較と参考スクリーンショット（解説は英語、画像内の表示は中国語）](https://github.com/HuaHua-Technophile/PicBranch/blob/9d06117/README.en.md#device-preview)

<a name="install-or-build"></a>

## 📦 インストールと検証

Android 8.0 以上に対応しています。APK と対応する `.sha256` ファイルをダウンロードし、SHA‑256 チェックサムを照合してからインストールしてください。安定版は上書き更新でき、テスト版は別の設定と閲覧履歴を持ちます。 写真を削除すると、保存先にある元のファイルが削除されます。

```powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.12.apk
```

## 🧪 テスト版と開発資料

`main` への更新はビルド、単体テスト、Lint に通るとテスト版に反映されます。バージョンの短いコミット ID から GitHub Actions のビルドを確認できます。`v` タグは安定版の公開に使われます。

[ファイルブラウザーの設計と検証（中国語）](docs/explorer-redesign.md) · [監査と試験結果（中国語）](docs/audit-20261203.md)

## 🛠️ PicBranch の詳しい情報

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
