# Tarefas: SWAPI Explorer

Sequência por dependência. **Executar uma T-nn por vez.** Em cada tarefa, derivar e escrever primeiro os testes dos CA/RN listados, confirmar a falha pelo comportamento ausente e só depois implementar a fatia; executar os testes da tarefa antes de marcá-la concluída. Testes citados são futuros, não evidência executada nesta etapa de planejamento.

## [T-01] Alinhar baseline Android e identidade do pacote
- Atende: AD-16, AD-18; RNF-06, RNF-08, RNF-09.
- Depende de: nenhuma.
- Bloqueia: T-02..T-18.
- Escopo: ajustar compileSdk para 35; migrar namespace e fontes para `software.henrik.starwarsdemo`; preservar `applicationId` `software.henrik.template`; atualizar configuração `BuildConfig` para URLs SWAPI primária/fallback com barras finais e habilitar a integração real conforme AD-18. **Não faz:** mudar minSdk, targetSdk, applicationId ou incluir permissão/dependência fora das ADs.
- Concluído quando: teste de configuração/build a criar confirma SDK/identidade/URLs e `./gradlew assembleDebug` termina sem erro; verificar a instalação continua com o applicationId preservado. Registrar incompatibilidade de biblioteca com SDK 35 como bloqueio, sem elevar SDK implicitamente.
- Estimativa: 2–4 h | Responsável: dev.

## [T-02] Declarar dependências autorizadas e infraestrutura de testes
- Atende: AD-14, AD-15; RNF-09.
- Depende de: T-01.
- Bloqueia: T-03..T-18.
- Escopo: catalogar Navigation Compose, MockWebServer e JUnit 5, configurar execução/descoberta JUnit 5 e manter runners Android para Robolectric/Compose. Migrar o teste Notes existente para o runner adotado até a retirada explícita do scaffold em T-17. **Não faz:** adicionar biblioteca de conectividade, Paging 3 ou outras dependências.
- Concluído quando: criar primeiro `JUnit5DiscoveryTest` de smoke e teste de inicialização/dependências; executar `./gradlew test` e confirmar que os testes ativos aparecem no relatório, que MockWebServer fica apenas em test scope e que o build resolve Navigation Compose.
- Estimativa: 2–4 h | Responsável: dev.

## [T-03] Criar domínio SWAPI, normalizadores e parser de relações
- Atende: CA-07; RN-01..RN-04; AD-16.
- Depende de: T-02.
- Bloqueia: T-04, T-05, T-07..T-16.
- Escopo: modelos Kotlin puros para People/Films/Planets, ResourceType, relações e estados/resultados de domínio; `StringNormalizer`, conversão numérica e `UrlIdParser` único. **Não faz:** importar Android/Room/Retrofit/Compose nem construir telas.
- Concluído quando: escrever primeiro testes unitários `StringNormalizerTest`, `SwapiMapperTest` e `UrlIdParserTest`; depois implementar e executar casos `unknown`/`n/a`, número inválido/null, IDs iguais em tipos diferentes e URLs com/sem barra final; asserts verificam ausência exibida como modelo `null`.
- Estimativa: 3–5 h | Responsável: dev.

## [T-04] Implementar contrato Retrofit e fallback tipado
- Atende: CA-13; RF-11, RF-12; RNF-03, RNF-07; AD-17, AD-18.
- Depende de: T-02, T-03.
- Bloqueia: T-07, T-08, T-10, T-11.
- Escopo: seis endpoints GET com rotas terminadas em `/`, DTOs/envelope, JSON tolerante, `safeApiCall`, resultados tipados e fallback por requisição (conexão/timeout/5xx apenas); 15 s connect/20 s read; serialização global de requests. **Não faz:** autenticação, POST ou fallback em 4xx.
- Concluído quando: primeiro criar `SwapiApiContractTest` e `ApiFallbackTest` com MockWebServer; então implementar e executar sucesso de cada forma de endpoint, query `page`/`search`, barra final, unknown fields, JSON malformado, HTTP 4xx sem fallback, 5xx/timeout com fallback e próxima chamada começando no primário; teste de concorrência observa no máximo uma chamada ativa.
- Estimativa: 4–6 h | Responsável: dev.

