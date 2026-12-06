<p align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/es/"><img src="docs/media/l10n/es/banner.webp" width="1200" alt="PicBranch 2.9 en español, con capturas reales del recorrido por subcarpetas y del visor con tira de miniaturas"></a>
</p>

<p align="center">
  <a href="README.md" lang="zh-Hans">简体中文</a> · <a href="README.en.md" lang="en">English</a> · <strong>Español</strong> · <a href="README.pt.md" lang="pt">Português</a> · <a href="README.fr.md" lang="fr">Français</a> · <a href="README.ja.md" lang="ja">日本語</a> · <a href="README.ru.md" lang="ru">Русский</a>
</p>

<h1 align="center"><a name="picbranch"></a>🖼️ PicBranch</h1>

<p align="center">
  <strong>Pasa de una foto a otra, de carpeta en carpeta.</strong><br>
  PicBranch reúne en Android las fotos de la carpeta actual y de todas sus subcarpetas en una sola vista.
</p>

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>Descargar la última versión de prueba</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">Descargar la versión estable</a><br>
  <a href="#recorrer-carpetas">Recorrer carpetas</a> · <a href="#capturas-de-pantalla">Capturas en español</a> · <a href="#idioma-de-la-aplicación">Idioma</a> · <a href="#browsing-settings">Navegación y configuración</a> · <a href="#instalación-y-verificación">Instalación</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/es/">Sitio del proyecto</a> · <a href="docs/release-2.11.md">Novedades de la versión 2.11</a>
</p>

**Visor de fotos para Android, carpetas locales y recursos compartidos por SMB 2/3.** Explora por carpetas o recorre todas las fotos de una rama del álbum. Puedes continuar donde lo dejaste.

<a name="recorrer-carpetas"></a>
<a name="del-álbum-a-la-siguiente-foto"></a>

## 🧭 Recorre el álbum Earth Atlas

**Álbumes personalizados → +** permite añadir una carpeta propia o una carpeta de un NAS compartida mediante SMB. Para probar los recorridos con las mismas nueve imágenes de la NASA, crea el álbum **Earth Atlas** siguiendo el [árbol de carpetas y los créditos de las fotografías](docs/demo-album.md) (guía en chino). En el explorador, selecciona **Nombre → Ascendente**.

| Recorrido | Qué hacer | Qué verás |
| --- | --- | --- |
| 🗂️ Incluye las subcarpetas | En la raíz de `Earth Atlas`, toca el icono de fotos apiladas junto a Atrás. Entra en `03 Mountains` y pulsa el mismo icono para limitar el recorrido. | Desde la raíz aparecen **nueve fotos**. Desde `03 Mountains` aparecen **tres**, una del Himalaya y dos de `Glaciers`. |
| ↔️ Pasa a otra carpeta del mismo nivel | En el recorrido desde la raíz, abre `02 Lake Baikal` y pasa a la siguiente foto. | Pasas de `01 Lakes` a `02 Dunes`, donde se encuentra `03 Namib Dunes`. |
| ↘️ Pasa a una carpeta de un nivel inferior | En el recorrido de `03 Mountains`, abre `05 Himalayas` y pasa a la siguiente foto. | Se abre `06 Malaspina Glacier` en `03 Mountains/Glaciers`, un nivel más abajo. |

Al abrir una foto desde la vista por carpetas, el visor sigue las fotos de esa carpeta. Si quieres ver la ruta durante el recorrido, en **Configuración → Lectura y navegación → Plantilla de información** elige un modelo que incluya la ruta. Al ocultar las herramientas aparece al pie de la foto. Mantén pulsado un álbum y elige **Continuar viendo** para retomar el recorrido guardado.

<details>
<summary>Ver la secuencia histórica de Earth Atlas (interfaz en chino)</summary>

- **Alcance** · [Raíz por carpetas](docs/media/atlas-folders.webp) · [Nueve fotos desde la raíz](docs/media/atlas-traverse.webp) · [Tres fotos en la rama Mountains](docs/media/atlas-subtree.webp).
- **Mismo nivel** · [Lago Baikal en 01 Lakes](docs/media/atlas-sibling-lake.webp) → [Dunas del Namib en 02 Dunes](docs/media/atlas-sibling-dunes.webp).
- **Nivel inferior** · [Himalaya en 03 Mountains](docs/media/atlas-depth-mountains.webp) → [Glaciar Malaspina en Glaciers](docs/media/atlas-depth-glacier.webp).

</details>

<a name="capturas-de-pantalla"></a>

## 📱 Capturas de pantalla en español

