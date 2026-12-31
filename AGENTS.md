# Guia de manutenção

Visão geral no [README](README.md), arquitetura em [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Regras do dono do projeto

- **Sem referências a ferramentas de IA** em código, comentários, commits ou PRs.
- Comentários de código **em inglês**, curtos e explicativos. Interface em pt-BR (`values-pt/`), `values/` em inglês.
- Código bem estruturado (MVVM, funções puras testáveis).
- CI/CD completo; secrets nunca no código; workflows pulam deploy com aviso quando falta secret.
- Respostas ao dono: em português, breves e diretas.

## Invariantes

- `LyricsFrames` é puro: tempo entra por parâmetro. Nada de polling no `LyricsController`;
  a conferência periódica com o Spotify fica no `SpotifyRemote` (`PlaybackSync`) e só altera o estado se houver desvio.
- `SpotifyRemote` só na thread principal; cada tela visível usa `retain`/`release`.
- O SDK do Spotify usa reflexão: manter as regras `-keep` dele em `app/proguard-rules.pro`. Mudança em dependência ou R8
  exige testar a build de release, pois a debug não passa pelo R8.
- Temas: fonte decorativa só em `titleFont`; nada de nomes, logos ou imagens de marcas (filmes, jogos).
- Nunca chamar `navigationStarted()`: interromperia o Maps ou o Waze.
- Não incluir letras reais em testes ou documentação (direitos autorais).
- Spotify: pacote + SHA-1 de cada chave de assinatura registrados no painel. A Play pode usar mais de uma chave:
  cadastrar todos os SHA-1 que o app mostra na tela de erro.

## Como validar antes de enviar

```bash
./gradlew spotlessApply spotlessCheck testDebugUnitTest lintDebug :app:assembleDebug :app:assembleRelease
```
