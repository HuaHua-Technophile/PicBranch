<p align="center">
  <a href="https://huahua-technophile.github.io/PicBranch/pt/"><img src="docs/media/l10n/pt/banner.webp" width="1200" alt="PicBranch 2.9 em português, com capturas reais do percurso pelas subpastas e do visualizador com faixa de miniaturas"></a>
</p>

<p align="center">
  <a href="README.md" lang="zh-Hans">简体中文</a> · <a href="README.en.md" lang="en">English</a> · <a href="README.es.md" lang="es">Español</a> · <strong>Português</strong> · <a href="README.fr.md" lang="fr">Français</a> · <a href="README.ja.md" lang="ja">日本語</a> · <a href="README.ru.md" lang="ru">Русский</a>
</p>

<h1 align="center"><a name="picbranch"></a>🖼️ PicBranch</h1>

<p align="center">
  <strong>Passe de uma foto para outra, de pasta em pasta.</strong><br>
  No Android, o PicBranch reúne as fotos da pasta atual e de todas as subpastas em uma única tela.
</p>

<p align="center">
  <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/tag/dev"><strong>Baixar a versão de teste mais recente</strong></a> · <a href="https://github.com/HuaHua-Technophile/PicBranch/releases/latest">Baixar a versão estável</a><br>
  <a href="#percorrer-pastas">Percorrer pastas</a> · <a href="#capturas-de-tela">Capturas em português</a> · <a href="#idioma-do-aplicativo">Idioma</a> · <a href="#browsing-settings">Navegação e configurações</a> · <a href="#instalação-e-verificação">Instalação</a><br>
  <a href="https://huahua-technophile.github.io/PicBranch/pt/">Site do projeto</a> · <a href="docs/release-2.10.md">Novidades da versão 2.10</a>
</p>

**Visualizador de fotos para Android, pastas locais e compartilhamentos SMB 2/3.** Navegue pasta por pasta ou percorra todas as fotos de um ramo do álbum. Você pode retomar a leitura de onde parou.

<a name="percorrer-pastas"></a>
<a name="do-álbum-à-próxima-foto"></a>

## 🧭 Percorra o álbum Earth Atlas

Em **Álbuns personalizados → +**, adicione uma pasta sua ou uma pasta compartilhada por SMB em um NAS. Para reproduzir os percursos com as mesmas nove imagens da NASA, monte o álbum **Earth Atlas** seguindo a [estrutura das pastas e os créditos das imagens](docs/demo-album.md) (guia em chinês). No explorador, selecione **Nome → Crescente**.

| Percurso | Como fazer | O que aparece |
| --- | --- | --- |
| 🗂️ Inclua as subpastas | Na raiz de `Earth Atlas`, toque no ícone de fotos empilhadas ao lado de Voltar. Abra `03 Mountains` e toque no mesmo ícone para restringir o percurso. | A raiz mostra **nove fotos**. A partir de `03 Mountains`, aparecem **três**, uma do Himalaia e duas de `Glaciers`. |
| ↔️ Passe para uma pasta do mesmo nível | No percurso a partir da raiz, abra `02 Lake Baikal` e passe para a próxima foto. | Você sai de `01 Lakes` e chega a `02 Dunes`, onde está `03 Namib Dunes`. |
| ↘️ Passe para uma pasta em um nível abaixo | No percurso a partir de `03 Mountains`, abra `05 Himalayas` e passe para a próxima foto. | Abre-se `06 Malaspina Glacier` em `03 Mountains/Glaciers`, um nível abaixo. |

Ao abrir uma foto pela visualização por pastas, o visualizador segue as fotos daquela pasta. Para acompanhar o caminho durante a navegação, escolha um modelo que inclua o caminho em **Configurações → Leitura e navegação → Modelo de informações**. O caminho aparece ao pé da foto quando você oculta as ferramentas. Pressione e segure um álbum e selecione **Retomar visualização** para continuar de onde parou.

<details>
<summary>Ver a sequência histórica de Earth Atlas (interface em chinês)</summary>

- **Abrangência** · [Raiz por pastas](docs/media/atlas-folders.webp) · [Nove fotos a partir da raiz](docs/media/atlas-traverse.webp) · [Três fotos na pasta Mountains e suas subpastas](docs/media/atlas-subtree.webp).
- **Mesmo nível** · [Lago Baikal em 01 Lakes](docs/media/atlas-sibling-lake.webp) → [Dunas do Namibe em 02 Dunes](docs/media/atlas-sibling-dunes.webp).
- **Nível abaixo** · [Himalaia em 03 Mountains](docs/media/atlas-depth-mountains.webp) → [Geleira Malaspina em Glaciers](docs/media/atlas-depth-glacier.webp).

</details>