## [T-05] Criar schema Room v2, DAOs e migration explícita
- Atende: CA-14, CA-18, CA-21; RN-04, RN-06, RN-08..RN-10; AD-11, AD-12.
- Depende de: T-02, T-03.
- Bloqueia: T-07..T-10.
- Escopo: entidades/tabelas people, films, planets, favorite, page_state; converters, índices, chaves compostas, DAOs e operações transacionais; v2 com `hasNext` derivado de `next != null`; `Migration(1,2)` adiciona o esquema SWAPI mantendo `notes` até a retirada dos consumidores; schema v2 exportado/versionado. **Não faz:** remover Notes, limpeza automática por TTL ou usar destructive fallback.
- Concluído quando: escrever primeiro `SwapiDaoTest` e `AppDatabaseMigrationTest` (base Room v1 com notes); então implementar e executar CRUD/índices, ordenação por tipo e `addedAt DESC`, página null, upsert preservando `page`, independência de `page_state.fetchedAt`, atomicidade das gravações e migração v1→v2 com dados Notes preservados; schema exportado confere com a entidade v2.
- Estimativa: 4–6 h | Responsável: dev.

## [T-06] Detectar conectividade e expor estado offline
- Atende: CA-02, CA-03, CA-19, CA-21; RF-08, RF-18; RNF-02; AD-13.
- Depende de: T-01, T-02.
- Bloqueia: T-07, T-08, T-10, T-11, T-13, T-16.
- Escopo: detector via Android ConnectivityManager e permissão `ACCESS_NETWORK_STATE` no manifesto, registrada previamente em AD-13; expor estado observável ao domínio/repositório sem dependência Android no domínio. **Não faz:** solicitar permissão de runtime nem iniciar request ao mudar conectividade.
- Concluído quando: primeiro criar `ConnectivityMonitorTest` (Robolectric/fake de conectividade) e testes de ViewModel para transição offline/online; então implementar e executar verificação do manifesto/permissão, sinal offline sem esperar request e comportamento seguro se detector indisponível.
- Estimativa: 2–4 h | Responsável: dev.

## [T-07] Implementar cache e repositório de páginas
- Atende: CA-01, CA-02, CA-03, CA-06, CA-14, CA-19; RF-02, RF-03, RF-10..RF-12; RN-05, RN-07..RN-09; AD-11, AD-12, AD-17.
- Depende de: T-03..T-06.
- Bloqueia: T-08, T-09, T-13.
- Escopo: ler página por Room, buscar se ausente/expirada e online, refresh explícito ignora TTL, offline nunca chama rede, retorno tipado quando cache ausente; persistir entidades + page_state atomicamente, página base 1/tamanho 10/next e preservar favoritos. **Não faz:** UI de lista nem expurgo automático.
- Concluído quando: primeiro criar testes de repositório `FirstPageCacheTest`, `OfflinePageTest`, `ExpiredPageTest` e `RefreshPreservesFavoriteTest` com Room in-memory, fake de rede e relógio controlável; depois implementar e executar estados com/sem cache, TTL, erro e refresh forçado; verificar zero requisições SWAPI offline, cache não apagado e favorito intacto.
- Estimativa: 4–6 h | Responsável: dev.

## [T-08] Buscar detalhe e resolver relações sob demanda
- Atende: CA-11, CA-15; RF-05, RF-06, RF-13; RN-03, RN-07; AD-17.
- Depende de: T-04..T-07.
- Bloqueia: T-14.
- Escopo: use cases/repositório de detalhe para os três recursos; resolver primeiro IDs no Room e buscar/persistir ausentes apenas ao abrir detalhe; relação indisponível não derruba detalhe principal. **Não faz:** resolução antecipada em listas ou request offline.
- Concluído quando: escrever primeiro `ResolveRelatedEntitiesTest` e `DetailRelationRepositoryTest`; então implementar e executar cache hit, relation ausente offline com zero request e estado indisponível, relation remota persistida antes da emissão e falha remota mantendo o detalhe principal.
- Estimativa: 3–5 h | Responsável: dev.

