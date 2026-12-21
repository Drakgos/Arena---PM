# Quiz Arena — Cliente Android

Cliente nativo Android (Kotlin + Jetpack Compose) para o jogo de trivia multijogador **Quiz Arena**,
desenvolvido para a UC de Programação Mobile do TESP TPSI (IPT).

## Equipa

| Nome | Número de estudante |
|------|---------------------|
| Gonçalo Santos | 28495 |
| Henrique Figueiredo | 28494 |

## Como compilar e executar

1. Abrir a pasta do repositório no **Android Studio** (2026.2 ou mais recente; o projeto usa o AGP 9.4).
2. Deixar o Gradle sincronizar (o *wrapper* descarrega o Gradle 9.6.0 automaticamente).
3. Executar a configuração `app` num telemóvel ou emulador com Android 8.0 ou superior.

Pela linha de comandos:

```bash
./gradlew assembleDebug        # gera app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # testes unitários (motor do circuito e protocolo)
```

Emulador recomendado: Pixel 7 com a imagem *Android 15 (API 35) Google APIs x86_64*. Se o caminho do SDK ou da pasta
`.android` tiver acentos, o emulador não arranca o sistema (o adb fica "offline"); nesse caso definir
`ANDROID_USER_HOME=C:\android-home` e apontar o SDK através de uma junção sem acentos (ex.: `C:\android-sdk`).

> **Nota (Windows):** se o nome do utilizador tiver acentos (ex.: `C:\Users\Gonçalo`), o executor de testes
> do Gradle não arranca. Solução: colocar o projeto num caminho sem acentos (ex.: `C:\Projetos\Arena---PM`)
> e a cache do Gradle também, definindo a variável de ambiente de utilizador `GRADLE_USER_HOME=C:\gradle`.

Para jogar no emulador sem telemóvel, usar **Extended controls → Virtual sensors → Device Pose** para
inclinar o dispositivo virtual durante o Circuito de Energia.

## Capturas de ecrã

Tiradas no emulador (Pixel 7, Android 15), numa partida real contra o servidor oficial:

| Entrada | Criar sala | Lobby | Circuito de Energia | Resultado (circuito) |
|---|---|---|---|---|
| ![Ecrã de entrada com nome e código da sala](docs/capturas/01-entrada.png) | ![Criar sala de teste com escolha de nível](docs/capturas/02-criar-sala.png) | ![Lobby com código da sala e lista de jogadores](docs/capturas/03-lobby.png) | ![Ronda de Circuito de Energia com esfera e nós](docs/capturas/04-circuito.png) | ![Resultado de uma ronda de circuito](docs/capturas/05-resultado-circuito.png) |

| Escolha múltipla | Espera | Resultado da ronda | Pódio final | Erro |
|---|---|---|---|---|
| ![Pergunta de escolha múltipla com quatro opções](docs/capturas/06-escolha-multipla.png) | ![Resposta enviada, à espera dos outros jogadores](docs/capturas/07-espera.png) | ![Resultado da ronda com resposta certa e classificação](docs/capturas/08-resultado-ronda.png) | ![Pódio final](docs/capturas/09-podio.png) | ![Mensagem de erro Sala inexistente](docs/capturas/10-erro-sala-inexistente.png) |

## Funcionalidades implementadas

**Fluxo completo do jogador**
- **Ecrã de entrada:** nome/alcunha (guardado entre sessões), entrada por código de sala (5 caracteres,
  convertido para maiúsculas) ou criação de sala de teste a partir dos níveis publicados (`GET /api/levels`),
  com campo para o código de criação fornecido pelo docente.
- **Lobby:** código da sala em destaque (com botão para copiar), lista dinâmica de jogadores, botão
  **Começar Jogo** visível apenas para quem criou a sala na app (`POST /api/sessions/{code}/start`).
  Se a partida já estiver a decorrer, o jogador é informado e entra na ronda seguinte.
- **Ronda:** barra superior com "Ronda X de Y" e cronómetro decrescente sincronizado com `time_s`.
  - *Escolha múltipla:* cartões coloridos; ao tocar envia `answer` com o `options[].id` e bloqueia de imediato.
  - *Circuito de Energia:* arena em `Canvas` com nós numerados, meta, linha de sequência e anel de progresso
    do `hold_ms`; controlo por acelerómetro (no emulador há também setas, ver abaixo).
  - *Tipos desconhecidos:* mostra "Tipo não suportado nesta versão".
- **Espera:** "Resposta enviada — a aguardar pelos restantes jogadores…" com o contador `answer_count`.
- **Resultado da ronda:** certo/errado com a resposta correta (ou nós ativados no circuito), pontos ganhos
  e classificação intercalar.
- **Pódio final (`game_over`):** pódio dos três primeiros, tabela completa, posição do jogador e botão
  **Sair**, que fecha o WebSocket com o código 1000.

**Circuito de Energia**
- Coordenadas normalizadas `[0,1]` convertidas proporcionalmente para píxeis (arena quadrada, adapta-se
  a qualquer resolução e é confortável para o polegar).