<a name="capturas-de-tela"></a>

## 📱 Capturas de tela em português

<p align="center">
  <a href="docs/media/l10n/pt/explorer.webp"><img src="docs/media/l10n/pt/explorer.webp" width="480" alt="PicBranch 2.9 reúne as nove fotos de Earth Atlas e mostra a pasta de origem em cada miniatura"></a>
</p>

<p align="center">
  <strong>Resultado do percurso</strong> · PicBranch 2.9 · <a href="docs/media/l10n/pt/explorer.webp">Ver a captura original (1440 × 3200)</a><br>
  Nove fotos reunidas a partir da raiz de Earth Atlas, cada uma com sua pasta de origem.
</p>

<p align="center">
  <a href="docs/media/l10n/pt/library.webp"><img src="docs/media/l10n/pt/library.webp" width="31%" alt="Seis álbuns de exemplo na aba Álbuns personalizados"></a>
  <a href="docs/media/l10n/pt/reader.webp"><img src="docs/media/l10n/pt/reader.webp" width="31%" alt="O visualizador mostra a geleira Malaspina com as ferramentas abertas"></a>
</p>

Capturas feitas em um Redmi K80 Pro com o tema claro. Abra qualquer imagem para vê-la na resolução original. [Configurações de navegação](docs/media/l10n/pt/settings.webp) · [Seleção do idioma do aplicativo](docs/media/l10n/pt/language.webp)

<a name="idioma-do-aplicativo"></a>

## 🌐 Idioma do aplicativo

No fim das **Configurações**, na seção **Idioma do aplicativo**, selecione **Sistema** ou escolha entre 简体中文, English, Español, Português, Français, 日本語 e Русский. A interface, os avisos e as mensagens de erro seguem essa escolha. A partir do Android 13, também é possível mudar o idioma nas configurações do aplicativo no sistema. [Seletor em português](docs/media/l10n/pt/language.webp)

<a name="browsing-settings"></a>

## 🎛️ Referência de navegação e configurações

### 🗂️ Explorador de arquivos e pesquisa

- **Navegação por pastas.** Dentro de uma subpasta, toque em um dos itens do caminho para ir direto à pasta correspondente. A visualização por pastas mostra todos os arquivos que o PicBranch pode acessar. Em um álbum personalizado, o ícone de fotos empilhadas reúne os conteúdos de mídia da pasta e das subpastas. Toque no ícone de pasta realçado para voltar aos arquivos do nível atual. Cada visualização guarda sua posição.
- **Fotos e vídeos.** Abra um vídeo em sua pasta e ajuste a velocidade entre 0,5× e 2×. Ative **Mostrar vídeos nos álbuns** para incluí-los ao percorrer subpastas. As miniaturas dos vídeos têm uma marca no canto superior direito.
- **Pesquisa.** As abas de álbuns procuram por nome e localização, o histórico por foto ou álbum, e as Configurações por controles, opções e valores. O explorador procura pelo nome do arquivo na pasta atual ou no percurso de mídia ativo. Se a consulta falhar, você pode tentar novamente com o mesmo texto. Ao fechar a pesquisa, a lista volta à posição anterior.
- **Ações nos resultados.** Altere o filtro ou a amostragem diretamente na pesquisa de Configurações. Controles com prévia, ordenação ou outras opções de edição abrem o painel correspondente e mantêm a busca. Para confirmar o intervalo da apresentação de slides, o separador de caminhos, o modelo personalizado ou os valores RGB, use **Aplicar** ou a tecla de confirmação do teclado.

### 🎛️ Miniaturas, listas e campos visíveis

- **Formatos separados.** Em **Configurações → Navegação**, o ícone de casa leva a **Álbuns do sistema / Álbuns personalizados**, e o ícone de pasta leva a **Explorador de arquivos de segundo nível**. Alterne a visualização na própria linha ou abra os detalhes de cada painel. Cada área guarda os próprios tamanhos de texto para o nome e para os detalhes, na grade e na lista.
- **Grade e densidade.** Escolha 2, 3 ou 4 colunas, proporções de 1:1, 3:4 ou 2:3 e várias opções de espaçamento. O espaçamento também ajusta as margens externas. O ajuste de 1 px deixa um pixel entre miniaturas e encosta as colunas externas nos limites da área segura. Na tela de álbuns, o espaçamento inicial é **Padrão**. No explorador, o padrão é três colunas com separação de 1 px. A densidade da lista tem um ajuste próprio.
- **Prévia.** A grade de exemplo acompanha as colunas, a proporção e o espaçamento. A prévia em lista acompanha a densidade. Por padrão, as miniaturas do explorador têm nomes em 13 sp e detalhes em 10 sp, com sombra sobre a imagem. Experimente colocar o texto abaixo da miniatura e veja o resultado na hora.
- **Ordem e linhas.** Selecione os campos que aparecem e arraste-os para mudar a ordem. O nome do arquivo e a extensão se movem juntos. Você também pode arrastar o nome do álbum. Na linha arrastável do nome, escolha uma, duas ou três linhas. Uma linha é o padrão. Nomes mais longos desaparecem gradualmente no fim da última linha visível.
- **Capas completas.** Ao mostrar a foto inteira, o espaço livre assume por padrão uma cor extraída da imagem. A opção de preenchimento escolhida fica salva. O preenchimento transparente deixa à mostra o fundo do tema ou uma imagem de fundo personalizada. Nas listas, uma capa quadrada aparece no início de cada linha.
- **Redefinição.** Restaure um painel para voltar aos valores padrão dele. Ao redefinir todo o aplicativo, os álbuns importados, os arquivos originais e o histórico de leitura são preservados.

