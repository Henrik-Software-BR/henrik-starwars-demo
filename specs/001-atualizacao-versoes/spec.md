# Spec: Atualização das versões do catálogo Gradle
Identificador: 001
Status: aprovada
Responsável: Henrik Software
Data: 2026-12-22

## Contexto
Este repositório é o template oficial para projetos Android nativos da Henrik Software. As versões de plugins e bibliotecas são centralizadas em `gradle/libs.versions.toml` e precisam ser verificadas e atualizadas.

## Histórias de usuário
- Como equipe de engenharia, quero manter atuais as versões declaradas no catálogo Gradle para que novos projetos partam de dependências e ferramentas atualizadas.

## Critérios de aceitação
### CA-01
Dado que uma versão esteja declarada em `gradle/libs.versions.toml`,
Quando ela for auditada,
Então sua versão mais recente elegível deve ser confirmada por fonte oficial do projeto mantenedor ou repositório de artefatos confiável e registrada na validação.

### CA-02
Dado que a auditoria encontre versões elegíveis mais recentes,
Quando o catálogo for atualizado,
Então as alterações devem limitar-se às versões existentes no catálogo e aos ajustes mínimos de build necessários para migrar ao Kotlin embutido do AGP 9, sem introduzir dependências ou alterar o comportamento da aplicação.

### CA-03
Dado que as versões do catálogo tenham sido atualizadas,
Quando a validação do projeto for executada,
Então `./gradlew lint test` deve concluir sem falhas.

## Regras de negócio
- RN-01: Preservar os aliases e coordenadas de bibliotecas/plugins existentes, exceto o alias `kotlin-android`, removido na migração autorizada para Kotlin embutido.
- RN-02: Registrar as fontes consultadas e as versões resultantes para que a atualização seja verificável.

## Exceções e erros esperados
- EX-01: Se a versão mais recente exigir alteração de SDK, JDK, arquitetura, coordenada ou código de runtime fora do escopo, interromper a atualização dessa dependência e registrar a incompatibilidade.

## Requisitos não funcionais
- A validação deve considerar os requisitos de stack definidos em `constitution.md` e as decisões de `architecture.md`.

## Fora de escopo
- Atualizar dependências declaradas fora de `gradle/libs.versions.toml`.
- Alterar código da aplicação, permissões, schema, migrações ou arquitetura.
- Adicionar dependências.

## Entidades conceituais
- Versão de catálogo: valor nomeado em `[versions]` e referenciado por uma biblioteca ou plugin.

## Perguntas abertas
- Nenhuma.

## Decisões e dúvidas resolvidas
- O escopo inicial abrange apenas as versões existentes em `gradle/libs.versions.toml`; a versão fixa `desugar_jdk_libs` no `app/build.gradle.kts` não está incluída.
- Considerar apenas releases estáveis; excluir alpha, beta, RC e snapshots.
- Preservar os requisitos atuais de SDK/JDK; não adotar versões que exijam alterá-los.
- O solicitante autorizou a migração mínima dos build scripts para Kotlin embutido do AGP 9, mantendo SDK 35 e JDK 17.