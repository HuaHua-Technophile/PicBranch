<p align="center">
  <a href="README.md" lang="zh-Hans">简体中文</a> · <a href="README.en.md" lang="en">English</a> · <a href="README.es.md" lang="es">Español</a> · <strong>Português</strong> · <a href="README.fr.md" lang="fr">Français</a> · <a href="README.ja.md" lang="ja">日本語</a> · <a href="README.ru.md" lang="ru">Русский</a>
</p>

<h1 align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/pt/"><img src="docs/media/readme-banner.webp" width="1200" alt="PicBranch"></a>
</h1>

<p align="center">
  <strong>Um visualizador de fotos para Android, feito para pastas e compartilhamentos de NAS.</strong><br>
  Navegue por uma pasta de cada vez ou passe pelas fotos de todas as subpastas em sequência.
</p>

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>Baixar a última versão de teste</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">Baixar a versão estável</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/pt/">Site do projeto</a> · <a href="docs/release-2.9.md">Novidades da versão 2.9</a>
</p>

## Capturas de tela

<p align="center">
  <a href="docs/media/l10n/pt/library.webp"><img src="docs/media/l10n/pt/library.webp" width="31%" alt="Um álbum de exemplo na tela de álbuns personalizados"></a>
  <a href="docs/media/l10n/pt/explorer.webp"><img src="docs/media/l10n/pt/explorer.webp" width="31%" alt="O explorador mostra nove fotos de Earth Atlas, cada uma com sua pasta de origem"></a>
  <a href="docs/media/l10n/pt/reader.webp"><img src="docs/media/l10n/pt/reader.webp" width="31%" alt="Uma foto de exemplo aberta no visualizador"></a>
</p>

Capturas feitas em um Redmi K80 Pro com o tema claro. Abra qualquer imagem para vê-la na resolução original. [Captura das configurações](docs/media/l10n/pt/settings.webp) · [Captura da seleção de idioma](docs/media/l10n/pt/language.webp)

## Do álbum à próxima foto

- **Abra seus álbuns e pastas** — Navegue pelos álbuns do sistema, pelas pastas do celular ou pelos compartilhamentos SMB 2/3 de um NAS.
- **Passe de uma pasta a outra** — No explorador, abra uma pasta ou reúna as fotos dela e das subpastas em uma única sequência.
- **Ajuste a visualização ao seu jeito** — Alterne entre a troca de páginas e a rolagem contínua, na horizontal ou na vertical. Ajuste as áreas de toque e o tratamento da imagem e retome o álbum do ponto onde parou.

## Idioma do aplicativo

Em **Configurações → Idioma do aplicativo**, escolha um dos sete idiomas ou selecione **Sistema**. A interface e as mensagens do aplicativo seguem a opção escolhida.

## Instalação e verificação

Requer Android 8.0 ou posterior. Baixe o APK e o arquivo `.sha256` correspondente, compare a soma SHA‑256 e instale o aplicativo. É possível atualizar a versão estável sobre a instalação atual. A versão de teste tem configurações e histórico próprios.

```powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.9.apk
```

## Mais sobre o PicBranch

[Guia de uso (em chinês)](docs/usage.md) · [Álbum de exemplo e créditos das imagens da NASA](docs/demo-album.md) · [Relatar um problema](https://github.com/HuaHua-Technophile/PicBranch/issues)

<details>
<summary>Compilar a partir do código-fonte</summary>

Use JDK 17, Android SDK Platform 35 e Build Tools 35.0.0.

```bash
./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug
```

```powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
```

[Arquitetura (em chinês)](docs/architecture.md) · [Guia de verificação (em chinês)](docs/verification.md) · [CI do Android](https://github.com/HuaHua-Technophile/PicBranch/actions/workflows/android.yml?query=branch%3Amain)

</details>