## [T-09] Implementar favoritos locais e proteção contra toque repetido
- Atende: CA-05, CA-12, CA-18; RF-04, RF-09; RN-06, RN-10; AD-11.
- Depende de: T-05, T-07.
- Bloqueia: T-15.
- Escopo: toggle local em `favorite`, estado observável e grupos por recurso ordenados por `addedAt DESC`; serializar ação pendente por item. **Não faz:** flag concorrente nas entidades, escrita remota ou remoção de favorite por refresh/cache.
- Concluído quando: primeiro criar `FavoriteDaoTest`, `ToggleFavoriteUseCaseTest` e `FavoriteViewModelTest`; depois implementar e executar persistência após recriação, ordem por grupo, refresh preservando estado e segundo toque pendente ignorado.
- Estimativa: 3–5 h | Responsável: dev.

## [T-10] Implementar busca canônica local e upsert remoto D-29
- Atende: CA-16, CA-20, CA-21; RF-08, RF-15, RF-19; RN-01, RN-04, RN-07, RN-09; D-29, AD-12, AD-17.
- Depende de: T-03..T-06.
- Bloqueia: T-11, T-16.
- Escopo: busca local em todas as tabelas canônicas; upsert remoto sem alterar `page`, sem criar/alterar `page_state`; entidade buscada apenas por search usa `page = null`; frescor por `fetchedAt`/24 h sem expurgo. **Não faz:** mudar associação de página por resultado remoto nem compartilhar frescor com page_state.
- Concluído quando: primeiro criar `SearchPersistenceTest`/`SearchLocalDaoTest`; então implementar e executar testes de todos os recursos, múltiplos hits offline, page null, preservação de page preexistente, alteração de `fetchedAt`, page_state inalterado e classificação de stale após 24 h.
- Estimativa: 3–5 h | Responsável: dev.

## [T-11] Orquestrar busca global, debounce e falhas por categoria
- Atende: CA-04, CA-08..CA-10, CA-16, CA-17, CA-20, CA-21; RF-07, RF-08, RF-15..RF-17, RF-19; RNF-04; AD-17.
- Depende de: T-04, T-06, T-10.
- Bloqueia: T-16.
- Escopo: caso de uso/ViewModel da busca global iniciada pelas três abas; debounce 350 ms, mínimo 3 chars, cancelamento/restauração lista, consultas remotas seriais, grupos/status categoria, cache local por falha e erro/retry quando total falha sem cache. **Não faz:** nova aba de busca nem ignorar resultado bem-sucedido de outras categorias.
- Concluído quando: primeiro criar testes Turbine/coroutines-test `GlobalSearchUseCaseTest` e `SearchViewModelTest`; depois implementar e executar relógio virtual 350 ms, 0/1/2 chars sem request, consulta aos três tipos, no máximo uma chamada ativa, nenhum resultado, falha parcial com/sem local, falha total com cache e sem cache/retry, e busca offline sem chamada.
- Estimativa: 4–6 h | Responsável: dev.

## [T-12] Criar shell de navegação e quatro abas
- Atende: RF-01, RF-14; D-04, D-05; AD-14, AD-16.
- Depende de: T-01, T-02.
- Bloqueia: T-13..T-16.
- Escopo: substituir raiz Notes por NavHost/NavigationBar e rotas tipadas, ordem Pessoas, Filmes, Planetas, Favoritos, grafo de detalhe e back stack preservado entre abas; estabelecer tema Material 3 claro/escuro sem cores dinâmicas e base de strings pt-BR. **Não faz:** telas de conteúdo ou rota extra para busca.
- Concluído quando: primeiro criar Compose UI test `MainNavigationTest`; depois implementar e executar asserts de quatro rótulos/ordem, navegação para cada aba, back stack ao alternar e restauração de destino/scroll em recriação suportada; verificar tema e strings sem texto hardcoded em Compose.
- Estimativa: 3–5 h | Responsável: dev.

