# Verificação: README do template Android
Data: 2026-12-23  
Tarefa: T-01  
Critérios: CA-01, CA-02, CA-03 e CA-04

## Matriz de rastreabilidade

| CA | Descrição | Teste | Resultado | Evidência |
|---|---|---|---|---|
| CA-01 | README identifica o template e a tela de notas como exemplo. | Revisão manual do conteúdo. | Aprovado. | `README.md:1-10`; `app/src/main/java/software/henrik/template/presentation/notes/NotesScreen.kt:42-48` |
| CA-02 | Pré-requisitos e comandos correspondem à configuração existente. | Revisão manual das instruções e arquivos Gradle. | Aprovado com ressalva de compilação. | `README.md:12-31`; `app/build.gradle.kts:13-23`; `gradle/wrapper/gradle-wrapper.properties:3`; `gradle/libs.versions.toml:2-3` |
| CA-03 | Arquitetura e camadas documentadas sem contrariar as diretrizes. | Revisão manual contra a arquitetura e a constituição. | Aprovado. | `README.md:33-50`; `architecture.md:3-25`; `constitution.md:3-15` |
| CA-04 | Comandos apresentados sem alegar sucesso; falha conhecida identificada. | `./gradlew lint test` (execução anterior nesta sessão; não repetida para a alteração documental). | Aprovado com ressalva; comando falhou antes dos testes. | `README.md:24-31`; `app/src/main/java/software/henrik/template/TemplateApp.kt:11`; `specs/001-atualizacao-versoes/verification.md` |

## Validação com o solicitante (data, participantes, resultado)
- 2026-12-23, solicitante: confirmou que o README deve registrar explicitamente o bloqueio de compilação atual.

## Conformidade com a constituição
- [x] Padrões de código (alteração exclusivamente documental)
- [ ] Testes (`./gradlew lint test` não foi repetido; a execução anterior falhou em compilação)
- [x] Segurança e dados (sem alterações)
- [x] Restrições (sem alteração de código, build, dependências, permissões ou schema)

## Desvios
| ID | Desvio | Decisão (código ou spec) | Responsável | Status |
|---|---|---|---|---|
| B-01 | `./gradlew lint test` falha em `:app:compileDebugKotlin` pela referência `_root_ide_package_` em `TemplateApp.kt:11`. | Registrar a limitação no README; correção de código permanece fora da T-01. | Henrik Software | Aberto |

## Conclusão: aprovado com ressalvas