# Rádios

App Android simples de rádio feito em Kotlin + Jetpack Compose (Material 3).

## Funcionalidades

- Grade grande com 10 rádios fake (capas em gradiente) para facilitar a visualização
- Toque na capa toca; tocar de novo na mesma rádio desliga; tocar em outra troca de estação
- Cores dinâmicas Material You (Android 12+) com fallback para versões antigas
- Notificação na barra de status via Media3 (`MediaSessionService`), com controles play/pause
- Reprodução em segundo plano (foreground service `mediaPlayback`)
- Gradle em Kotlin DSL (`.kts`)

## Como funciona

As estações ainda são fake: cada uma toca um `silence.wav` embutido nos assets em loop
(`REPEAT_MODE_ONE`), então a notificação, o playback em segundo plano e a troca de
estações já funcionam de verdade. Para usar rádios reais, troque o `FAKE_STREAM_URI`
em `RadioViewModel` pela URL do stream de cada estação.

## Build

Abra o projeto no Android Studio (ou rode `gradle wrapper` para gerar o `./gradlew`) e depois:

```bash
gradle :app:assembleDebug
```
