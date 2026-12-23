# Constituição do Projeto — Henrik Software

## Stack obrigatória
- Linguagem: Kotlin 2.x (sem Java novo; interop só onde legado exigir)
- UI: Jetpack Compose + Material 3, single-activity
- minSdk 24 | compileSdk/targetSdk: 35 | JDK 17
- DI: Hilt | Dados: Room + DataStore | Rede: Retrofit/OkHttp + Kotlin Serialization
- Build: Gradle Version Catalog (`gradle/libs.versions.toml`)
- Assincronia: Coroutines/Flow, StateFlow na UI. LiveData proibido.

## Padrões de código
- Nomenclatura: classes PascalCase, funções camelCase, constantes SCREAMING_SNAKE
- Estrutura: pacotes por camada (core, domain, data, presentation, di, ui)
- Tratamento de erro: `AppResult<T>` para falha esperada; exceção só para inesperada
- Logs: Timber em debug, sem PII, sem token, sem payload completo
- Commits: Conventional Commits + rastreabilidade: `feat(notes): ... (T-04, CA-01)`

## Testes
- Cobertura mínima: 80% em domain e data
- Obrigatórios: unitário para use case e repository; Room in-memory para DAO;
  Compose UI Test para tela com estado; Robolectric quando precisar de Android
- Bloqueia merge: teste falhando, CA sem teste, lint com erro, hardening com bloqueador aberto

## Segurança e dados
- Autenticação: [definir por app]
- Autorização: verificada no domínio, não só na UI
- Dados sensíveis: nunca em log, nunca em SharedPreferences comum, nunca em backup
- Retenção e expurgo: [definir por app]
- Conformidade: LGPD — base legal registrada para cada dado pessoal coletado

## Restrições de arquitetura (nunca fazer)
- `domain` não importa Android, Hilt, Room, Retrofit nem Compose
- Composables não acessam repository, DAO, Retrofit ou Context de negócio
- Sem ViewModel com `Boolean` solto: estado é sealed interface
- Sem segredo, chave ou URL sensível no código
- Sem dependência ou migração de banco sem AD no `plan.md`
- Sem editar `build/` ou artefato gerado

## Definição de pronto
- [ ] Critérios de aceitação cobertos por teste automatizado
- [ ] `lint` + `test` verdes
- [ ] Revisão de código aprovada
- [ ] Spec, plan, tasks e verification atualizados
- [ ] Hardening com veredito limpo ou riscos aceitos com responsável e prazo
