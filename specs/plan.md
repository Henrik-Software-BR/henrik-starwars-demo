# Plano Técnico: SWAPI Explorer
Referência: `specs/spec.md` (v1.0; D-01..D-31; gate resolvido)

## Baseline observado antes da implementação

- **Existe no scaffold:** módulo único `:app`; Kotlin/Compose, Hilt, Room, Retrofit/Serialization, OkHttp, DataStore, coroutines e `AppResult`; minSdk 24, targetSdk 35 e JDK 17. O Room `AppDatabase` usa `henrik.db`, versão 1, `exportSchema = true`, com `NoteEntity`/`NoteDao`. O manifesto já declara `INTERNET` e exclui `henrik.db` dos backups. Há uma implementação de rede Notes com base URL placeholder, `REMOTE_ENABLED=false`, timeout de leitura de 30 s, e apenas `SaveNoteUseCaseTest.kt` no conjunto de testes JVM.
- **Divergências no scaffold original:** compileSdk 37 (a constituição e a spec exigem 35); namespace/applicationId e fontes em `software.henrik.template` (a estrutura da spec aponta para `software.henrik.starwarsdemo`); endpoints e rede SWAPI ainda não existiam; o domínio, dados e UI eram Notes; faltavam `ACCESS_NETWORK_STATE` e Navigation Compose. As mudanças foram executadas nas tarefas do plano; a identidade de instalação foi alinhada pela T-20/AD-21.
- **Dependências já declaradas:** Hilt, Room, Retrofit, conversor Kotlin Serialization, OkHttp, JSON Serialization, DataStore, Coroutines, JUnit 4, MockK, Turbine, coroutines-test, Robolectric e Compose UI Test.
- **Dependências ausentes solicitadas pela spec:** Navigation Compose, MockWebServer e JUnit 5 com suporte do Gradle para descoberta/execução. A inclusão delas exige as ADs deste plano. Não há evidência atual de testes SWAPI, dos testes planejados, cobertura de 80%, lint ou build.
- **Documentação/CI existente:** `README.md` ainda descreve o template de Notes e registra um bloqueio antigo; `.github/workflows/ci.yml` já roda lint, testes unitários, release build e testes instrumentados em emulador API 30. Não foram encontrados assets de screenshot.

## Arquitetura

Manter o módulo único `:app` e aplicar a arquitetura em camadas da constituição: `core` (resultado/dispatchers), `domain` (modelos Kotlin puros, interfaces e casos de uso com regra), `data` (Room, Retrofit/DTOs, mappers e repositórios), `presentation`/`ui` (ViewModels, `StateFlow` selado, Compose e navegação) e `di` (Hilt). O domínio não importa Android, Hilt, Room, Retrofit ou Compose; Composables não acessam DAO, repositório, Retrofit ou contexto de negócio.

Fluxo de leitura local-first: tela → ViewModel → caso de uso/interface de domínio → implementação do repositório. O repositório observa Room como fonte única de conteúdo. Se existir cache, entrega-o sem esperar a rede; com conectividade, atualiza quando `page_state` está ausente/expirado, ou sempre diante de pull-to-refresh explícito. Offline, nunca chama a SWAPI: retorna cache marcado desatualizado ou erro recuperável se não houver conteúdo. Resposta HTTP nunca é conteúdo direto da UI: mapear, persistir e então projetar/observar os dados do Room.

Para cada página normal, o repositório grava entidades e `page_state` na mesma transação; falha de rede não remove nem substitui cache. TTL de 24 h usa o `fetchedAt` de `page_state` para frescor de página e não expurga dados. Offline, mesmo cache dentro do TTL é apresentado como desatualizado conforme CA-19. Refresh bem-sucedido não toca em `favorite`.

Busca global começa a partir de qualquer campo de busca das abas Pessoas, Filmes ou Planetas; aguarda 350 ms após digitação, exige 3 caracteres e restaura a lista local normal ao limpar/encurtar o termo. A busca remota cobre as três categorias e é serializada globalmente (máximo de uma chamada em voo); offline não tenta rede. Cada resultado remoto é mapeado e upsertado na tabela canônica antes de poder ser apresentado. Resultado de busca não escreve `page_state`, não muda a associação `page` existente e pode criar entidade com `page = null`. Busca local consulta todas as entidades canônicas; sucesso remoto fornece os IDs retornados e a UI lê seus registros persistidos, enquanto categoria com falha usa correspondências locais disponíveis, marcadas desatualizadas e com falha indicada. A validade dessas entidades usa `fetchedAt` e TTL de 24 h. A busca não faz expurgo automático. A frescura de `page_state` permanece independente do `fetchedAt` alterado por upsert de busca.