### 📖 Leitura, imagem e aparência

- **Modo de leitura.** Passe uma foto de cada vez ou role continuamente na horizontal ou na vertical. Mostre a barra de progresso ou a faixa de miniaturas para ir a outra foto. O índice de fotos e o explorador rolam sob as barras flutuantes. Se uma imagem demorar para carregar, o visualizador mostra o andamento. Se o carregamento falhar, toque em **Tentar novamente** para abrir a mesma imagem.
- **Gestos e zoom.** As configurações de leitura ilustram as áreas de toque simples e duplo. Há uma grade com nove posições para ajustar o ponto inicial do zoom e amostras para as áreas transparentes nas configurações de renderização. As opções de transição de página, retorno aleatório, transparência, filtro e amostragem ficam em linhas de seleção. Em telas estreitas, deslize essas linhas na horizontal para ver todas as opções.
- **Imagem e orientação.** Os ajustes de imagem exibem uma amostra original ao lado do efeito aplicado. Ajuste as cores ou espelhe a imagem. Em **Orientação da tela**, escolha **Auto**, **Paisagem** ou **Retrato**.
- **Tema e tipografia.** Alterne entre **Sistema**, **Claro**, **Escuro** e **Preto**. Escolha a cor de destaque do sistema ou uma das sete cores fixas. Há quatro níveis de espaçamento da interface, três tamanhos de texto e uma linha para escolher ou importar fontes. Selecione o preenchimento personalizado para abrir o editor de cor.

### 🕘 Álbuns e histórico

- Os álbuns do sistema e os personalizados guardam a ordenação separadamente. Por padrão, as fotos mais recentes aparecem primeiro, de acordo com a data de captura. Se ela estiver ausente, usa-se a data de modificação. O visualizador segue a ordem escolhida.
- Nas listas, há densidade compacta, padrão e espaçosa. Por padrão, aparecem o nome e o número de itens de cada álbum. É possível incluir a localização, a data da foto mais recente, a data de modificação e o progresso. O campo de origem aparece na lista de álbuns personalizados e identifica pastas locais, compartilhamentos SMB e pontos de montagem WebDAV do DAVx⁵ importados pelo seletor de arquivos do Android.
- Na aba dos álbuns personalizados, há um botão para adicionar origens. Pressione e segure um álbum para alterar seu título, sua capa ou sua visibilidade. Quando termina de examinar uma pasta vazia, o aplicativo mostra um aviso.
- Em **Álbuns do sistema**, há um botão central para permitir acesso às fotos quando falta a permissão. No Android 14 e posterior, você pode autorizar apenas fotos selecionadas. Também é possível adicionar uma pasta independente ou um compartilhamento SMB.
- Consulte o histórico por foto ou por álbum para retomar a leitura. Você pode escolher um intervalo de datas para limpar registros. As datas usam anos com dois dígitos. É possível usar uma capa própria, a cor de destaque do sistema ou um fundo personalizado. As barras superior e inferior são animadas ao alternar as visualizações.

<details>
<summary>🗃️ Galeria de referência de versões anteriores (interface em chinês)</summary>

