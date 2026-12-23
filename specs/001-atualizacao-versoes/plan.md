# Plano Técnico: Atualização das versões do catálogo Gradle
Referência: spec.md (001)

## Arquitetura
Não há alteração arquitetural ou de comportamento em runtime. O trabalho atualiza valores existentes no Version Catalog e aplica apenas os ajustes de build necessários à migração autorizada para Kotlin embutido, preservando aliases e coordenadas de dependências, SDK 35 e JDK 17.

## Decisão de escopo
- A migração para Kotlin embutido do AGP 9 está autorizada; remover o plugin externo `org.jetbrains.kotlin.android` e ajustar opções de compilador somente se exigido pela API atual.
- Manter `compileSdk = 35`, `targetSdk = 35`, `minSdk = 24` e JDK 17.

## Modelo de dados (tabelas, campos, índices, migrações)
Não aplicável. Nenhuma tabela, schema ou migração será alterada.

## Contratos de API
Não aplicável.

## Autenticação e autorização
Não aplicável.

## Dependências externas (uso | comportamento em falha)
- Auditar cada valor de `[versions]` em `gradle/libs.versions.toml` com a página oficial de releases do mantenedor ou metadados confiáveis do repositório do artefato.
- Considerar apenas releases estáveis e a versão estável mais recente compatível com os requisitos atuais do projeto.
- Preservar versões que não possam ser atualizadas sem alterar SDK, JDK, coordenadas, arquitetura ou código fora do escopo; registrar a razão e a fonte.
- Não adicionar/remover dependências nem alterar coordenadas ou aliases de bibliotecas; remover apenas o alias/plugin `kotlin-android` requerido pela migração autorizada.

## Estratégia de testes (unitário | integração | aceitação | carga)
- Aceitação: revisar cada versão declarada contra fonte publicada e registrar a versão atual, a versão recomendada/aplicada, a fonte e qualquer bloqueio de compatibilidade.
- Build e lint: executar `./gradlew lint test` após a atualização; corrigir falhas causadas por alterações da tarefa sem ampliar o escopo acordado.
- Não criar teste de aplicação: a mudança é somente de metadados do Version Catalog, sem nova lógica.

## Riscos técnicos (R-nn | risco | impacto | probabilidade | mitigação)
- R-01 | Releases recentes podem exigir versões incompatíveis de AGP, Kotlin, SDK ou JDK | Build não compila | Média | Atualizar somente combinações compatíveis com o projeto e manter a versão anterior para dependências bloqueadas, registrando a evidência.
- R-02 | Plugins e bibliotecas correlacionados podem exigir versões alinhadas | Resolução ou compilação falha | Média | Verificar requisitos oficiais e validar com `./gradlew lint test`.
- R-03 | A migração para Kotlin embutido pode exigir ajustes nas opções de compilador | Falha de compilação | Média | Aplicar somente o DSL de compilador exigido e executar `./gradlew lint test`.

## Decisões de arquitetura (AD-nn | decisão | contexto | consequências)
- Nenhuma nova decisão de arquitetura. Os limites definidos em `constitution.md` e `architecture.md` permanecem vigentes.

## Alternativas descartadas
- Atualizar dependências fora do catálogo ou alterar SDK/JDK: fora do escopo aprovado.
- Usar versões de pré-lançamento: excluído pela decisão de clarificação.

## Rastreabilidade
| Item da spec | Onde é atendido no plano |
|---|---|
| CA-01 | Auditar cada versão com fonte e registrar resultados e bloqueios. |
| CA-02 | Alterar somente versões já existentes no catálogo, mantendo o restante do projeto. |
| CA-03 | Executar `./gradlew lint test` depois da alteração. |
| RN-01 | Preservar aliases e coordenadas. |
| RN-02 | Registrar as fontes consultadas e versões resultantes. |