## [T-13] Construir listas paginadas e estados de rede
- Atende: CA-01..CA-03, CA-06, CA-19; RF-01..RF-04, RF-10..RF-12, RF-18; RNF-01, RNF-02, RNF-05.
- Depende de: T-06, T-07, T-09, T-11, T-12.
- Bloqueia: T-16, T-17.
- Escopo: listas People/Films/Planets, scroll/paginação, busca global reutilizada, refresh, loading/content/empty/error/offline/stale, banner e timestamp; UI recebe somente modelos persistidos. **Não faz:** detalhes nem tela Favoritos.
- Concluído quando: primeiro criar Compose UI tests `PeopleListAcceptanceTest` para CA-01/02/03/06/19 e testes equivalentes de renderização de filmes/planetas; depois implementar e executar primeiro frame com cache, erro/retry sem cache, banner stale, refresh e paginação sem duplicação; verificar tags/descrições acessíveis.
- Estimativa: 4–6 h | Responsável: dev.

## [T-14] Construir detalhes e relações
- Atende: CA-07, CA-11, CA-15; RF-05, RF-06, RF-13; RN-01..RN-03, RNF-05.
- Depende de: T-03, T-08, T-12.
- Bloqueia: T-17.
- Escopo: telas de detalhe para pessoas, filmes e planetas com campos, relação, ausência “Não informado” e indicação de relação indisponível. **Não faz:** buscar relação em listas ou expor strings `unknown`/`n/a`.
- Concluído quando: primeiro criar `DetailAcceptanceTest` para normalização e CA-11/15; depois implementar e executar detalhe principal mantido offline, relação online persistida antes de aparecer, texto normalizado, estados de loading/error e acessibilidade.
- Estimativa: 4–6 h | Responsável: dev.

## [T-15] Construir tela Favoritos
- Atende: CA-05, CA-12, CA-18; RF-01, RF-09; RN-06, RN-10, RNF-05.
- Depende de: T-09, T-12.
- Bloqueia: T-17.
- Escopo: aba Favoritos com lista mista agrupada por recurso, ordem recente, empty/content/loading, acesso ao detalhe e controles acessíveis. **Não faz:** depender de rede nem inserir favorito em tabela de recurso.
- Concluído quando: primeiro criar `FavoritesAcceptanceTest`; depois implementar e executar favorite após reinício/offline, ordenação por grupo, empty e toque repetido pendente ignorado; validar conteúdo e descrição acessível.
- Estimativa: 3–5 h | Responsável: dev.

## [T-16] Integrar busca global na UI
- Atende: CA-04, CA-08..CA-10, CA-16, CA-17, CA-20, CA-21; RF-07, RF-08, RF-15..RF-19; RNF-04, RNF-05.
- Depende de: T-10..T-13.
- Bloqueia: T-17.
- Escopo: campo de busca acessível nas três listas, resultados agrupados, estado de cada categoria, offline, zero-resultados/limpar e erro/retry; chamadas e conteúdo coordenados pelos use cases/Room. **Não faz:** adicionar rota/aba de busca nem exibir DTO.
- Concluído quando: primeiro criar `GlobalSearchAcceptanceTest`; depois implementar e executar termos >=3 agrupados, partial success, cache local stale para categoria falha, total fail com/sem cache, offline multirrecurso sem request, nenhum resultado e ação limpar; observar `testTag`/TalkBack labels.
- Estimativa: 4–6 h | Responsável: dev.

## [T-17] Retirar scaffold Notes e concluir a migration do banco
- Atende: D-10, AD-11; RF-01..RF-02.
- Depende de: T-05, T-12..T-16.
- Bloqueia: T-18.
- Escopo: após confirmar que nenhuma tela SWAPI usa Notes, remover seus modelos, DAOs, repositórios, casos de uso, rede, UI e injeções; adicionar `Migration(2,3)` que remove explicitamente `notes` e preserva todas as tabelas SWAPI. Exportar/versionar schema v3. **Não faz:** apagar/recriar banco, remover dados SWAPI ou usar destructive fallback.
- Concluído quando: primeiro criar `NotesRemovalMigrationTest` com banco v2 contendo Notes e entidades SWAPI; então implementar v2→v3 e remover os consumidores Notes; executar migrações v1→v2→v3, verificar preservação SWAPI/remoção Notes, schema v3 e ausência de referências Notes em código ativo; `assembleDebug` passa.
- Estimativa: 3–5 h | Responsável: dev.