<p align="center">
  <a href="docs/media/l10n/es/explorer.webp"><img src="docs/media/l10n/es/explorer.webp" width="480" alt="PicBranch 2.9 reúne las nueve fotos de Earth Atlas y muestra la carpeta de origen en cada miniatura"></a>
</p>

<p align="center">
  <strong>Resultado del recorrido</strong> · PicBranch 2.9 · <a href="docs/media/l10n/es/explorer.webp">Ver la captura original (1440 × 3200)</a><br>
  Nueve fotos reunidas desde la raíz de Earth Atlas, cada una con su carpeta de origen.
</p>

<p align="center">
  <a href="docs/media/l10n/es/library.webp"><img src="docs/media/l10n/es/library.webp" width="31%" alt="Seis álbumes de ejemplo en la pestaña Álbumes personalizados"></a>
  <a href="docs/media/l10n/es/reader.webp"><img src="docs/media/l10n/es/reader.webp" width="31%" alt="El visor muestra el glaciar Malaspina con las herramientas abiertas"></a>
</p>

Tomadas con un Redmi K80 Pro en tema claro. Abre cualquier captura para verla en su resolución original. [Configuración de navegación](docs/media/l10n/es/settings.webp) · [Selección del idioma de la aplicación](docs/media/l10n/es/language.webp)

<a name="idioma-de-la-aplicación"></a>

## 🌐 Idioma de la aplicación

Al final de **Configuración**, en la sección **Idioma de la aplicación**, selecciona **Sistema** o elige 简体中文, English, Español, Português, Français, 日本語 o Русский. El idioma se aplica a la interfaz, los avisos y los mensajes de error. A partir de Android 13 también puedes elegirlo desde los ajustes de la aplicación en el sistema. [Selector en español](docs/media/l10n/es/language.webp)

<a name="browsing-settings"></a>

## 🎛️ Referencia de navegación y configuración

### 🗂️ Explorador de archivos y búsqueda

- **Navegación por carpetas.** Dentro de una subcarpeta, toca cualquier elemento de la ruta para saltar a esa carpeta superior. La vista por carpetas muestra todos los archivos a los que tiene acceso PicBranch. En un álbum personalizado, el icono de fotos apiladas reúne los contenidos multimedia de la carpeta y sus subcarpetas. Toca la carpeta resaltada para volver a ver los archivos del nivel actual. Cada vista conserva su posición.
- **Fotos y vídeos.** Abre un vídeo desde su carpeta y ajusta la velocidad entre 0,5× y 2×. Activa **Mostrar vídeos en álbumes** si quieres incluirlos al recorrer subcarpetas. Las miniaturas de vídeo llevan una marca arriba a la derecha.
- **Búsqueda.** Las pestañas de álbumes buscan por nombre y ubicación, el historial por foto o álbum y Configuración por controles, opciones y valores. El explorador busca nombres de archivo en la carpeta actual o en el recorrido de contenidos multimedia activo. Si falla la consulta, puedes reintentar con el mismo texto. Al cerrar la búsqueda, se restablece la posición anterior.
- **Acciones desde resultados.** Cambia el filtro o el método de muestreo desde la búsqueda de Configuración. Los controles con vista previa, ordenación o edición adicional abren el panel correspondiente y conservan la consulta. Los campos de intervalo de la presentación de diapositivas, separador de rutas, plantilla propia y valores RGB se pueden confirmar con **Aplicar** o con la tecla de confirmación del teclado.

### 🎛️ Miniaturas, listas y campos visibles

- **Formatos por separado.** En **Configuración → Navegación**, el icono de casa abre **Álbumes del sistema / Álbumes personalizados** y el de carpeta abre **Explorador de archivos de segundo nivel**. En ambos se puede cambiar de vista desde la fila visible o entrar en sus ajustes. Cada ámbito recuerda sus propios tamaños de texto para el nombre y los detalles, tanto en la cuadrícula como en la lista.
- **Cuadrícula y densidad.** Elige 2, 3 o 4 columnas, proporciones de 1:1, 3:4 o 2:3 y varias separaciones. La separación afecta también a los márgenes exteriores. El ajuste de 1 px mantiene un píxel entre miniaturas y acerca las columnas exteriores a los bordes seguros. La página de álbumes usa el ajuste estándar de forma predeterminada y el explorador, tres columnas con 1 px de separación. La densidad de la lista se ajusta de forma independiente.
- **Vista previa.** La cuadrícula de ejemplo refleja las columnas, la proporción y la separación elegidas. La lista de ejemplo refleja su densidad. El explorador muestra por defecto el nombre a 13 sp y los detalles a 10 sp, sobre la miniatura y con sombra. Puedes colocar el texto debajo de la imagen y ver el cambio al momento.
- **Orden y líneas.** Selecciona qué campos aparecen y arrástralos para cambiar su orden. El nombre del archivo y la extensión se arrastran juntos. Arrastra también el nombre del álbum si quieres moverlo. En la fila arrastrable del nombre elige una, dos o tres líneas. El nombre ocupa una sola línea de forma predeterminada y se desvanece al final de la última línea visible si es demasiado largo.
- **Portadas completas.** Al mostrar la foto completa, el espacio sobrante toma por defecto un color de la propia imagen. Se recuerda la opción de relleno elegida. El relleno transparente deja ver el fondo del tema o el fondo personalizado. Las listas muestran una portada cuadrada al comienzo de cada fila.
- **Restablecer ajustes.** Restablece un panel para recuperar sus propios valores predeterminados. Restablecer toda la aplicación conserva los álbumes importados, los archivos originales y el historial de lectura.