Detalhe observa a entidade principal do Room, resolve IDs relacionais no cache e busca somente as relações ausentes, sob demanda. Persiste relação obtida antes de apresentar o nome; falha/offline de relação indica indisponibilidade sem transformar o detalhe principal em erro total. Favoritos são operações locais: `favorite` é a única fonte persistida, atualização é observável, gravação pendente ignora toques repetidos e a tela Favoritos é a quarta aba (Pessoas, Filmes, Planetas, Favoritos), agrupada por tipo e com `addedAt` decrescente em cada grupo.

Cada tela usa estado selado (`Loading`, `Content`, `Empty`, `Error`, estados específicos de offline/busca conforme necessário) em `StateFlow`; eventos pontuais usam Channel. Back stack e estado de navegação/scroll são preservados entre abas e recriação de processo. UI em pt-BR, strings em `strings.xml`, Material 3 sem cores dinâmicas, `contentDescription`, `testTag`, TalkBack e escala de fonte ampliada.

## Modelo de dados (tabelas, campos, índices, migrações)

**Banco final planejado:** `henrik.db`, Room versão 3, `exportSchema = true`, schemas exportados/versionados em `app/schemas/`. A v2 é uma etapa transitória que mantém `notes` enquanto o código existente ainda depende dela; a v3 é o schema SWAPI final. Converter listas de IDs para/desde CSV via TypeConverter; nenhum relacionamento é obtido por parsing ad hoc. IDs locais sempre incluem tipo (`people:1`, `films:1`, `planets:1`).

| Tabela | Chave/campos de domínio | Índices e semântica |
|---|---|---|
| `people` | PK `localId`; `remoteId`, `name`, `heightCm?`, `massKg?`, `birthYear?`, `gender?`, `homeworldId?`, `filmIds`, `page?`, `fetchedAt` | Índice em `name`. `page = null` para entidade obtida apenas por busca/relação; `fetchedAt` é frescor da entidade. |
| `films` | PK `localId`; `remoteId`, `title`, campos de filme do DTO (incluindo episódio, sinopse, diretor, produtor e data de lançamento), IDs de personagens/planetas, `page?`, `fetchedAt` | Índice em `title`; mesmas regras de `people.page`/`fetchedAt`. |
| `planets` | PK `localId`; `remoteId`, `name`, campos do planeta do DTO (incluindo períodos, diâmetro, clima, gravidade, terreno, água/população e IDs de residentes/filmes), `page?`, `fetchedAt` | Índice em `name`; mesmas regras de `people.page`/`fetchedAt`. |
| `favorite` | PK `localId`; `resourceType`, `addedAt` | Índice composto `(resourceType, addedAt)` para grupos e ordem mais recente. Fonte persistida única do favorito; não há cópia/flag nas entidades. IDs tipados evitam colisão; a resolução para tabelas distintas ocorre no DAO/repositório, sem FK polimórfica. |
| `page_state` | PK composta `(resourceType, page)`; `fetchedAt`, `hasNext` | Índice/PK cobre consulta da página. `page` inicia em 1; `hasNext` é derivado de `next != null`; tamanho fixo 10. Seu `fetchedAt` é independente do das entidades. |

Um DAO por recurso oferece observação da página, consulta por ID, upsert, busca local e operações transacionais necessárias; `FavoriteDao` expõe favoritos ordenados por tipo e `addedAt` descendente; `PageStateDao` lê/grava estado de página. Para resposta paginada, `upsertAll` e gravação do `page_state` (incluindo `hasNext`) são atômicos. Upsert de busca/relação preserva a associação `page` já existente, mantém `null` para entidade sem página e nunca cria/altera `page_state`. Nenhuma consulta da UI acessa DTO.

**Migrações explícitas:** `Migration(1, 2)` adiciona tabelas, índices e chaves SWAPI mantendo `notes`, para que o scaffold continue compilável enquanto seus consumidores ainda existirem. Após retirar as referências Notes em T-17, `Migration(2, 3)` remove explicitamente a tabela `notes` e deixa o schema SWAPI final. Versionar schemas v2 e v3 e testar ambas as migrações em sequência. Não usar `fallbackToDestructiveMigration()` nem apagar/recriar o banco como estratégia. A remoção aprovada de notas locais e o risco correspondente estão em AD-11/R-04. Migrações futuras são incrementais, acompanhadas por schema exportado e teste de migração.