- **Álbuns** · [Do sistema](docs/media/system.webp) · [Personalizados](docs/media/home.webp) · [Ações do álbum](docs/media/album-menu.webp) · [Álbuns ocultos](docs/media/hidden.webp) · [Permissão para fotos](docs/media/system-album-permission.webp).
- **Listas e capas** · [Lista do sistema](docs/media/home-list-system.webp) · [Lista personalizada](docs/media/home-list-custom.webp) · [Campos e ordem](docs/media/home-list-fields.webp) · [Opções da tela de álbuns](docs/media/thumbnail-options-home.webp) · [Comparação de densidades](docs/media/display-density.webp) · [Preenchimento da capa](docs/media/home-fill-options.webp) · [Capa transparente](docs/media/home-transparent-fill.webp).
- **Explorador** · [Grade](docs/media/explorer.webp) · [Lista detalhada](docs/media/explorer-details.webp) · [Percurso de mídia](docs/media/explorer-media.webp) · [Miniaturas 2:3](docs/media/explorer-portrait.webp) · [Espaçamento](docs/media/thumbnail-spacing.webp) · [Campos e prévia](docs/media/explorer-field-order.webp) · [Exibição de arquivos](docs/media/explorer-settings.webp) · [Tamanhos de fonte](docs/media/explorer-font-presets.webp) · [Exemplo de texto](docs/media/explorer-text-preview.webp) · [Barra flutuante](docs/media/explorer-floating.webp) · [Reprodutor de vídeo](docs/media/video.webp).
- **Leitura** · [Vista das fotos](docs/media/gallery.webp) · [Tela inteira](docs/media/reader.webp) · [Índice flutuante](docs/media/gallery-floating.webp) · [Tentar de novo](docs/media/reader-retry.webp) · [Visualização vazia](docs/media/folder-empty.webp) · [Ajustes de leitura](docs/media/reader-settings.webp) · [Áreas de toque](docs/media/reader-tap-zones.webp) · [Campos editáveis](docs/media/reader-editors.webp).
- **Configurações e aparência** · [Configurações gerais](docs/media/settings.webp) · [Redefinição](docs/media/settings-reset.webp) · [Renderização](docs/media/render-settings.webp) · [Ajustes de imagem](docs/media/image-adjustments.webp) · [Tema e fundo](docs/media/settings-appearance.webp) · [Espaçamento e tipografia](docs/media/settings-interface-profiles.webp) · [Cor personalizada](docs/media/render-custom-color.webp) · [Barra sobre o fundo](docs/media/glass-wallpaper.webp) · [Janela sobre o fundo](docs/media/glass-dialog.webp).
- **Pesquisa** · [Álbuns](docs/media/search-system.webp) · [Histórico](docs/media/search-history.webp) · [Configurações](docs/media/search-settings.webp) · [Arquivos](docs/media/search-explorer.webp) · [Ajustes diretos nos resultados](docs/media/search-settings-render.webp).
- **Histórico e ordem** · [Por foto](docs/media/history.webp) · [Por álbum](docs/media/history-albums.webp) · [Limpar por período](docs/media/history-clear.webp) · [Intervalo personalizado](docs/media/history-date-picker.webp) · [Ordenar uma galeria](docs/media/sort.webp) · [Ordenar álbuns do sistema](docs/media/home-album-sort.webp) · [Ordenar álbuns personalizados](docs/media/home-custom-sort.webp).

</details>

<a name="instalação-e-verificação"></a>

## 📦 Instalação e verificação

Requer Android 8.0 ou posterior. Baixe o APK e o arquivo `.sha256` correspondente na mesma página. Confira a soma SHA-256 antes de instalar. A versão estável 2.10 mantém o certificado de assinatura para atualizar uma versão estável anterior. As versões de teste e estável podem coexistir e guardam configurações e histórico próprios. [Novidades 2.10 (chinês e inglês)](docs/release-2.10.md)

```powershell
Get-FileHash -Algorithm SHA256 .\PicBranch-2.10.apk
```

### 🛠️ Compilação a partir do código-fonte

Use JDK 17, Android SDK Platform 35 e Build Tools 35.0.0. Execute o comando abaixo no Linux ou no macOS.

```bash
./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug
```

No Windows, use este comando.

```powershell
.\build.ps1 -Tasks @('assembleDebug','assembleDebugAndroidTest','testDebugUnitTest','lintDebug')
```

## 🧪 Experimente a versão de desenvolvimento

Cada mudança enviada a `main` atualiza a versão de teste após a aprovação da compilação, dos testes unitários e do Lint. Use o identificador curto do commit no APK de teste para encontrar o registro da compilação. Uma tag de versão que começa com `v` publica uma versão estável. [CI do Android](https://github.com/HuaHua-Technophile/PicBranch/actions/workflows/android.yml?query=branch%3Amain)

## 🔗 Mais sobre o PicBranch

[Guia de uso (em chinês)](docs/usage.md) · [Álbum de exemplo e créditos da NASA (em chinês)](docs/demo-album.md) · [Projeto e verificação do explorador (em chinês)](docs/explorer-redesign.md) · [Auditoria e testes de dezembro (em chinês)](docs/audit-20261203.md) · [Arquitetura (em chinês)](docs/architecture.md) · [Guia de verificação (em chinês)](docs/verification.md) · [Relatar um problema](https://github.com/HuaHua-Technophile/PicBranch/issues)