## [T-18] Validar recriação de processo, scroll e acessibilidade
- Atende: CA-01..CA-03, CA-05..CA-06, CA-14, CA-19; RF-14; RNF-01, RNF-02, RNF-05.
- Depende de: T-13..T-17.
- Bloqueia: T-19.
- Escopo: completar testes integrados dos fluxos de abertura, cache offline e favorito após recriação; validar rotação, restauração de navegação/scroll, TalkBack, escala de fonte, `contentDescription` e `testTag`. Corrigir apenas defeitos diretamente relacionados a esses cenários. **Não faz:** substituir testes por screenshots, alegar teste em dispositivo sem executá-lo ou rodar `connectedAndroidTest` sem verificar dispositivo/emulador.
- Concluído quando: primeiro criar `ProcessRestorationTest` e `CriticalFlowsAccessibilityTest` a partir dos CA/RF listados; depois implementar suporte necessário e executar esses testes, demonstrando estado/scroll restaurados, cache e favoritos disponíveis offline e controles acessíveis.
- Estimativa: 3–5 h | Responsável: dev.

## [T-19] Publicar README, ADR, screenshots e revisar CI
- Atende: M5; RNF-09; Definition of Done.
- Depende de: T-01..T-18.
- Bloqueia: nenhuma; depois das T-nn seguem os gates institucionais de lint/test, commit, hardening, verificação e PR.
- Escopo: substituir no `README.md` o conteúdo de Notes por descrição do SWAPI Explorer, arquitetura, decisões, requisitos e instruções de build/teste; criar `docs/adr/001-swapi-explorer.md`; adicionar screenshots atuais em `docs/screenshots/`; revisar `.github/workflows/ci.yml` e ajustar somente se necessário para refletir o projeto e os comandos aprovados. **Não faz:** adicionar dependências/actions sem AD nem declarar verificações não executadas.
- Concluído quando: README não contém instruções ou bloqueios obsoletos de Notes, screenshots e ADR têm links válidos e descrevem a implementação final, comandos documentados correspondem ao Gradle/CI e o YAML do workflow é válido; registrar qualquer execução real dos comandos apenas após os gates finais.
- Estimativa: 3–5 h | Responsável: dev.

## [T-20] Alinhar applicationId à identidade do produto
- Atende: D-30, AD-21.
- Depende de: T-19.
- Bloqueia: nenhuma.
- Escopo: alterar `applicationId` para `software.henrik.starwarsdemo`; atualizar primeiro `BuildConfigurationTest` e `JUnit5DiscoveryTest` para exigir o ID aprovado, depois implementar a configuração e alinhar README/ADR. Registrar que instalações com `software.henrik.template` são distintas e não têm migração automática de dados. **Não faz:** mudar `namespace`, pacotes-fonte, dados locais, migrações Room ou signing.
- Concluído quando: executar primeiro o teste atualizado e confirmar que falha com o ID antigo; depois implementar e executar os testes, `./gradlew lint test` e `./gradlew :app:assembleDebug`; `BuildConfig.APPLICATION_ID` e o APK debug identificam `software.henrik.starwarsdemo`, e nenhuma documentação ativa declara o ID antigo como identidade atual.
- Estimativa: 1–2 h | Responsável: dev.

## [T-21] Registrar atribuição institucional e finalidade demonstrativa
- Atende: D-31, CA-22; M6.
- Depende de: T-20.
- Bloqueia: nenhuma.
- Escopo: incluir no `README.md`, `specs/spec.md` e `docs/adr/001-swapi-explorer.md` a Henrik Software e seu site, a supervisão de Ivam Marques e seu e-mail, o propósito demonstrativo de frontend Android para a SWAPI e a ausência de finalidade comercial; adicionar comentário equivalente ao `MainActivity.kt`. Identificar a SWAPI como serviço/fonte de dados de terceiros e não atribuir à Henrik Software a titularidade dos conteúdos de Star Wars. **Não faz:** mudar comportamento, dependências, permissões, schema ou funcionalidades.
- Concluído quando: uma verificação manual baseada em CA-22 confirma todos os elementos nos quatro locais, URLs corretas (`https://henrik.software` e `https://swapi.dev`) e linguagem que não reivindica direitos de conteúdo; não requer teste automatizado por ser mudança documental/comentário sem comportamento.
- Estimativa: 1–2 h | Responsável: dev.