### 📖 Lectura, imagen y apariencia

- **Modo de lectura.** Puedes avanzar foto a foto o desplazarte de forma continua en horizontal o en vertical. Haz visibles la barra de progreso o la tira de miniaturas para saltar a otra foto. El índice de fotos y el explorador se deslizan bajo sus barras flotantes. Si una imagen tarda en cargarse, el visor muestra el estado. Si falla la carga, toca **Reintentar** para volver a abrirla.
- **Gestos y zoom.** El panel de lectura ilustra las zonas de toque simple y doble. Para el zoom inicial hay un selector ilustrado de nueve posiciones. El panel de renderizado incluye muestras para zonas transparentes. Puedes cambiar las transiciones entre páginas, las opciones para volver a una imagen aleatoria, la transparencia, los filtros y el muestreo en filas de selección. En pantallas estrechas, desliza esas filas en horizontal para ver todas las opciones.
- **Imagen y orientación.** Los ajustes de imagen muestran una muestra original y el efecto resultante, lado a lado. Puedes ajustar el color y voltear la imagen. En la fila **Orientación de la pantalla** puedes elegir **Auto**, **paisaje** o **retrato**.
- **Tema y tipografía.** Alterna entre **Sistema**, **Claro**, **Oscuro** y **Negro**, y elige el color de acento del sistema o uno de los siete colores fijos. Hay cuatro ajustes de espaciado de la interfaz, tres tamaños de texto y una fila para elegir o importar fuentes. Selecciona un relleno personalizado para mostrar su editor de color.

### 🕘 Álbumes e historial

- Los álbumes del sistema y los personalizados conservan su propio orden. De forma predeterminada, las fotos aparecen de más reciente a más antigua por fecha de captura. Si esta falta se usa la fecha de modificación. El visor sigue el orden elegido.
- Las listas ofrecen las densidades compacta, estándar y espaciosa. De forma predeterminada, muestran el nombre del álbum y el número de elementos. Puedes añadir la ubicación, la fecha de la foto más reciente, la fecha de modificación o el progreso. El campo de origen aparece en la lista de álbumes personalizados e identifica carpetas locales, recursos SMB y montajes WebDAV de DAVx⁵ importados con el selector de archivos de Android.
- La pestaña de álbumes personalizados tiene un botón para añadir orígenes. Mantén pulsado un álbum para cambiar su título, portada o visibilidad. Cuando termina de examinar una carpeta vacía, la aplicación muestra un aviso.
- En **Álbumes del sistema** aparece un botón central para conceder acceso cuando falta el permiso. En Android 14 y posteriores puedes autorizar únicamente las fotos seleccionadas. También puedes usar una carpeta independiente o un recurso compartido SMB.
- El historial se puede consultar por foto o por álbum, para retomar la navegación. Puedes elegir un intervalo para borrar registros. Las fechas se muestran con años de dos cifras. También puedes usar una portada propia, un color del sistema o una imagen de fondo. Las barras superior e inferior se animan al cambiar de vista.

<details>
<summary>🗃️ Galería de referencia de versiones anteriores (interfaz en chino)</summary>

