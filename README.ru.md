<p align="center">
  <a href="README.md" lang="zh-Hans">简体中文</a> · <a href="README.en.md" lang="en">English</a> · <a href="README.es.md" lang="es">Español</a> · <a href="README.pt.md" lang="pt">Português</a> · <a href="README.fr.md" lang="fr">Français</a> · <a href="README.ja.md" lang="ja">日本語</a> · <strong>Русский</strong>
</p>

<h1 align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/ru/"><img src="docs/media/readme-banner.webp" width="1200" alt="PicBranch"></a>
</h1>

<p align="center">
  <strong>Приложение для просмотра фотографий на Android с поддержкой папок и сетевых хранилищ NAS.</strong><br>
  Просматривайте снимки по папкам или листайте фотографии из выбранной папки и всех её подпапок подряд.
</p>

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>Скачать последнюю тестовую версию</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">Скачать стабильную версию</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/ru/">Сайт проекта</a> · <a href="docs/release-2.9.md">Что нового в версии 2.9</a>
</p>

## Снимки экрана

<p align="center">
  <a href="docs/media/l10n/ru/library.webp"><img src="docs/media/l10n/ru/library.webp" width="31%" alt="Демонстрационный альбом на экране пользовательских альбомов"></a>
  <a href="docs/media/l10n/ru/explorer.webp"><img src="docs/media/l10n/ru/explorer.webp" width="31%" alt="Файловый менеджер показывает девять фотографий Earth Atlas с указанием исходной папки для каждого снимка"></a>
  <a href="docs/media/l10n/ru/reader.webp"><img src="docs/media/l10n/ru/reader.webp" width="31%" alt="Демонстрационная фотография, открытая для просмотра"></a>
</p>

Снимки сделаны на Redmi K80 Pro со светлой темой. Откройте любое изображение в исходном разрешении. [Снимок экрана настроек](docs/media/l10n/ru/settings.webp) · [Снимок экрана выбора языка](docs/media/l10n/ru/language.webp)

## От альбома к следующей фотографии

- **Открывайте свои альбомы и папки** — Просматривайте системные альбомы, папки на телефоне и сетевые папки SMB 2/3 на NAS.
- **Переходите между папками** — Откройте одну папку в файловом менеджере или соберите в одну последовательность фотографии из неё и её подпапок.
- **Настраивайте просмотр под себя** — Выбирайте перелистывание или непрерывную прокрутку по горизонтали или вертикали, настраивайте зоны касания и параметры изображения и продолжайте с места, на котором остановились.

## Язык приложения

В разделе **Настройки → Язык приложения** выберите один из семи языков или пункт **Как в системе**. Интерфейс и сообщения приложения будут отображаться на выбранном языке.

## Установка и проверка

Требуется Android 8.0 или новее. Скачайте APK и соответствующий файл `.sha256`, сравните контрольную сумму SHA‑256 и установите приложение. Стабильная версия обновляется поверх установленной, а у тестовой версии отдельные настройки и история просмотра.

```powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.9.apk
```

## Подробнее о PicBranch

[Руководство пользователя (на китайском)](docs/usage.md) · [Демонстрационный альбом и источники снимков NASA](docs/demo-album.md) · [Сообщить о проблеме](https://github.com/HuaHua-Technophile/PicBranch/issues)

<details>
<summary>Сборка из исходного кода</summary>

Используйте JDK 17, Android SDK Platform 35 и Build Tools 35.0.0.

```bash
./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug
```

```powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
```

[Архитектура (на китайском)](docs/architecture.md) · [Проверка сборки (на китайском)](docs/verification.md) · [CI для Android](https://github.com/HuaHua-Technophile/PicBranch/actions/workflows/android.yml?query=branch%3Amain)

</details>