## Contratos de API

Base primária `https://swapi.dev/api/`; fallback `https://swapi.info/api/`. Todas as chamadas são GET, sem autenticação ou escrita remota, JSON e rotas com barra final explícita. Os endpoints são:

| Método/rota | Request | Response e persistência |
|---|---|---|
| `GET /people/` | `page` (base 1), `search` opcional | Envelope `{count, next, previous, results}`; pessoas mapeadas. `hasNext = (next != null)`. |
| `GET /people/{id}/` | ID remoto | Pessoa; upsert canônico antes da exibição. |
| `GET /films/` | `page`, `search` opcional | Mesmo envelope; filmes mapeados. |
| `GET /films/{id}/` | ID remoto | Filme; upsert canônico antes da exibição. |
| `GET /planets/` | `page`, `search` opcional | Mesmo envelope; planetas mapeados. |
| `GET /planets/{id}/` | ID remoto | Planeta; upsert canônico antes da exibição. |

DTOs isolados em `data/remote/dto`; `@SerialName` para nomes da API; JSON tolera campos desconhecidos e nulls previstos. Mappers convertem `unknown`/`n/a` em `null`, strings numéricas em números anuláveis e URLs de relacionamento por um único parser testado (último segmento não vazio). UI converte ausência em “Não informado”. `next`/`previous` absolutos e nulos são aceitos; nunca derivar paginação de ordenação/tamanho de página remoto.

Um único `safeApiCall` converte sucesso, `HttpError(code)`, `NetworkError`/timeout e `SerializationError` em resultado tipado; falha inesperada usa `AppResult`/erro esperado conforme camada, sem crash. Fallback tenta `swapi.info` somente na mesma requisição após falha de conexão, timeout ou HTTP 5xx do primário; não após 4xx. Cada requisição nova começa novamente em `swapi.dev`. Sucesso no fallback segue o mesmo mapeamento e persistência; se ambos falham, conservar cache e propagar erro tipado. Timeout de conexão 15 s e leitura 20 s. Logging apenas debug, sem PII, tokens ou payload completo.

## Autenticação e autorização

Sem conta, token, autenticação ou autorização remota. A SWAPI é pública e somente leitura; dados de recurso são públicos. Favoritar/desfavoritar autoriza apenas alteração local na tabela `favorite`, nunca chamada de escrita remota. A decisão é aplicada no domínio/repositório e não apenas na UI. Exigir `INTERNET` (já existente) e, após AD-13, `ACCESS_NETWORK_STATE` para sinalizar conectividade sem tentativa de rede. Não adicionar prompt de runtime para a permissão de estado de rede. Banco permanece excluído de backup/transferência conforme configuração atual; não registrar buscas, favoritos ou payloads em log.

## Dependências externas (uso | comportamento em falha)

| Dependência | Estado/uso | Falha ou limite |
|---|---|---|
| Room, Hilt, Retrofit, OkHttp, Kotlin Serialization, Coroutines/Flow, DataStore | Já no catalog; banco/DI/rede/estado. DataStore só para preferências existentes necessárias, sem duplicar cache/favoritos. | Room permanece SSOT; resultados remotos falhos tipados e cache preservado. |
| Navigation Compose | Ausente; adicionar via Version Catalog (AD-14) para NavHost, rotas e back stack das quatro abas/detalhes. | Falha é bloqueada em build/test; não substituir por navegação ad hoc. |
| MockWebServer | Ausente; adicionar como dependência somente de teste (AD-14) para contratos, fallback, HTTP, timeout e JSON malformado. | Não requer endpoint real para testes; fechar servidor após cada caso. |
| JUnit 5 | Ausente; adicionar dependências e integração Gradle de testes JVM (AD-15); manter runner exigido por Compose UI Test/Robolectric onde necessário. | Build deve falhar claramente se engine não descobrir testes; não tratar ausência de execução como sucesso. |
| `ACCESS_NETWORK_STATE` | Permissão normal do Android ausente; AD-13 autoriza inclusão futura no manifesto. | Se conectividade não puder ser observada, não inferir que há rede nem enviar chamada por causa dessa falha; apresentar status conforme fonte disponível/erro tipado. |
| SWAPI hosts | Serviço externo, público, sem SLA sob controle do app; primário e fallback conforme D-01/D-11/D-12. | Aplicar fallback apenas às falhas transitórias definidas; cache e retry/erro segundo estado local. |