- **Álbumes** · [Del sistema](docs/media/system.webp) · [Personalizados](docs/media/home.webp) · [Acciones de álbum](docs/media/album-menu.webp) · [Álbumes ocultos](docs/media/hidden.webp) · [Permiso de fotos](docs/media/system-album-permission.webp).
- **Listas y portadas** · [Lista del sistema](docs/media/home-list-system.webp) · [Lista personalizada](docs/media/home-list-custom.webp) · [Campo y orden](docs/media/home-list-fields.webp) · [Vista inicial](docs/media/thumbnail-options-home.webp) · [Comparación de densidades](docs/media/display-density.webp) · [Relleno de portada](docs/media/home-fill-options.webp) · [Portada transparente](docs/media/home-transparent-fill.webp).
- **Explorador** · [Cuadrícula](docs/media/explorer.webp) · [Lista detallada](docs/media/explorer-details.webp) · [Recorrido multimedia](docs/media/explorer-media.webp) · [Miniaturas 2:3](docs/media/explorer-portrait.webp) · [Separación](docs/media/thumbnail-spacing.webp) · [Campos y vista previa](docs/media/explorer-field-order.webp) · [Opciones de visualización](docs/media/explorer-settings.webp) · [Tamaño de texto](docs/media/explorer-font-presets.webp) · [Ejemplo de texto](docs/media/explorer-text-preview.webp) · [Barra flotante](docs/media/explorer-floating.webp) · [Reproductor de vídeo](docs/media/video.webp).
- **Lectura** · [Vista de fotos](docs/media/gallery.webp) · [Pantalla completa](docs/media/reader.webp) · [Índice flotante](docs/media/gallery-floating.webp) · [Reintento](docs/media/reader-retry.webp) · [Vista vacía](docs/media/folder-empty.webp) · [Ajustes de lectura](docs/media/reader-settings.webp) · [Zonas de toque](docs/media/reader-tap-zones.webp) · [Campos editables](docs/media/reader-editors.webp).
- **Configuración y apariencia** · [Configuración general](docs/media/settings.webp) · [Restablecimiento](docs/media/settings-reset.webp) · [Renderizado](docs/media/render-settings.webp) · [Ajustes de imagen](docs/media/image-adjustments.webp) · [Tema y fondo](docs/media/settings-appearance.webp) · [Espaciado y tipografía](docs/media/settings-interface-profiles.webp) · [Color personalizado](docs/media/render-custom-color.webp) · [Barra sobre fondo](docs/media/glass-wallpaper.webp) · [Diálogo sobre fondo](docs/media/glass-dialog.webp).
- **Búsqueda** · [Álbumes](docs/media/search-system.webp) · [Historial](docs/media/search-history.webp) · [Configuración](docs/media/search-settings.webp) · [Archivos](docs/media/search-explorer.webp) · [Controles directos en resultados](docs/media/search-settings-render.webp).
- **Historial y orden** · [Por foto](docs/media/history.webp) · [Por álbum](docs/media/history-albums.webp) · [Borrar por fechas](docs/media/history-clear.webp) · [Intervalo personalizado](docs/media/history-date-picker.webp) · [Ordenar una galería](docs/media/sort.webp) · [Ordenar álbumes del sistema](docs/media/home-album-sort.webp) · [Ordenar álbumes personalizados](docs/media/home-custom-sort.webp).

</details>

<a name="instalación-y-verificación"></a>

## 📦 Instalación y verificación

Requiere Android 8.0 o posterior. Descarga el APK y su archivo `.sha256` de la misma página. Comprueba la suma SHA-256 antes de instalar. La versión estable 2.11 conserva el certificado de firma para actualizar una instalación estable anterior. La versión de prueba y la estable pueden coexistir y guardan por separado la configuración y el historial. [Novedades 2.11 (chino e inglés)](docs/release-2.11.md)

```powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.11.apk
```

### 🛠️ Compilación desde el código fuente

Usa JDK 17, Android SDK Platform 35 y Build Tools 35.0.0. En Linux o macOS, ejecuta el comando siguiente.

```bash
./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug
```

En Windows, usa este comando.

```powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
```

## 🧪 Prueba la versión de desarrollo

Cada cambio enviado a `main` actualiza la versión de prueba después de que pasen la compilación, las pruebas unitarias y Lint. El identificador corto de confirmación del APK de prueba permite localizar su ejecución. Las etiquetas de versión que empiezan por `v` publican una versión estable. [CI de Android](https://github.com/HuaHua-Technophile/PicBranch/actions/workflows/android.yml?query=branch%3Amain)

## 🔗 Más sobre PicBranch

[Guía de uso (en chino)](docs/usage.md) · [Álbum de ejemplo y créditos de la NASA (en chino)](docs/demo-album.md) · [Diseño y verificación del explorador (en chino)](docs/explorer-redesign.md) · [Auditoría y pruebas de diciembre (en chino)](docs/audit-20261203.md) · [Arquitectura (en chino)](docs/architecture.md) · [Guía de verificación (en chino)](docs/verification.md) · [Informar de un problema](https://github.com/HuaHua-Technophile/PicBranch/issues)
