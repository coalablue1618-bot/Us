# Our Little World — Android

Aplicativo Android personalizado para criar pixel art e guardar lembranças do casal. O primeiro módulo é o **Ateliê**.

## Ateliê implementado no código-fonte

- Pranchetas 16×16, 32×32 e 64×64.
- Desenho por toque e traço contínuo.
- Lápis, borracha, balde de preenchimento e conta-gotas.
- Paleta azul-claro/lavanda e entrada de cor hexadecimal.
- Camadas: criar, selecionar, ocultar, excluir e ajustar opacidade.
- Desfazer/refazer.
- Quadros de animação, duplicação, reprodução e onion skin.
- Grade, zoom e movimentação da tela.
- Salvamento automático local.
- Exportação PNG do quadro atual e spritesheet horizontal.

## Instalar

Abra no celular: https://github.com/coalablue1618-bot/Us/releases/latest/download/OurLittleWorld.apk

Cada envio para a `main` gera um novo APK pela automação em `.github/workflows/android-apk.yml`.

## Build local (opcional)

Com Android Studio, JDK 17+ e Android SDK Platform 37 instalados, execute na raiz do projeto:

```powershell
.\gradlew.bat :app:assembleDebug
```

## Limites desta versão

As telas Início, Jogos, Nosso Mundo e Galeria ainda são estruturas iniciais. A integração com motores de emulação (GBA/DS/Game Boy) será feita depois. Este pacote é o código-fonte; não contém APK pré-compilado.
