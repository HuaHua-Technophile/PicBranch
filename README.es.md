<p align="center">
  <a href="README.md" lang="zh-Hans">简体中文</a> · <a href="README.en.md" lang="en">English</a> · <strong>Español</strong> · <a href="README.pt.md" lang="pt">Português</a> · <a href="README.fr.md" lang="fr">Français</a> · <a href="README.ja.md" lang="ja">日本語</a> · <a href="README.ru.md" lang="ru">Русский</a>
</p>

<h1 align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/es/"><img src="docs/media/readme-banner.webp" width="1200" alt="PicBranch"></a>
</h1>

<p align="center">
  <strong>Un visor de fotos para Android, pensado para carpetas y recursos compartidos de un NAS.</strong><br>
  Explora una carpeta o pasa de una foto a otra por todo su árbol de subcarpetas.
</p>

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>Descargar la última versión de prueba</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">Descargar la versión estable</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/es/">Sitio del proyecto</a> · <a href="docs/release-2.9.md">Novedades de la versión 2.9</a>
</p>

## Capturas de pantalla

<p align="center">
  <a href="docs/media/l10n/es/library.webp"><img src="docs/media/l10n/es/library.webp" width="31%" alt="Un álbum de ejemplo en la pantalla de álbumes personalizados"></a>
  <a href="docs/media/l10n/es/explorer.webp"><img src="docs/media/l10n/es/explorer.webp" width="31%" alt="El explorador muestra nueve fotos de Earth Atlas, cada una con su carpeta de origen"></a>
  <a href="docs/media/l10n/es/reader.webp"><img src="docs/media/l10n/es/reader.webp" width="31%" alt="Una fotografía de ejemplo abierta en el visor"></a>
</p>

Capturas tomadas en un Redmi K80 Pro con el tema claro. Abre cualquier imagen para verla a tamaño completo. [Captura de la configuración](docs/media/l10n/es/settings.webp) · [Captura del selector de idioma](docs/media/l10n/es/language.webp)

## Del álbum a la siguiente foto

- **Abre tus álbumes y carpetas** — Explora los álbumes del sistema, las carpetas del teléfono o los recursos SMB 2/3 de un NAS.
- **Pasa de una carpeta a otra** — Desde el explorador, abre una sola carpeta o reúne sus fotos y las de sus subcarpetas en una misma secuencia.
- **Ajusta el visor a tu gusto** — Elige entre pasar página o desplazarte de forma continua en horizontal o en vertical, ajusta las zonas táctiles y la imagen, y retoma el álbum donde lo dejaste.

## Idioma de la aplicación

En **Configuración → Idioma de la aplicación**, elige uno de los siete idiomas o selecciona **Sistema**. La interfaz y los mensajes de la aplicación se muestran en el idioma elegido.

## Instalación y verificación

Requiere Android 8.0 o posterior. Descarga el APK y el archivo `.sha256` correspondiente, comprueba la suma SHA‑256 e instala la aplicación. La versión estable se puede actualizar sobre la instalación existente. La versión de prueba mantiene su propia configuración e historial.

```powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.9.apk
```

## Más sobre PicBranch

[Guía de uso (en chino)](docs/usage.md) · [Álbum de ejemplo y créditos de las imágenes de la NASA](docs/demo-album.md) · [Informar de un problema](https://github.com/HuaHua-Technophile/PicBranch/issues)

<details>
<summary>Compilar desde el código fuente</summary>

Usa JDK 17, Android SDK Platform 35 y Build Tools 35.0.0.

```bash
./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug
```

```powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
```

[Arquitectura (en chino)](docs/architecture.md) · [Guía de verificación (en chino)](docs/verification.md) · [CI de Android](https://github.com/HuaHua-Technophile/PicBranch/actions/workflows/android.yml?query=branch%3Amain)

</details>