Base URL e hosts entram por configuração de build (`BuildConfig`), com barra final; substituir placeholder e configurar `REMOTE_ENABLED` para permitir a integração real conforme build. Nenhuma URL sensível/segredo em fonte Kotlin. Ver AD-16 para compileSdk e identidade de pacote do scaffold.

## Estratégia de testes (unitário | integração | aceitação | carga)

Todos os testes abaixo são **planejados**, não existentes nem executados nesta entrega. Para cada T-nn, escrever primeiro o teste derivado dos CA/RN cobertos, verificar que falha pelo comportamento ausente e só então implementar a fatia. Executar uma T-nn por vez. Testes automatizados nomeados em `specs/tasks.md` são contratos futuros, não evidência atual.

- **Domain/JVM:** JUnit 5, MockK, Turbine e coroutines-test para casos de uso, resultados tipados, debounce, mínimo de caracteres, seleção de estado e falhas parciais. Testar `UrlIdParser`, normalização e mappers com inputs válidos, null, `unknown`, `n/a`, strings numéricas inválidas e URLs com/sem barra final. Meta: cobertura mínima 80% em `domain` e `data` (RNF-09/constituição).
- **Room/data:** Room in-memory para cada DAO, índices/consultas, ordenação, page null, upsert preservando associação, `page_state` independente e atomicidade; testar `Migration(1,2)` a partir do schema v1 preservando `notes`, depois `Migration(2,3)` removendo-a e mantendo os dados SWAPI. Verificar que `fallbackToDestructiveMigration()` não é usado. Não depender de SWAPI real.
- **Rede/repositório:** MockWebServer para seis rotas, barra final/params, JSON tolerante, resposta inválida, 4xx sem fallback, 5xx/timeout/conexão com fallback, novo request iniciando no primário e serialização global. Fakes/relógio controlável e banco in-memory para TTL de 24 h, offline sem chamadas, refresh, cache e upsert da busca sem `page_state`.
- **ViewModel:** StateFlow/Channel via Turbine e dispatcher de teste para transições Loading/Content/Empty/Error/Offline, busca agrupada/parcial/total, retry, debounce/cancelamento e ignorar toque pendente.
- **UI/aceitação:** Compose UI Test para quatro abas na ordem, listas/detalhes/favoritos, agrupamento e falhas de busca, limpar termo/retry, relacionamentos parciais, acessibilidade e testTags. `createAndroidComposeRule`/Robolectric quando necessário; validar processo/rotação e scroll sem alegar instrumentação em dispositivo.
- **Qualidade:** depois de todos os CA cobertos, executar `./gradlew lint test`, conferir cobertura domain/data e `assembleDebug`; qualquer `connectedAndroidTest` só após verificar emulador/dispositivo. Bloqueios: CA sem teste, falha de lint/teste, cobertura insuficiente ou risco de hardening aberto. Nada disso foi executado para esta entrega documental.

## Entrega M5: CI, README e ADR

Atualizar o `README.md` para descrever o SWAPI Explorer, arquitetura, decisões, requisitos de ambiente e instruções reais de build/teste; remover conteúdo de Notes e o bloqueio antigo quando não for mais válido. Adicionar screenshots atuais do app em `docs/screenshots/` e referências funcionais no README. Criar `docs/adr/001-swapi-explorer.md` para registrar as decisões arquiteturais centrais e vinculá-lo no README. Ajustar o workflow existente `.github/workflows/ci.yml` somente se os comandos não cobrirem lint/test/build ou se a configuração deixar de corresponder ao projeto; manter o job de emulador se compatível com a spec, sem exigir dispositivo físico no CI e sem introduzir dependências/actions novas sem AD. A verificação documental confere links, comandos e correspondência entre README, ADR, tarefas e fluxo CI; CI e documentação ainda não foram atualizados nesta entrega.

## Entrega M6: atribuição institucional e finalidade demonstrativa

