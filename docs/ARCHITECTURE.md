# Arquitetura do Our Little World

## Princípios

1. **Ateliê independente:** o editor de pixel art não depende do módulo de emulação.
2. **Documento em pixels:** a imagem é armazenada como uma matriz ARGB por camada, por quadro. Isso evita depender de uma imagem raster ampliada para editar pixels individualmente.
3. **Composição previsível:** as camadas visíveis são compostas de baixo para cima para renderização e exportação.
4. **Persistência local primeiro:** o trabalho não depende de login ou internet.
5. **Separação por responsabilidades:** modelos no domínio, persistência na camada de dados e interação no ViewModel/UI.

## Modelo de dados

- `PixelDocument`: largura, altura e lista de quadros.
- `PixelFrame`: lista ordenada de camadas e duração em milissegundos.
- `PixelLayer`: identificador, nome, visibilidade, opacidade e matriz de pixels.
- `PixelTool`: lápis, borracha, balde, conta-gotas e navegação.

## Fluxo de desenho

1. O Canvas converte a posição do toque em coordenadas de célula.
2. O ViewModel aplica o comando à camada selecionada.
3. Uma cópia do documento é publicada no estado Compose para redesenhar a tela.
4. No fim do traço, o documento é salvo em `filesDir/atelier_autosave.json`.
5. Exportação combina as camadas visíveis e escreve PNG pelo seletor de documentos Android.

## Histórico

O histórico inicial guarda snapshots do documento (até 60 estados). Para documentos grandes, uma evolução futura pode trocar snapshots por comandos/deltas por traço, reduzindo memória.

## Evolução

- Gerenciador de projetos com múltiplos arquivos e importação/exportação do formato nativo.
- Ferramentas vetoriais simples rasterizadas na grade.
- Reordenação e renomeação de camadas.
- Pré-visualização com cenários de RPG.
- Biblioteca e motores de emulação como módulos isolados.
- Área de memórias e personalização visual do casal.