- Nós capturados estritamente pela ordem de `energy_points`; cada nó exige permanência **contínua** de
  `hold_ms` (limitado a 200–5000 ms), e sair do raio reinicia a contagem. A meta exige o mesmo `hold_ms`.
- `progress` enviado a **12,5 Hz** (de 80 em 80 ms), com `x`/`y` normalizados e `active` ordenado.
- Ao concluir: `progress` com `done = true` e **um único** `circuit_result` com `completed = true`.
  Se o tempo acabar, a app pára e o servidor atribui os nós validados em `round_end`.
- Física local (aceleração, atrito, ressalto nas paredes), filtro passa-baixo no acelerómetro e botão
  **Calibrar** para definir a inclinação atual como neutra. As leituras do sensor nunca são enviadas.

**Setas no emulador (desvio consciente ao enunciado)**
- O enunciado proíbe setas ou outros controlos táteis de direção no circuito. A equipa não tem
  telemóvel Android e demonstra a app no emulador, onde inclinar com o rato (Extended controls →
  Virtual sensors) é pouco prático. Por isso o circuito mostra **quatro setas apenas quando a app
  corre no emulador** (deteção em `sensor/Emulator.kt`).
- As setas não substituem o acelerómetro: enquanto estão premidas somam uma inclinação fixa à do
  sensor, e a física, o `hold_ms` e o envio de `progress`/`circuit_result` são os mesmos.
- **Num telemóvel real as setas nunca aparecem** e o controlo é exclusivamente por acelerómetro.

**Robustez e segurança**
- JSON com `ignoreUnknownKeys = true` (e `explicitNulls = false`, `coerceInputValues = true`).
- Tipos de mensagem desconhecidos (ex.: `circuit_state`) e JSON inválido são ignorados.
- Eventos com `round_idx` diferente da ronda local são descartados.
- Mensagens `error` aparecem em Snackbar traduzidas para português, sem fechar o socket.
- Erros HTTP 4xx com mensagens claras ("Sala inexistente", "Sessão expirada", "Código de criação inválido",
  "Sala cheia"…) e sem retentativas automáticas; ecrã de erro com ação **Voltar ao início**.
- Todo o texto vindo da API é desenhado com `Text` do Compose (texto simples, sem interpretação de HTML).
- Keep-alive opcional com `ping` a cada 20 s; ecrã mantém-se ligado durante a partida.
- Confirmação antes de sair da sala (botão ✕ ou "voltar" do sistema).

## Arquitetura

```
app/src/main/java/pt/ipt/tpsi/quizarena/
├── Config.kt               URLs do servidor e constantes (cadência, limites)
├── MainActivity.kt         Navegação por estado (fase do jogo), Snackbar, diálogo de saída
├── data/
│   ├── Models.kt           DTOs kotlinx.serialization (HTTP e WebSocket)
│   ├── Protocol.kt         Parser do envelope {"t","d"} → ServerEvent e construção das mensagens enviadas
│   ├── ApiClient.kt        Pedidos HTTP com OkHttp em Dispatchers.IO, erros → ArenaException
│   ├── GameSocket.kt       WebSocket OkHttp exposto como Flow (callbackFlow); envia join ao abrir
│   └── ArenaException.kt   Mensagens de erro em português de Portugal
├── game/
│   ├── GameViewModel.kt    Máquina de estados (Entry → Lobby → Round → Waiting → RoundResult → GameOver)
│   ├── CircuitEngine.kt    Lógica pura do circuito (física, sequência, hold_ms) — testada em JVM
│   └── UiState.kt          Estados imutáveis expostos via StateFlow
├── sensor/TiltSensor.kt    Acelerómetro → inclinação no referencial do ecrã
└── ui/                     Ecrãs Compose (Material 3, tema escuro próprio)
```

- **MVVM com fluxo de dados unidirecional:** o `GameViewModel` expõe `StateFlow`s imutáveis e os ecrãs só
  chamam funções do ViewModel. O estado do circuito (60 Hz) está num `StateFlow` separado para não recompor
  o resto do ecrã.
- **Concorrência:** todo o I/O é feito fora da main thread. Os pedidos HTTP correm em `Dispatchers.IO`, o
  WebSocket nas threads do OkHttp, e a física e o envio de `progress` em `Dispatchers.Default`. Tudo com
  corrotinas e Flows.
- **O servidor é a autoridade:** a app nunca calcula pontuações, só mostra os valores de `circuit_score`,
  `round_end` e `game_over`.
- **Bibliotecas:** OkHttp 5 (HTTP + WebSocket), kotlinx.serialization, Kotlin Coroutines, Jetpack Compose
  (Material 3), Lifecycle ViewModel.

### Diferenças encontradas entre o enunciado e o servidor em produção

Foram detetadas ao testar contra `quiz-arena.pmonteiro.ovh` e a app trata ambos os formatos:

