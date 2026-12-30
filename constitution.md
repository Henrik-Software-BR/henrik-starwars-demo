# Constituição do Projeto — Henrik Software

## Identidade e escopo do produto
- O produto v1.0 é o SWAPI Explorer, um demo Android de portfólio sobre Star Wars; substitui a funcionalidade de notas do scaffold.
- Os recursos incluídos são Pessoas, Filmes e Planetas, com listas, detalhes, busca e favoritos locais.
- A SWAPI é a única fonte remota e somente leitura; não há autenticação nem escrita remota. Favoritos são gravações locais.
- A interface é pt-BR e nenhum texto de transporte, como `unknown` ou `n/a`, deve ser exibido cru.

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
- Commits: Conventional Commits + rastreabilidade: `feat(swapi): ... (T-04, CA-01)`

## Regras específicas do SWAPI Explorer
- Room é a fonte única de verdade observada pela UI; respostas remotas devem ser mapeadas e persistidas antes de serem emitidas como conteúdo.
- O cache é controlado por página, com TTL de 24 horas. Falha remota nunca apaga cache válido; conteúdo em cache após falha deve ser marcado como desatualizado e expor a última sincronização.
- A paginação usa páginas a partir de 1, tamanho fixo 10 e `next != null` para determinar se há próxima página; gravação de entidades e estado da página é atômica.
- Atualização remota deve preservar favoritos. Limpeza de cache não remove entidades favoritas.
- IDs locais incluem o tipo de recurso e o ID remoto; URLs de relacionamento são interpretadas por um utilitário único, sem parsing ad hoc.
- Mappers normalizam `unknown`/`n/a` para `null` e convertem valores numéricos textuais para tipos numéricos anuláveis; a UI apresenta ausências como “Não informado”.
- A integração de rede usa Retrofit, OkHttp e Kotlin Serialization, tolera campos desconhecidos e nulls previstos, declara barras finais nas rotas e converte falhas em resultados tipados.
- A base SWAPI deve ser configurável; nenhuma URL ou segredo fica hardcoded fora de `build.gradle.kts`/configuração de build. Não adicionar autenticação.
- Busca remota aplica debounce de 350 ms, exige ao menos 3 caracteres e limita a uma requisição em voo por vez.
- ViewModels expõem estado selado via `StateFlow`; eventos pontuais usam canal de eventos. Composables não acessam repositórios, DAOs, Retrofit ou lógica de negócio via `Context`.
- Cores dinâmicas ficam desativadas; componentes interativos e ícones têm rótulos acessíveis, elementos testáveis recebem `testTag`, e a UI suporta TalkBack e escala de fonte.
- O domínio permanece Kotlin puro e não importa Android, Hilt, Room, Retrofit ou Compose.

## Testes
- Cobertura mínima: 80% em domain e data
- Obrigatórios: unitário para use case e repository; Room in-memory para DAO;
  Compose UI Test para tela com estado; Robolectric quando precisar de Android
- Cobrir todos os critérios de aceite vigentes da spec; cenários base incluem primeira abertura, cache offline, falha sem cache, debounce, favoritos offline, refresh preservando favoritos e normalização de campos desconhecidos.
- Testes de rede devem cobrir sucesso, erros HTTP, falha de conexão/timeout e JSON malformado; mappers e parser de URL devem ter testes unitários.
- Bloqueia merge: teste falhando, CA sem teste, lint com erro, hardening com bloqueador aberto

## Segurança e dados
- Autenticação: [definir por app]
- Autorização: verificada no domínio, não só na UI
- Dados sensíveis: nunca em log, nunca em SharedPreferences comum, nunca em backup
- Retenção e expurgo: [definir por app]
- Conformidade: LGPD — base legal registrada para cada dado pessoal coletado
- Dados públicos da SWAPI não devem ser tratados como dados de conta do usuário; favoritos e metadados locais não podem ser registrados em logs.

## Restrições de arquitetura (nunca fazer)
- `domain` não importa Android, Hilt, Room, Retrofit nem Compose
- Composables não acessam repository, DAO, Retrofit ou Context de negócio
- Sem ViewModel com `Boolean` solto: estado é sealed interface
- Sem segredo, chave ou URL sensível no código
- Sem dependência ou migração de banco sem AD no `plan.md`
- Banco Room inicia com `exportSchema = true`, schemas versionados e migrations explícitas; é proibido usar `fallbackToDestructiveMigration()`.
- Sem editar `build/` ou artefato gerado

## Regra de clarificação
- Ambiguidades da spec que alterem comportamento, persistência, privacidade, contratos ou testes devem ser registradas como perguntas abertas e resolvidas antes de planejar ou implementar; não presumir comportamento.
- Requisitos aprovados são rastreados da spec para plano, tarefas e testes; cada tarefa implementável é executada isoladamente como uma T-nn.

## Definição de pronto
- [ ] Critérios de aceitação cobertos por teste automatizado
- [ ] `lint` + `test` verdes
- [ ] Revisão de código aprovada
- [ ] Spec, plan, tasks e verification atualizados
- [ ] Hardening com veredito limpo ou riscos aceitos com responsável e prazo
