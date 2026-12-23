# Tarefas: Atualização das versões do catálogo Gradle
## [T-01] Auditar e atualizar versões estáveis compatíveis
- Atende: CA-01, CA-02, CA-03, RN-01, RN-02
- Depende de: nenhuma
- Bloqueia: nenhuma
- Escopo: auditar todas as entradas de versão em `gradle/libs.versions.toml`; atualizar as versões estáveis mais recentes compatíveis com SDK/JDK; migrar o plugin Kotlin Android ao Kotlin embutido do AGP 9 com ajustes mínimos nos build scripts; preservar SDK/JDK, coordenadas e aliases não relacionados; registrar fontes, resultado e bloqueios em `verification.md`. Não faz: alterar código de runtime, versões fora do catálogo, SDK/JDK, coordenadas, ou adicionar/remover dependências.
- Concluído quando: cada entrada tem fonte e decisão registradas em `verification.md`; alterações elegíveis estão no catálogo; `./gradlew lint test` passa.
- Estimativa: | Responsável: Henrik Software