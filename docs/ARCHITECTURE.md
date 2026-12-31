# Arquitetura

```
app do Spotify ──► SpotifyRemote (App Remote) ──► conexão + reprodução ─┐
LRCLIB ──► LrcLibClient ──► LyricsRepository (cache em disco) ──────────┼─► LyricsController ──► frames
SettingsRepository (ajuste de sincronia) ───────────────────────────────┘        │
                                                      ┌──────────────────────────┴───────────┐
                                        carro: LyricsScreen → LyricsSurface → LyricsPainter   celular: LyricsHomeScreen
```

| Pacote | Papel |
|---|---|
| `spotify/` | conexão, autorização e estado do Spotify, sem expor tipos do SDK |
| `lyrics/` | modelos, parser LRC, cliente LRCLIB e cache |
| `session/` | `LyricsController` e `LyricsFrames`: do estado + tempo para o que aparece na tela |
| `car/` | serviço do Android Auto, tela e desenho |
| `theme/` | temas (cores, fonte, brilho) e cenários, desenhados igual no carro e no celular |
| `ui/` | tela do celular (Compose, MVVM) |
| `update/` | auto-atualização da APK de teste |

## Decisões (e por quê)

| Decisão | Motivo |
|---|---|
| Car App Library com `NavigationTemplate` | único modelo que entrega a tela inteira para desenho; listas e painéis têm limite de linhas e de atualização |
| Nenhuma sessão de navegação iniciada | Maps e Waze continuam guiando |
| App de mídia (`MediaBrowserService`) descartado | rodaria sem a Play, mas disputaria a sessão de mídia com o Spotify e só mostraria listas |
| Letras do LRCLIB | a API pública do Spotify não fornece letras |
| Busca exata e depois por título limpo, com duração ±3 s | títulos do Spotify trazem "Remastered", "feat."; outra duração é outra gravação e sai de sincronia |
| Letra sem tempo não vai para o cache | uma versão sincronizada pode surgir depois |
| Espera até o início da próxima linha, sem polling | o Spotify só informa mudanças; a posição é extrapolada por relógio monotônico |
| Posição conferida com o Spotify a cada 5 s (`PlaybackSync`, tolerância de 150 ms) | um evento perdido deixaria a letra fora de sincronia até o fim da música; respostas repetidas são ignoradas |
| `frames` compartilhado (`WhileSubscribed`) | celular e carro mostram o mesmo com uma só busca; nada roda sem tela visível |
| Letra marcada com a música da busca | trocar de faixa nunca mostra a letra anterior |
| Falhas transitórias tentam de novo sozinhas | sem toque do motorista, e o sinal oscila na estrada |
| Cenário guardado como imagem, desenho só quando algo muda, mudanças em rajada viram uma imagem | quem desenha é o celular e o carro recebe vídeo: menos imagens aliviam centrais lentas |
| Temas e sincronia do carro na própria barra de botões, com a letra visível | efeito imediato, sem telas extras; botões persistentes a partir da API 5 do Car App |
| Ajuste de sincronia próprio do carro (padrão +0,2 s) | a imagem chega à tela do carro depois da do celular |
| Texto na área estável da tela | os botões aparecem e somem sem a letra pular |
| Fonte decorativa só nos títulos; letra sempre em fonte legível | leitura rápida; testes exigem contraste mínimo em cada tema |
| Temas desenhados em `Canvas`, parados e quase pretos | mesmo código nos dois ambientes, sem distrair nem iluminar o carro; um teste limita o brilho médio |
| Auto-atualização desligada se a Play instalou | trocar a origem da instalação tiraria o app do Android Auto |

## Garantias testadas

Parser LRC, busca e escolha da gravação, cache, avanço das linhas (relógio virtual), troca de faixa, nova tentativa sem
rede, manifesto de atualização, sessão do carro e desenho em vários formatos de tela (pixels reais via Robolectric).