| Enunciado | Servidor real | Tratamento na app |
|-----------|---------------|-------------------|
| Níveis com `name` / `rounds_count` | `title` / `rounds` | Aceita os dois |
| Estado `active` | `running` | Aceita os dois |
| `GET /sessions/{code}` com `player_count` | Sem `player_count` | Usa o tamanho de `players` |
| `POST /sessions` responde 201 | Responde 200 | Aceita qualquer 2xx |
| Sala inexistente fecha o WS com 4004 | Handshake rejeitado (1006) | Confirma por HTTP e mostra "Sala inexistente" |
| Nomes únicos na sala | Aceita nomes repetidos | A app verifica antes de entrar |
| Circuito: `correct_option.id/text` a `null` | Strings vazias | Não são usados no circuito |
| `GET /results` | Devolveu erro 500 após o fim | Só é usado como recurso se a ligação cair |
| Inteiros (`time_s`, …) | Por vezes chegam como decimais (`60.0`) | Os números inteiros escritos como decimais são convertidos antes de descodificar |
| — | `round expired` para `progress` que chegam depois do prazo (latência) | Ignorado no circuito; a app deixa de enviar `progress` quando o tempo local acaba |

## minSdk

**minSdk 26 (Android 8.0 Oreo)**, `targetSdk`/`compileSdk` 37.

Justificação:
- Cobre praticamente todos os telemóveis Android em uso (mais de 95% dos dispositivos ativos), incluindo
  modelos antigos que os colegas possam trazer para a aula.
- O Jetpack Compose e as bibliotecas AndroidX atuais exigem minSdk 23 ou superior. Com 26 ganhamos
  ícones adaptativos nativos e APIs de sensores e de rede estáveis, sem *desugaring* nem código de
  compatibilidade.
- A equipa não tem dispositivo Android físico e testa em emulador, onde qualquer versão ≥ 26 está disponível.

## Permissões (AndroidManifest.xml)

| Declaração | Justificação |
|------------|--------------|
| `android.permission.INTERNET` | **Única permissão.** Necessária para os pedidos HTTP e o WebSocket com o servidor do jogo. É uma permissão "normal": é concedida na instalação, sem pedido ao utilizador. |
| `<uses-feature android:name="android.hardware.sensor.accelerometer" android:required="true"/>` | Não é uma permissão. Indica que a app precisa de acelerómetro para o Circuito de Energia (o acesso ao acelerómetro não requer permissão). |
| `android:networkSecurityConfig` | O servidor oficial só funciona sem TLS (`http://` / `ws://`). O tráfego em claro é permitido **apenas** para `quiz-arena.pmonteiro.ovh`; todos os outros domínios continuam a exigir HTTPS. |

A app **não** pede câmara, microfone, contactos, localização nem armazenamento. O nome do jogador e o
código de criação são guardados em `SharedPreferences` privadas da app, o que não exige permissões.
`allowBackup` está desativado.

## Testes

- `CircuitEngineTest`: `hold_ms` contínuo, reinício ao sair do raio, ordem dos nós, meta só depois de todos
  os nós, limites de `hold_ms`, esfera sempre dentro da arena.
- `ProtocolTest`: `round_start` real do servidor, inteiros em formato decimal, campos e tipos desconhecidos ignorados, parâmetros do circuito, `round_end` com nulos,
  formato exato das mensagens enviadas (`answer`, `progress` com coordenadas limitadas a `[0,1]`,
  `circuit_result`), níveis com `title`/`name`, sessão real sem `player_count`, `pong` sem `d`.
- **Teste no emulador:** partida completa no nível "Sensores" (dois circuitos e uma escolha múltipla) contra
  o servidor real, com um segundo jogador simulado. A inclinação foi simulada pela consola do emulador
  (`sensor set acceleration`). Foram verificados: criação de sala (incluindo o erro de código inválido),
  lobby, ativação sequencial dos nós por acelerómetro, pontuação do circuito, resposta, espera,
  resultado, pódio, botão Sair e o erro de sala inexistente.
- **Teste de integração manual:** um script simulou dois jogadores contra o servidor real num nível com
  duas rondas de circuito e uma de escolha múltipla. Validou a criação da sala, o lobby, o arranque,
  `progress`/`circuit_result` (200 pontos por circuito concluído), `answer`/`answer_ack`/`answer_count`, o
  erro `already answered`, `round_end` e `game_over`.

## Requisitos por concluir / limitações conhecidas

- A interface foi testada em **emulador**, mas não num dispositivo físico (a equipa não tem telemóvel Android).
  A afinação da sensibilidade da inclinação (`ACCEL`, `FRICTION_PER_STEP` em `CircuitEngine`) pode precisar
  de ajuste num telemóvel real.
- Não há reconexão automática se a rede cair a meio da partida: a app tenta obter os resultados finais
  e, se não conseguir, mostra o erro com a opção de voltar ao início.
- **Setas no emulador:** desvio ao requisito do controlo exclusivo por acelerómetro, limitado ao
  emulador (ver "Setas no emulador" acima). Num dispositivo físico o requisito é cumprido.

## Registo de utilização de IA

Ver a pasta [`historico-ia/`](historico-ia/).
