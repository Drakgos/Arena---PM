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

## Decisões tomadas pela IA (a rever pelo grupo)

- minSdk 26; orientação bloqueada em portrait; tema escuro próprio.
- `progress` a 12,5 Hz (80 ms).
- Ao esgotar o tempo no circuito, a app **não** envia `circuit_result` (o servidor atribui os nós validados).
- Calibração automática da inclinação no início de cada circuito, com botão para recalibrar.
- Verificação de nome repetido antes de entrar numa sala existente.
- O código de criação de salas **não** está no código-fonte: é escrito pelo utilizador e guardado
  localmente no dispositivo.
