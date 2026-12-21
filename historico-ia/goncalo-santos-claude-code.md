# Sessão Claude Code — Gonçalo Santos

- **Ferramenta:** Claude Code (aplicação de ambiente de trabalho), modelo Claude Opus 5.5
- **Data:** dezembro de 2026
- **Repositório:** branch `feature/cliente-android`

> Este ficheiro resume a sessão. A exportação integral da conversa deve ser acrescentada nesta pasta
> (por exemplo `goncalo-santos-claude-code-transcricao.md`).

## Prompts do aluno (texto original)

1. "conecta te ao github deste projeto"
2. *(anexou o PDF errado de outro exercício)* "iste e o projeto , consegues fazer ? se sim diz me quanto tempo de moras , pergunta me tudo o q precisas"
3. *(anexou `Enunciado de Projeto_v1.1.docx`)* "mandei te o ficheiro errado era este trabalho"
4. "Gonçalo Santos , Henrique Figueiredo , 2 nao tenho dispositivo android,3 como o trabalho e de grupo faz como achares melhor , 4 sim"
5. "se o problema do meu nome ter ç usa c"
6. "Sim, descarrega"
7. Pedidos seguintes (resumo; o texto exato está na transcrição completa): explicar como instalar no
   telemóvel e abrir o emulador; números de estudante (28495 e 28494); resolver o erro "AGP 9.5.3
   incompatível" e o emulador que não abria no Android Studio ("faz tudo tu n estou a conseguir");
   aplicar a revisão do PR #3; exportar a conversa; "quero meter as setinhas para testar no simulador";
   "quero que na versao para entregar tenha as setas pq n tenho android"; "como resolve a cena do
   emulador nao abrir".

## Perguntas feitas pela IA e respostas

| Pergunta | Resposta |
|----------|----------|
| Nomes e números da equipa | Gonçalo Santos, Henrique Figueiredo (números por indicar) |
| Dispositivo de teste / minSdk | Não há dispositivo Android → emulador; minSdk 26 escolhido pela IA |
| Commits no `main` ou num branch | "faz como achares melhor" → branch `feature/cliente-android` + pull request |
| Nome e pacote | "Quiz Arena", `pt.ipt.tpsi.quizarena` |

## O que a IA fez

1. Verificou a ligação do repositório local ao GitHub (`origin` → `Drakgos/Arena---PM`, `gh` autenticado).
2. Leu o enunciado e verificou o ambiente: Flutter, Android SDK 37, Android Studio/JBR, e que o servidor
   respondia (`GET /api/levels`).
3. Criou o projeto Gradle (AGP 9.5.3, Kotlin 2.4.20, Compose BOM 2026.09.00, OkHttp 5,
   kotlinx.serialization). Desceu a BOM do Compose porque a 2026.12 exigia o compileSdk 37.1, que não está
   instalado.
4. Implementou a camada de dados (modelos, protocolo, HTTP, WebSocket), a máquina de estados
   (`GameViewModel`), o motor do circuito (`CircuitEngine`), o acelerómetro e todos os ecrãs Compose.
5. Escreveu testes unitários (14, todos a passar).
6. Testou o protocolo contra o servidor real com um script Node.js que simulou dois jogadores. Encontrou
   diferenças face ao enunciado (`running` vs `active`, ausência de `player_count`, nomes repetidos
   aceites, sala inexistente com fecho 1006, `title`/`rounds` nos níveis) e corrigiu a app para as tratar.
   Em particular, a lista do lobby usava o nome como chave e iria falhar com nomes repetidos.
7. Escreveu o README (funcionalidades, arquitetura, minSdk, permissões, limitações) e este registo.

8. *(prompt 5: "se o problema do meu nome ter ç usa c")* Moveu o projeto para `C:\Projetos\Arena---PM` e a
   cache do Gradle para `C:\gradle` (`GRADLE_USER_HOME`). Os testes passaram a correr sem truques.
9. *(prompt 6: "Sim, descarrega")* Instalou a imagem Android 15 do emulador e criou um AVD Pixel 7. Para o
   emulador arrancar, também teve de usar caminhos sem acentos (`ANDROID_USER_HOME=C:\android-home` e a
   junção `C:\android-sdk`).
10. Jogou partidas completas no emulador contra o servidor real, com um bot Node.js como segundo jogador
    que também inclinava o emulador pela consola (`sensor set acceleration`). **Bug encontrado:** o servidor
    envia por vezes inteiros como decimais (`"time_s":60.0`), e a app descartava todos os `round_start`.
    Corrigido com a normalização dos números e testado. Também corrigiu: ícones da barra de estado
    invisíveis, o aviso "A ronda já terminou" no fim do circuito, e detalhes dos campos de texto.
11. Guardou as capturas de ecrã em `docs/capturas/` e atualizou o README.

12. O Android Studio instalado só aceitava o AGP até 9.4.0: baixou o plugin para 9.4.0 (compila e os
    testes passam). O Android Studio também lançava o emulador pelo SDK no caminho com "ç", e por isso
    o emulador não ligava; a configuração do SDK do Android Studio passou para `C:\android-sdk`.
    Repôs também no `main` o commit das correções do emulador, que tinha ficado de fora do merge do PR #1.

13. Aplicou a revisão estática do PR #3 (ordem do código em `GameSocket`, menos alocações em
    `Protocol.parse`, `round expired` silenciado só no fim do circuito, mais testes, texto alternativo
    nas capturas). 18 testes a passar.
14. Exportou a conversa completa para `historico-ia/` (removendo o e-mail e lembretes internos).
15. Avisou que o enunciado proíbe setas no circuito. A pedido do aluno (sem telemóvel Android para a
    demonstração), acrescentou setas que **só aparecem quando a app corre no emulador**
    (`sensor/Emulator.kt`) e somam uma inclinação à do acelerómetro; num telemóvel real não aparecem.
    O desvio ficou documentado no README.
16. O emulador continuava a não abrir pelo Android Studio, que seguia o atalho `C:\android-sdk` até à
    pasta com "ç". Moveu o SDK para `C:\Android\Sdk` (deixando atalhos nos caminhos antigos) e apontou
    para lá as definições do Android Studio, o `local.properties` e `ANDROID_HOME`. O emulador passou a
    abrir pelo Device Manager.
17. Confirmou com o servidor real que, num circuito, a ronda só termina quando o tempo acaba e não há
    `answer_count`; o aluno decidiu manter o ecrã de espera como está.

## Decisões tomadas pela IA (a rever pelo grupo)

- minSdk 26; orientação bloqueada em portrait; tema escuro próprio.
- `progress` a 12,5 Hz (80 ms).
- Ao esgotar o tempo no circuito, a app **não** envia `circuit_result` (o servidor atribui os nós validados).
- Calibração automática da inclinação no início de cada circuito, com botão para recalibrar.
- Verificação de nome repetido antes de entrar numa sala existente.
- O código de criação de salas **não** está no código-fonte: é escrito pelo utilizador e guardado
  localmente no dispositivo.