Registrar no `README.md`, em `specs/spec.md` e em `docs/adr/001-swapi-explorer.md` que o aplicativo foi desenvolvido pela Henrik Software (https://henrik.software), sob supervisão de Ivam Marques (ivam.marques@henrik.software), como demonstração de portfólio sem finalidade comercial e frontend Android para a API de terceiros SWAPI (https://swapi.dev). Incluir a mesma informação, em formato conciso, como comentário no `MainActivity.kt`. Identificar a SWAPI como fonte do serviço/dados que disponibiliza sem atribuir à Henrik Software a propriedade dos conteúdos de Star Wars, cujos direitos permanecem com os respectivos titulares. A validação é documental e manual conforme CA-22; não muda comportamento, dependências, permissões nem schema.

## Riscos técnicos (R-nn | risco | impacto | probabilidade | mitigação)

| ID | Risco | Impacto | Prob. | Mitigação/teste |
|---|---|---:|---:|---|
| R-01 | Primário e fallback indisponíveis ou API muda contrato | Alto | Média | Cache SSOT, erros tipados, DTO tolerante a campos novos; MockWebServer para falhas e JSON inválido; não assumir SLA. |
| R-02 | Rajada de busca/relacionamentos consome limite de 10.000 req/dia/IP | Médio | Média | Debounce 350 ms, mínimo 3 chars, exclusão mútua global (AD-17), relações sob demanda/cache-first; teste de no máximo uma chamada em voo. |
| R-03 | Upsert de busca altera associação de página ou mascara frescor da página | Alto | Média | Preservar `page`; busca não grava `page_state`; separar TTL de entidade (`fetchedAt`) e página (`page_state.fetchedAt`); testes DAO/repositório D-29. |
| R-04 | Migration v2→v3 elimina registros locais da tabela Notes | Médio | Média | Migration explícita e teste; decisão documentada por D-10/AD-11; revisar risco antes de executar a migração em instalação existente. A v1→v2 mantém `notes` durante a transição. Sem fallback destrutivo. |
| R-05 | Bibliotecas atuais não forem compatíveis com compileSdk 35 ou integração JUnit 5 | Médio | Média | Verificação de build/dependências na T-01/T-02; manter 35 conforme constituição/spec; se incompatibilidade real, parar e solicitar AD em vez de elevar SDK implicitamente. |
| R-06 | Resolver relações amplia latência e quantidade de chamadas | Médio | Média | Cache primeiro, carregar apenas no detalhe, serializar chamadas, manter principal disponível; testes de relação ausente/falha. |
| R-07 | Entidades sem expurgo crescem conforme buscas e uso | Baixo | Média | Índices de busca e DAO limitado às consultas necessárias; respeitar D-21/D-29 (sem expurgo automático); observar desempenho em teste de dados, sem introduzir política de retenção. |
| R-08 | Corrida entre atualização remota e favorito local | Alto | Baixa | `favorite` isolada, upserts sem coluna de favorito e transação local; testes de refresh preservando estado e toque pendente. |
| R-09 | Estado de UI/navegação se perde em recriação de processo ou em respostas canceladas | Médio | Média | `StateFlow`, saved state/back stack e cancelamento de coroutine; testes de ViewModel/UI e processo/rotação. |
| R-10 | README/CI ficam presos ao scaffold ou documentação diverge do comportamento entregue | Médio | Baixa | T-19 atualiza README, screenshots e ADR, revisa workflow existente e verifica links/comandos após os fluxos funcionais. |

## Decisões de arquitetura (AD-nn | decisão | contexto | consequências)

| ID | Decisão | Contexto e consequências |
|---|---|---|
| AD-11 | Migrar `henrik.db` Room v1→v2→v3 com migrations explícitas; v2 adiciona SWAPI mantendo `notes`, v3 remove `notes` após T-17 retirar seus consumidores; versionar ambos os schemas. | D-10 remove Notes do produto. Os registros Notes locais deixam de existir na v2→v3; documentar/testar esse efeito. A etapa v1→v2 mantém o app coerente durante a transição. Sem `fallbackToDestructiveMigration()`. |
| AD-12 | Adicionar `hasNext` a `page_state`, persistindo `next != null` junto a `resourceType`, `page` e `fetchedAt`. | A spec define que `next != null` determina a próxima página, mas a tabela enumerada não nomeia uma coluna de continuidade; guardar o booleano derivado permite consultar essa decisão no cache sem persistir URL absoluta. É uma escolha técnica de schema, não um requisito novo de produto. |
| AD-13 | Adicionar `android.permission.ACCESS_NETWORK_STATE` no manifesto antes de implementar o detector; usar API do Android sem biblioteca adicional. | D-24/RF-18 autorizam detecção. Permissão normal, sem prompt de runtime; registrar aqui antes de tocar manifesto. |
| AD-14 | Adicionar Navigation Compose, MockWebServer e dependências ao Version Catalog; MockWebServer somente em testes. | Não declaradas no baseline e requeridas por spec. Mudanças de dependências/versões só após registro desta AD; confirmar resolução no build. |
| AD-15 | Adicionar JUnit 5 e integração Gradle compatível com AGP para `test`; manter runners Android necessários a Robolectric/Compose UI Test. | Spec escolhe JUnit 5 para unitários, baseline declara JUnit 4. Adaptar/remover teste Notes de scaffold sem tratá-lo como cobertura SWAPI. |
| AD-16 | Alinhar `compileSdk` a 35 e migrar `namespace`/pacotes-fonte para `software.henrik.starwarsdemo`; inicialmente manter `applicationId = software.henrik.template` para preservar identidade de instalação do scaffold. | Constituição/spec determinam compileSdk/pacote de fonte; a decisão inicial preservava o ID do template. AD-21 substitui somente essa parte da decisão para alinhar identidade de instalação ao produto. |
| AD-17 | Centralizar chamadas SWAPI num gateway compartilhado com exclusão mútua; busca das categorias sequencial. | RNF-04 exige máximo de uma requisição em voo inclusive na busca. Evita concorrência entre abas, relações e refresh; pode aumentar latência de busca, que continua com resultados parciais após cada resposta/falha. |
| AD-18 | `BuildConfig` fornece URLs primária/fallback e flag remota efetiva; toda requisição nova inicia no primário; leitura 20 s/conexão 15 s. | Substitui placeholder e `REMOTE_ENABLED=false` do scaffold conforme D-01/D-12 e spec; URL não fica em fonte Kotlin. |
| AD-19 | Manter `compileSdk = 35` e alinhar o catálogo às versões compatíveis: Compose BOM `2025.10.01`, Activity Compose `1.10.1`, Lifecycle `2.10.0`, Core KTX `1.16.0`, Hilt Navigation Compose `1.3.0` e OkHttp `5.3.2`. | As versões locais mais novas trouxeram AARs que exigem API 36/37 e bloqueiam T-01. A linha Compose 1.13 introduz requisito 37.1; Activity 1.10.1 e Core KTX 1.16.0 aceitam API 35. Validar `checkDebugAarMetadata` de todas as configurações; não elevar o SDK nem alterar o baseline sem nova aprovação. |
| AD-20 | Manter Kotlin `2.5.0` e Hilt `2.61`; adicionar `kotlin-metadata-jvm` da mesma versão do Kotlin à configuração `ksp`. | Hilt 2.61 não lê o metadata 2.5.0 produzido pelo compilador. A dependência fica restrita ao processamento KSP e evita alterar compilador ou DI; verificar que o processamento termina antes de prosseguir com T-01. |
| AD-21 | Definir `applicationId = software.henrik.starwarsdemo`, alinhado a `namespace` e pacotes-fonte, substituindo a identidade do scaffold. | D-30 aprova o ID de produto. Android trata o ID novo como app distinto do `software.henrik.template`; não há transferência automática de dados nem atualização in-place da instalação antiga. Validar `BuildConfig.APPLICATION_ID` e o artefato debug. |

## Alternativas descartadas

- Mostrar DTO/rede diretamente na UI: viola Room como SSOT e impossibilita offline-first.
- Persistir favorito em cada entidade: cria duas fontes de verdade; `favorite` é exclusiva.
- Tratar busca como página normal ou atualizar `page_state`: contradiz D-29; busca não associa página nem muda frescor dela.
- Expurgar cache por idade: TTL mede frescor, não retenção (D-21/D-29); somente limpar dados do app remove cache/favoritos.
- Fallback em HTTP 4xx ou manter host fallback para a próxima chamada: contradiz D-11/D-12.
- Paralelizar os três endpoints da busca ou chamadas de relações: ultrapassa limite de uma requisição em voo (RNF-04).
- `fallbackToDestructiveMigration()`, recriar o banco sem migração, adicionar biblioteca de conectividade, ou elevar compileSdk para contornar incompatibilidade: proibido sem nova AD/aprovação.
- Paging 3, entidades de junção, imagens remotas, recursos além de People/Films/Planets e busca em nova aba: fora do escopo v1.0.

## Rastreabilidade

Referência: seções numeradas deste plano; testes indicados são futuros (seção “Estratégia de testes” e `specs/tasks.md`).

| Item da spec | Onde é atendido no plano |
|---|---|
| CA-01 | Arquitetura (carregamento inicial e persistência); Modelo de dados; testes Room/repositório/UI. |
| CA-02 | Arquitetura (cache expirado offline, stale e sem request); Contratos; testes repository/UI. |
| CA-03 | Arquitetura (erro sem cache e sem rede); testes connectivity/repository/UI. |
| CA-04 | Arquitetura (busca global, 350 ms, serialização); testes ViewModel/UI. |
| CA-05 | Arquitetura (favoritos offline); Modelo `favorite`; testes DAO/ViewModel/UI. |
| CA-06 | Arquitetura (refresh ignora TTL, favorite preservado); testes repository/UI. |
| CA-07 | Contratos (normalizador e mapper); testes unitários/Compose. |
| CA-08 | Arquitetura (categorias parciais e falha identificada); testes search/ViewModel/UI. |
| CA-09 | Arquitetura (mínimo 3, encerra busca e restaura lista); testes ViewModel/UI. |
| CA-10 | Arquitetura (estado sem resultado e ação limpar); testes search/UI. |
| CA-11 | Arquitetura (relação offline indisponível, detalhe preservado); testes de relação/UI. |
| CA-12 | Arquitetura (ignorar toque enquanto gravação pendente); testes favorite/ViewModel/UI. |
| CA-13 | Contratos de API (fallback condicional, host primário a cada chamada); MockWebServer. |
| CA-14 | Modelo de dados (TTL sem expurgo); Arquitetura; testes de TTL/Room offline. |
| CA-15 | Arquitetura (buscar e persistir relação antes de exibir); testes de relação/Room/UI. |
| CA-16 | Arquitetura (falha total com cache local desatualizado); testes search/UI. |
| CA-17 | Arquitetura (falha total sem cache = erro/retry); testes search/UI. |
| CA-18 | Modelo `favorite` (índice/ordenação `addedAt`); testes DAO/Compose. |
| CA-19 | Arquitetura (cache dentro do TTL, porém offline e sinalizado stale, sem request); testes connectivity/repository/UI. |
| CA-20 | Arquitetura (categoria falha usa cache local; outras preservam resultados); testes search/UI. |
| CA-21 | Arquitetura (busca local multirrecurso offline, agrupada, sem request); Modelo canônico; testes DAO/repository/UI. |
| RF-01..RF-06 | Arquitetura, Modelo e testes de listagem, navegação e detalhe. |
| RF-07..RF-08, RF-15..RF-17, RF-19 | Arquitetura/Contratos e testes de busca global, estados parciais/vazios/offline/erro. |
| RF-09..RF-10 | Arquitetura e testes de favoritos e refresh. |
| RF-11..RF-14, RF-18 | Arquitetura, Autorização e testes de erro, cache, processo e conectividade. |
| RN-01..RN-04 | Contratos (normalização, números, URL única, ID tipado) e testes de mapper/parser. |
| RN-05..RN-10 | Arquitetura, Modelo, Contratos e testes TTL, transação, favoritos e retenção. |
| RNF-01..RNF-03 | Arquitetura e Estratégia de testes/performance, chamadas fora da main thread. |
| RNF-04..RNF-07 | Arquitetura, Contratos, R-02/R-06 e testes serialização, acessibilidade e erros. |
| RNF-08..RNF-09 | Dependências, AD-18 e Estratégia de testes (configuração e gates futuros). |
| D-01..D-03, D-11..D-13 | Contratos de API e Arquitetura. |
| D-04..D-10, D-14..D-28 | Arquitetura, Modelo, Autorização e Alternativas. |
| D-29 | Arquitetura, Modelo de dados, R-03 e testes de isolamento `page_state`/`fetchedAt`. |
| M5 | Estratégia de testes e seção “Entrega M5”; T-19 atualiza CI, README, screenshots e ADR. |
| D-31 / CA-22 / M6 | Seção “Entrega M6”; T-21 atualiza README, spec, ADR e comentário de `MainActivity.kt`, com verificação documental manual. |
