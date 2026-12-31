# Auravox Lyrics

Mostra na tela do Android Auto a letra sincronizada da música que está tocando no Spotify.

- Linha atual em destaque, com as próximas e a anterior esmaecidas, em telas de qualquer formato.
- Acompanha pausa, avanço, troca de música e velocidade em tempo real (Spotify App Remote).
- Letras do [LRCLIB](https://lrclib.net) (gratuito, sem chave), com cache para trechos sem sinal.
- Sem letra sincronizada, o texto acompanha o progresso da música.
- Botões de tocar/pausar e pular no carro. Maps ou Waze continuam guiando.
- No celular: conexão com o Spotify, prévia da letra e ajuste de sincronia (±3 s).

Detalhes técnicos: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

> A leitura é para os passageiros. Não leia a letra enquanto dirige.

## Configurar o Spotify (uma vez)

O app usa o mesmo Client ID do Auravox Live (sobrescrevível por `SPOTIFY_CLIENT_ID` em `local.properties` ou no
ambiente). No [painel do Spotify](https://developer.spotify.com/dashboard), nesse app, adicione:

| Campo | Valor |
|---|---|
| Redirect URI | `auravox-lyrics://spotify-callback` |
| Pacote de teste | `com.auravox.lyrics.debug` |
| Pacote da Play | `com.auravox.lyrics` |
| SHA-1 da APK de teste | `B2:B9:F1:B1:B7:E6:72:B0:17:11:C8:9E:B5:BE:61:AB:FC:65:C2:9B` |
| SHA-1 da versão da Play | Play Console → Integridade do app → chave de assinatura do app |

Depois, abra o app no celular e toque em **Autorizar**.

## Usar no carro

O Android Auto só abre apps de tela instalados pela Play Store. "Fontes desconhecidas" não vale para esse tipo de app.
Não é preciso publicar: a faixa de **teste interno** serve e não passa por revisão.

1. Crie o app `com.auravox.lyrics` no Play Console e cadastre os secrets abaixo.
2. Rode o workflow **Android CI/CD** (faixa `internal`, status `draft` no primeiro envio) ou crie uma tag `v*`.
   Se a Play recusar o primeiro envio pela API, baixe o AAB do workflow e envie pelo Console.
3. Instale pelo link de teste interno e abra **Auravox Lyrics** no menu do Android Auto.

O app usa a categoria de navegação, a única que libera a tela inteira para desenho. Isso serve para uso pessoal; a
revisão de uma publicação aberta provavelmente recusaria.

## Versão de teste (celular e simulador)

Baixe `auravox-lyrics-latest-debug.apk` na release **apk-latest**, gerada a cada push na `main`. Ela se atualiza
sozinha. Para ver a tela do carro no computador, use o
[Desktop Head Unit](https://developer.android.com/training/cars/testing/dhu).

## Compilar

Requisitos: JDK 21 e Android SDK 37.

```bash
./gradlew spotlessCheck testDebugUnitTest lintDebug :app:assembleDebug
```

Os testes gravam prévias das telas em `app/build/car-previews` e `app/build/phone-previews`.

## CI/CD (`.github/workflows/android.yml`)

| Evento | O que roda |
|---|---|
| Push / PR | formatação, testes, lint, APK debug |
| Push na `main` | publica APK + `latest.json` na release `apk-latest` |
| Tag `v*` / manual | AAB assinado e envio ao Google Play |

Secrets do release: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, `PLAY_SERVICE_ACCOUNT_JSON`.
Sem eles o job é pulado com aviso.
