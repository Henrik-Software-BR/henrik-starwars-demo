Especificação Técnica — SWAPI Explorer

_Aplicação Android nativa de portfólio | Versão 1.0 | 30/12/2026 | Stack: Android Nativo, Kotlin, Jetpack Compose, Hilt, Room_

# 1. Contexto e objetivo

A SWAPI Explorer é uma aplicação Android nativa que consome a Star Wars API (SWAPI) como backend único, sem backend próprio. O objetivo de negócio é demonstrar em portfólio a capacidade de construir um frontend profissional sobre uma API REST de terceiros: arquitetura em camadas, estado de UI explícito, persistência offline, injeção de dependência, testes e tratamento de erro. O critério de sucesso não é listar dados, é parecer código de produção. Toda decisão deste documento foi tomada para que um avaliador técnico encontre, em cinco minutos de leitura do repositório, evidências de maturidade: separação de camadas, cache como fonte única de verdade, testes com cobertura de casos de erro e um README que explica o porquê.

O aplicativo foi desenvolvido pela Henrik Software (https://henrik.software), sob supervisão do desenvolvedor Ivam Marques (ivam.marques@henrik.software), como demonstração de portfólio sem finalidade comercial. Seu objetivo é demonstrar a qualidade de um frontend Android integrado a uma API de terceiros, a SWAPI (https://swapi.dev). A SWAPI é a fonte do serviço e dos dados que disponibiliza; este projeto não reivindica a propriedade dos conteúdos de Star Wars, cujos direitos pertencem aos respectivos titulares.

# 2. Premissas e decisões do analista

| **ID**                     | **Decisão**                                                                                | **Justificativa**                                                                                                                                                                                                                                 |
| -------------------------- | ------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| D-01                       | `swapi.dev` como host primário e `swapi.info` como fallback automático configurado                                                | O host primário é usado primeiro; as condições e a política de retorno ao primário estão em D-11 e D-12.                                                                                                                                            |
| D-02                       | Escopo de recursos: People, Films e Planets                                                | Aprovado: cobre lista, detalhe, busca e relacionamentos com três entidades de complexidade crescente. Starships, Vehicles e Species ficam no roadmap e o código já nasce extensível para elas.                                                    |
| D-03                       | Offline-first com Room como fonte única de verdade (SSOT)                                  | É o principal diferencial de portfólio. A UI nunca observa a resposta HTTP, observa o banco.                                                                                                                                                      |
| D-04                       | Favoritos persistidos localmente                                                           | Aprovado: favoritos compõem a quarta aba principal, após Pessoas, Filmes e Planetas.                                                                                                                                                              |
| D-05                       | Escopo de entrega: 3 telas de lista, 3 de detalhe, 1 de favoritos, busca global            | Aprovado: manter o escopo completo de três recursos, sete telas e busca global.                                                                                                                                                                    |
| D-06                       | Sem imagens remotas                                                                        | A SWAPI não retorna URLs de imagem. Avatares gerados com iniciais e cor determinística por hash do nome, o que evita dependência de biblioteca de imagem e resolve o visual sem gambiarra.                                                        |
| D-07                       | Idioma pt-BR com todas as strings em strings.xml                                           | Textos hardcoded em Compose são um dos erros mais comuns em portfólio.                                                                                                                                                                            |
| D-08                       | minSdk 24, compileSdk/targetSdk 35, Kotlin 2.x com Compose Compiler plugin, KSP em vez de KAPT | Alinhado à constituição do projeto; KSP reduz tempo de build.                                                                                                                                                                                |
| D-09                       | Sem autenticação e sem escrita remota                                                      | A SWAPI é somente leitura. Toda escrita é local.                                                                                                                                                                                                  |
| D-10                       | Substituir a funcionalidade de notas do template pelo demo SWAPI                           | Aprovado: notas não fazem parte do escopo de produto desta versão.                                                                                                                                                                                |
| D-11                       | Acionar fallback após falha de conexão, timeout ou HTTP 5xx; não após HTTP 4xx              | Restringe a alternância a falhas transitórias do host primário.                                                                                                                                                                                  |
| D-12                       | Cada requisição começa em `swapi.dev`, mesmo após fallback bem-sucedido                    | O uso de `swapi.info` vale somente para a requisição que falhou no primário.                                                                                                                                                                       |
| D-13                       | Com conexão, pull-to-refresh sempre consulta a rede, mesmo com cache dentro do TTL         | O gesto explícito ignora o TTL; offline, aplica-se D-27 e usa-se somente o cache local.                                                                                                                                                          |
| D-14                       | Busca global acionada dos campos nas três abas e resultados agrupados por recurso         | A busca consulta Pessoas, Filmes e Planetas sem adicionar uma aba principal.                                                                                                                                                                       |
| D-15                       | Busca global exibe resultados parciais se algum recurso falhar                            | Categorias sem resposta são indicadas sem ocultar resultados das categorias bem-sucedidas.                                                                                                                                                         |
| D-16                       | Termo vazio ou com menos de três caracteres encerra a busca e restaura a lista local       | Nenhuma busca remota é iniciada abaixo do mínimo definido.                                                                                                                                                                                        |
| D-17                       | Buscar relações ausentes sob demanda ao abrir detalhes, nunca antecipadamente nas listas  | Reutiliza o cache antes de solicitar os recursos relacionados à API.                                                                                                                                                                              |
| D-18                       | Falha ao resolver relação mantém o detalhe principal e marca a relação indisponível       | Uma relação ausente não converte o detalhe carregado em erro total.                                                                                                                                                                               |
| D-19                       | A tabela `favorite` é a fonte de verdade do estado de favorito                             | O estado de favorito não é persistido também como fonte concorrente na entidade do recurso.                                                                                                                                                        |
| D-20                       | Ignorar toques repetidos no favorito enquanto a gravação local está pendente              | Evita alternância acidental causada por toque duplo durante a persistência.                                                                                                                                                                        |
| D-21                       | TTL define frescor, não retenção; manter cache até limpeza explícita dos dados do app      | Não há expurgo automático por idade.                                                                                                                                                                                                              |
| D-22                       | Manter favoritos até desfavoritar ou limpar os dados do app                                | Refresh e expurgo do cache não removem favoritos.                                                                                                                                                                                                 |
| D-23                       | Busca sem correspondências usa estado específico e ação para limpar o termo               | Diferencia ausência de resultados da lista vazia padrão.                                                                                                                                                                                         |
| D-24                       | Detectar conectividade com `android.permission.ACCESS_NETWORK_STATE` para sinalizar modo offline | A permissão foi autorizada; uma AD deve registrá-la no plano antes de qualquer alteração no manifesto.                                                                                                                                      |
| D-25                       | Se todos os endpoints da busca falharem, usar correspondências locais disponíveis          | Marcar o conteúdo como desatualizado e indicar falha das três categorias; sem resultados locais, exibir erro com retry.                                                                                                                          |
| D-26                       | Ordenar favoritos mais recentes primeiro dentro de cada grupo                              | Usar `addedAt` decrescente na aba Favoritos.                                                                                                                                                                                                      |
| D-27                       | Quando a conectividade indicar offline, não enviar requisições SWAPI                       | Usar somente o Room; conteúdo existente é marcado como desatualizado e conteúdo ausente produz erro com retry.                                                                                                                                     |
| D-28                       | Em falha parcial de busca, usar cache local para a categoria que falhou, se houver          | Resultados locais são marcados como desatualizados e a falha da categoria permanece indicada.                                                                                                                                                      |
| D-29                       | Persistir resultados remotos de busca nas entidades canônicas sem alterar páginas normais  | Não marcar `page_state`; buscas locais consultam todas as entidades no Room e usam `fetchedAt` com TTL de 24 horas para frescor.                                                                                                                  |
| D-30                       | Usar `software.henrik.starwarsdemo` como `applicationId`, igual ao namespace e aos pacotes-fonte | Substitui intencionalmente a identidade de instalação do scaffold. Uma instalação com o ID antigo é um app Android distinto; o sistema não transfere automaticamente seus dados.                                                                   |
| D-31                       | Identificar o app como demonstração não comercial de portfólio da Henrik Software, supervisionada por Ivam Marques, e declarar a SWAPI como fonte externa de dados | A atribuição identifica autoria e finalidade sem reivindicar titularidade dos conteúdos de Star Wars, que permanece com seus respectivos titulares. |

# 3. Escopo

## Dentro do escopo

Listagem paginada de pessoas, filmes e planetas; tela de detalhe com campos completos e relacionamentos resolvidos; busca por nome/título; favoritar e desfavoritar; funcionamento completo em modo avião com dados previamente carregados; pull-to-refresh; estados de carregando, vazio, erro e sucesso; tema claro/escuro com Material 3.

## Fora do escopo (v1.0)

Starships, Vehicles e Species; autenticação; qualquer escrita na API; comparação entre entidades; gráficos e estatísticas; widget de home screen; testes instrumentados em dispositivo físico no pipeline de CI (rodam localmente).

# 4. Atores e casos de uso

Ator único Visitante, que abre o app sem login.

- UC-01 Consultar a lista de personagens, filmes ou planetas.
- UC-02 Buscar globalmente por nome ou título em Pessoas, Filmes e Planetas.
- UC-03 Abrir o detalhe de um item e ver seus relacionamentos (ex.: filmes em que um personagem aparece, residentes de um planeta).
- UC-04 Favoritar um item e consultá-lo depois na aba Favoritos, mesmo offline.
- UC-05 Atualizar os dados manualmente puxando a lista para baixo.
- UC-06 Continuar usando o app sem conexão, com os dados em cache e um aviso de que os dados podem estar desatualizados.

# 5. Requisitos funcionais

| **ID** | **Requisito**                                                                                                                                                    | **Prioridade** |
| ------ | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------- |
| RF-01  | O app exibe quatro abas na navegação principal: Pessoas, Filmes, Planetas e Favoritos                                                                            | Must           |
| RF-02  | Cada aba de recurso (Pessoas, Filmes ou Planetas) carrega a primeira página ao ser aberta pela primeira vez e persiste o resultado no Room                         | Must           |
| RF-03  | A lista carrega a próxima página ao chegar ao fim do scroll, sem duplicar itens                                                                                  | Must           |
| RF-04  | Cada item da lista mostra nome/título, um subtítulo informativo (ex.: ano de nascimento e gênero para pessoas; diretor e ano para filmes) e um ícone de favorito | Must           |
| RF-05  | Tocar em um item abre a tela de detalhe com todos os campos do recurso                                                                                           | Must           |
| RF-06  | O detalhe resolve relações pelo cache e busca sob demanda as entidades ausentes; falhas de relações não ocultam o detalhe principal, mas indicam indisponibilidade | Must           |
| RF-07  | Os campos de busca nas três abas consultam Pessoas, Filmes e Planetas via parâmetro search, com debounce de 350 ms e mínimo de 3 caracteres; resultados agrupados | Must           |
| RF-08  | Sem conexão, a busca opera sobre registros presentes no Room para os três recursos, sinaliza modo offline e não envia requisições SWAPI                           | Must           |
| RF-09  | Favoritar/desfavoritar atualiza a aba Favoritos imediatamente; toques repetidos durante gravação local pendente são ignorados                                      | Must           |
| RF-10  | Com conexão, pull-to-refresh consulta a rede para a página atual mesmo dentro do TTL; offline, mantém cache e não envia requisição                               | Should         |
| RF-11  | O app exibe mensagem de erro com ação "Tentar novamente" quando a rede falha e não há cache                                                                      | Must           |
| RF-12  | Quando há cache e a rede falha, o app exibe os dados do cache com um banner de "dados desatualizados" e a data da última sincronização                           | Must           |
| RF-13  | Ao abrir o detalhe de um filme, resolve personagens e planetas associados pelo cache ou sob demanda; falhas deixam o detalhe principal disponível                 | Should         |
| RF-14  | O app suporta rotação de tela e recriação de processo sem perder o estado de navegação e o scroll                                                                | Must           |
| RF-15  | Se uma categoria falhar na busca global, exibe resultados remotos das demais e correspondências locais desatualizadas da categoria, se houver, identificando a falha | Must           |
| RF-16  | Ao limpar a busca ou reduzir o termo para menos de 3 caracteres, restaura a lista local normal sem iniciar busca remota                                           | Must           |
| RF-17  | Busca global sem correspondências exibe estado específico e ação para limpar o termo                                                                             | Must           |
| RF-18  | Detecta conectividade com `android.permission.ACCESS_NETWORK_STATE` e sinaliza modo offline mesmo quando o conteúdo vem do Room                                | Must           |
| RF-19  | Se todos os endpoints da busca falharem, exibe correspondências locais desatualizadas e informa as falhas; sem correspondências locais, exibe erro com retry       | Must           |

# 6. Regras de negócio

1. RN-01 Todo campo textual da SWAPI pode chegar como "unknown" ou "n/a". Ambos devem ser normalizados para null na camada de mapeamento e exibidos como "Não informado" na UI, nunca como o texto cru em inglês.
2. RN-02 Os campos numéricos da SWAPI vêm como string ("10465", "1.5"). A conversão para número é responsabilidade do mapper, com fallback para null em caso de falha. O modelo de domínio não trafega string numérica.
3. RN-03 Os relacionamentos chegam como URLs absolutas (<https://swapi.dev/api/people/1/>). O identificador é extraído do último segmento não vazio da URL por um utilitário único e testado. Nenhum ponto do código faz split("/") ad hoc.
4. RN-04 O identificador local de qualquer entidade é composto por resourceType + id numérico (ex.: people:1), porque os ids se repetem entre recursos.
5. RN-05 O TTL do cache é de 24 horas por página e controla frescor, não retenção. Dentro do TTL, a leitura é local; somente pull-to-refresh explícito consulta a rede, sempre ignorando o TTL. Página ausente ou expirada também aciona rede quando há conexão.
6. RN-06 Uma entidade referenciada na tabela `favorite` nunca é removida do Room por limpeza de cache.
7. RN-07 Falha de rede não apaga dados existentes. Apenas atualizações bem-sucedidas sobrescrevem.
8. RN-08 A paginação usa page (base 1) e o tamanho da página é fixo em 10, definido pela API. O app deriva se há próxima página de next != null.
9. RN-09 Dados de cache não são removidos automaticamente por idade; permanecem até limpeza explícita dos dados do app.
10. RN-10 Favoritos persistem até serem desfavoritados ou os dados do app serem limpos; refresh e limpeza de cache não os removem.

# 7. Requisitos não funcionais

| **ID** | **Requisito**                                                                                                                                           |
| ------ | ------------------------------------------------------------------------------------------------------------------------------------------------------- |
| RNF-01 | A primeira renderização com cache disponível deve ocorrer em menos de 300 ms                                                                            |
| RNF-02 | O app funciona integralmente em modo avião com cache; não envia requisições SWAPI e sinaliza a conectividade                                                     |
| RNF-03 | Nenhuma chamada de rede é feita na thread principal                                                                                                     |
| RNF-04 | Rate limit documentado é de 10.000 requisições por dia por IP. O app limita a uma requisição em voo por vez, inclusive na busca global, e aplica debounce |
| RNF-05 | Toda função de UI deve ser acessível: contentDescription em ícones, testTag nos elementos testáveis, suporte a TalkBack e a tamanhos de fonte ampliados |
| RNF-06 | O app deve respeitar minSdk 24 sem uso de APIs de compatibilidade depreciadas                                                                           |
| RNF-07 | Não deve haver exceção não tratada. Falhas de rede, JSON malformado e banco vazio devem produzir estado de erro, não crash                              |
| RNF-08 | Nenhuma chave, URL de ambiente ou segredo hardcoded fora de build.gradle.kts                                                                            |
| RNF-09 | O build deve rodar com ./gradlew assembleDebug e ./gradlew test sem avisos de lint bloqueantes                                                          |

# 8. Contrato de integração com a SWAPI

Fatos verificados em fontes públicas nesta data. Base URL: <https://swapi.dev/api/> ; Autenticação: nenhuma, API pública, somente GET; Formato: JSON.

| **Método** | **Caminho**    | **Parâmetros** | **Retorno**                 |
| ---------- | -------------- | -------------- | --------------------------- |
| GET        | /people/       | page, search   | Página paginada de pessoas  |
| GET        | /people/{id}/  | nenhum         | Pessoa única                |
| GET        | /films/        | page, search   | Página paginada de filmes   |
| GET        | /films/{id}/   | nenhum         | Filme único                 |
| GET        | /planets/      | page, search   | Página paginada de planetas |
| GET        | /planets/{id}/ | nenhum         | Planeta único               |

Envelope de paginação:

```
{
  "count": 82,
  "next": "https://swapi.dev/api/people/?page=2",
  "previous": null,
  "results": []
}
```

## Pontos de atenção do contrato

O caminho exige barra final. Requisição sem a barra pode responder 301 e virar erro de parsing silencioso no Retrofit. A base URL e cada anotação de endpoint devem declarar a barra final explicitamente.

Os links de next e previous são URLs absolutas e vêm com null na primeira e na última página. O parser de página deve tolerar null.

A API oferece /api/&lt;recurso&gt;/schema para introspecção. Não é usada em runtime, mas serve como fonte de verdade ao gerar os DTOs.

A SWAPI não tem imagens, não tem ordenação configurável e não permite alterar o tamanho da página. Nenhum requisito pode depender de ordenação remota.

# 9. Arquitetura

Arquitetura em três camadas com dependência apontando para dentro, padrão recomendado pelo guia de arquitetura Android, organizada por feature na camada de apresentação.

```
app/
 └── ui/            Compose, ViewModels, navegação, tema
 └── domain/        modelos, interfaces de repositório, use cases
 └── data/          Retrofit, DTOs, mappers, Room, implementações de repositório
 └── di/            módulos Hilt
```

A camada domain é Kotlin puro, sem dependência de Android, o que a torna diretamente testável em JVM.

## Fluxo de dados (offline-first)

9. O ViewModel coleta um Flow do repositório.
10. O repositório emite do Room imediatamente, se houver dados.
11. Em paralelo, se o cache estiver expirado ou a página não existir e houver conexão, o repositório busca na rede; offline, mantém o cache ou emite erro se não houver dados.
12. A resposta é mapeada, gravada no Room e o Flow reemite.
13. A UI nunca recebe o DTO, apenas o modelo de domínio.

Essa inversão, com o banco como origem do stream, é o ponto que diferencia o projeto em entrevista técnica. Vale documentá-la em um ADR no repositório.

# 10. Camada de dados: Room

```
@Entity(tableName = "people")
data class PersonEntity(
    @PrimaryKey val localId: String,      // "people:1"
    val remoteId: Int,
    val name: String,
    val heightCm: Int?,
    val massKg: Double?,
    val birthYear: String?,
    val gender: String?,
    val homeworldId: Int?,
    val filmIds: List<Int>,
    val page: Int?,                         // null quando a entidade não pertence a uma página de listagem
    val fetchedAt: Long
)
```

Listas de ids são gravadas com TypeConverter para string CSV. Não há entidades de junção na v1.0 porque a resolução de relacionamentos é feita por consulta aos ids já presentes nas tabelas de destino, o que mantém o esquema simples e evita migrações prematuras.

Tabelas: people, films, planets, favorite (localId, resourceType, addedAt), page_state (resourceType, page, fetchedAt). A tabela `favorite` é a única fonte persistida do estado de favorito; esse estado é projetado para o domínio/UI sem coluna concorrente nas entidades dos recursos.

Índices: people(name), films(title), planets(name) para acelerar a busca local.

DAOs: um DAO por recurso com observePage(resourceType, page): Flow&lt;List<Entity&gt;>, upsertAll, getById, searchLocal(query), além de um FavoriteDao. O page_state permite saber, sem tocar a rede, quais páginas já foram baixadas. Resultados remotos de busca fazem upsert nas tabelas canônicas, mas não marcam page_state nem alteram a associação de uma entidade a uma página normal; entidades obtidas somente por busca ficam sem page. A busca local percorre todas as entidades canônicas. O frescor dos registros usa fetchedAt e o TTL de 24 horas, sem expurgo automático; se uma entidade também pertence a uma página normal, o fetchedAt de page_state permanece independente.

Migrations: fallbackToDestructiveMigration é proibido. A v1.0 nasce com exportSchema = true e a pasta schemas/ versionada no Git, porque migration documentada é sinal de maturidade e o custo de fazer certo agora é uma linha.

# 11. Camada de rede

Retrofit com kotlinx.serialization e OkHttp. Um NetworkModule Hilt provê Json, OkHttpClient, Retrofit e cada ApiService.

Decisões relevantes: ignoreUnknownKeys = true no Json, porque a API pode retornar campos não modelados e o app não deve quebrar por isso; coerceInputValues habilitado para tolerar null onde o tipo é não nulo.

Timeout de conexão de 15 s e de leitura de 20 s, porque a API é gratuita e lenta em picos e timeout curto demais gera falso erro. Sem interceptor de autenticação; um HttpLoggingInterceptor restrito a builds debug.

Os DTOs usam @SerialName para snake_case e ficam isolados em data/remote/dto. Não existe mapeamento direto de DTO para UI em nenhuma hipótese.

Erros: um NetworkResult&lt;T&gt; selado com Success, HttpError(code), NetworkError, SerializationError. A conversão de exceção para NetworkResult acontece em um único ponto (safeApiCall), e cada tipo vira uma mensagem distinta em strings.xml. Um IOException genérico exibindo "erro inesperado" é exatamente o que um avaliador nota como descuido.

# 12. Camada de domínio

Interfaces de repositório em domain/repository, com implementação em data/repository. Use cases apenas onde há regra real: GetPeoplePageUseCase, SearchPeopleUseCase, ToggleFavoriteUseCase, GetPersonDetailUseCase, ResolveRelatedNamesUseCase. Não criar use case que apenas repassa a chamada ao repositório, pois é cerimônia sem valor e um revisor experiente aponta como boilerplate.

Estado de UI: cada tela expõe um StateFlow&lt;UiState&gt; com Loading, Content(data, isStale, lastSync), Empty e Error(message, canRetry). Eventos pontuais (snackbar) saem por um Channel como UiEvent, não pelo estado, para não repetir em recomposição.

# 13. Camada de apresentação

Navegação: Navigation Compose com rotas tipadas, um NavHost com MainScaffold contendo NavigationBar de quatro abas (Pessoas, Filmes, Planetas e Favoritos) e um grafo aninhado para os detalhes. Back stack preservado entre abas.

Cada aba de recurso oferece um campo de busca global. Ao consultar, a lista é substituída pelos resultados agrupados de Pessoas, Filmes e Planetas; a busca não cria uma nova aba principal.

| **Tela**           | **Conteúdo**                                           | **Estados obrigatórios**                |
| ------------------ | ------------------------------------------------------ | --------------------------------------- |
| PeopleListScreen   | LazyColumn paginada, busca global, ícone de favorito   | Loading, Content, Empty, Error, Offline |
| FilmListScreen     | Lista, busca global, título, episódio, diretor, ano    | idem                                    |
| PlanetListScreen   | Lista, busca global, nome, clima, terreno, população   | idem                                    |
| PersonDetailScreen | Dados, planeta natal, filmes                           | Loading, Content, Error                 |
| FilmDetailScreen   | Sinopse, diretor, produtor, data, personagens          | idem                                    |
| PlanetDetailScreen | Dados físicos, residentes, filmes                      | idem                                    |
| FavoritesScreen    | Lista mista agrupada por tipo, itens mais recentes primeiro | Loading, Empty, Content                 |

Componentes reutilizáveis: SwapiAvatar (iniciais e cor por hash), ErrorState, EmptyState, OfflineBanner, LoadingState, SectionHeader, InfoRow. Criar os cinco primeiros na primeira sprint, não no fim, para que nenhuma tela invente a própria versão de erro.

Tema: Material 3 com dynamicColor desligado em API 31+ para manter identidade visual consistente no portfólio, paleta escura e clara explícitas, tipografia com escala definida.

# 14. Injeção de dependência

```
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }
}
```

Módulos previstos: NetworkModule, DatabaseModule, RepositoryModule, UseCaseModule (se necessário). ViewModels com @HiltViewModel e hiltViewModel() na composable. As URLs primária e de fallback são configuradas via BuildConfig; cada requisição inicia na primária. Escopos: SingletonComponent para rede, banco e repositórios. Nada além disso é singleton.

# 15. Estratégia offline-first

O repositório decide entre rede e banco por quatro critérios: conectividade, existência da página no page_state, expiração do TTL de 24 h e pedido explícito de refresh. Sem conexão, não envia requisições SWAPI; usa cache ou emite erro se os dados não existirem.

Buscas online persistem as entidades retornadas no Room sem tratá-las como uma página normal. Offline, a busca varre as entidades canônicas; resultados com mais de 24 horas são desatualizados, e falhas remotas preservam resultados locais disponíveis sem atualizar page_state.

Ao buscar uma página, o repositório grava todas as entidades e registra o page_state em uma única transação Room; sem transação, uma falha no meio deixa a página marcada como carregada com dados parciais.

O refresh não altera a tabela `favorite`; a atualização de recursos não pode sobrescrever nem remover favoritos locais.

Se a rede falhar e houver cache, o estado vira Content(isStale = true, lastSync = page.fetchedAt); se não houver cache, vira Error com retry. A conectividade é observada via `ACCESS_NETWORK_STATE`, então o modo offline pode ser indicado sem aguardar uma tentativa de rede.

# 16. Testes e qualidade

| **Nível**           | **Escopo**                                                                                             | **Ferramentas**                                  |
| ------------------- | ------------------------------------------------------------------------------------------------------ | ------------------------------------------------ |
| Unitário            | Mappers, parser de URL de relacionamento, normalização de unknown/n/a, regras de paginação, ViewModels | JUnit 5, MockK, Turbine, kotlinx-coroutines-test |
| Integração de dados | DAOs em banco em memória, MockWebServer para sucesso, fallback, 404, 500, timeout e JSON malformado     | Room in-memory, MockWebServer                    |
| UI                  | Busca global parcial/vazia, erro, retry, favoritos e ordenação, navegação e relações parciais            | Compose UI Test com createAndroidComposeRule     |
| Estático            | Lint, Detekt opcional                                                                                  | Gradle tasks                                     |

Meta mínima de 80% de cobertura nas camadas domain e data; cobertura de UI não é métrica de sucesso, fluxos críticos são.

# 17. Estrutura de diretórios

```
app/src/main/java/software/henrik/starwarsdemo/
├── di/
├── domain/
│   ├── model/
│   ├── repository/
│   └── usecase/
├── data/
│   ├── remote/ (api, dto, NetworkResult, safeApiCall)
│   ├── local/  (dao, entity, converters, AppDatabase)
│   ├── mapper/
│   └── repository/
└── ui/
    ├── theme/
    ├── components/
    ├── navigation/
    ├── people/  (list, detail, PeopleViewModel)
    ├── films/
    ├── planets/
    └── favorites/
```

Pacote util/ apenas para UrlIdParser e StringNormalizer, ambos com teste dedicado.

# 18. Critérios de aceite

Cenários Gherkin identificados para rastreabilidade:

```
Cenário CA-01: Primeira abertura com internet
  Dado que o app foi instalado e nunca foi aberto
  Quando o usuário abre a aba Pessoas
  Então a lista de personagens é exibida
  E os dados estão gravados no banco local
  E o estado de carregamento aparece antes do conteúdo
```

```
Cenário CA-02: Abertura offline com cache expirado
  Dado que a lista de pessoas foi carregada e seu TTL de 24 horas expirou
  E o dispositivo está sem conexão
  Quando o usuário abre o app
  Então a lista é exibida a partir do cache
  E o app sinaliza modo offline e mostra que os dados estão desatualizados
  E nenhuma chamada SWAPI é enviada
```

```
Cenário CA-03: Falha de rede sem cache
  Dado que o app nunca carregou pessoas
  E o dispositivo está sem conexão
  Quando o usuário abre a aba Pessoas
  Então uma mensagem de erro com ação de tentar novamente é exibida
  E nenhuma chamada SWAPI é enviada enquanto offline
  E o app não encerra
```

```
Cenário CA-04: Busca global com debounce
  Dado que o usuário está na aba Pessoas
  Quando ele digita "luke" no campo de busca
  Então a busca nos três recursos começa após 350 ms de pausa
  E há no máximo uma requisição em voo por vez
  E os resultados correspondentes são exibidos agrupados por recurso
```

```
Cenário CA-05: Favoritar e consultar offline
  Dado que o usuário abriu o detalhe de "Luke Skywalker" e favoritou o item
  E o usuário fechou e reabriu o app
  Quando abre a aba Favoritos sem conexão
  Então "Luke Skywalker" aparece na lista de favoritos
```

```
Cenário CA-06: Refresh preserva favoritos dentro do TTL
  Dado que "Luke Skywalker" está favoritado
  E a página de pessoas foi carregada há menos de 24 horas
  Quando o usuário faz pull-to-refresh na lista de pessoas
  Então uma requisição de rede atualiza a página apesar do cache fresco
  E o item continua favoritado
```

```
Cenário CA-07: Campo desconhecido normalizado
  Dado um personagem cujo campo "mass" é "unknown"
  Quando o detalhe é exibido
  Então o campo massa aparece como "Não informado"
  E o texto "unknown" não aparece na interface
```

```
Cenário CA-08: Busca global parcial
  Dado que a busca global consulta Pessoas, Filmes e Planetas
  E uma categoria falha enquanto as demais respondem com sucesso
  Quando os resultados são exibidos
  Então os resultados das categorias bem-sucedidas permanecem visíveis
  E a categoria que falhou é identificada como indisponível
```

```
Cenário CA-09: Termo abaixo do mínimo
  Dado que o usuário está buscando em uma aba de recurso
  Quando o termo é apagado ou reduzido para menos de três caracteres
  Então a busca termina e a lista local normal é restaurada
  E nenhuma busca remota é iniciada
```

```
Cenário CA-10: Busca global sem resultados
  Dado que os três recursos foram consultados com sucesso
  E nenhum recurso contém correspondência para o termo
  Quando os resultados são exibidos
  Então uma mensagem específica informa que não há resultados
  E uma ação permite limpar o termo
```

```
Cenário CA-11: Relação ausente durante uso offline
  Dado que os dados principais do detalhe estão no Room
  E uma entidade relacionada não está no cache
  E o dispositivo está sem conexão
  Quando o usuário abre o detalhe
  Então o conteúdo principal permanece disponível
  E a relação ausente é identificada como indisponível
  E nenhuma chamada SWAPI é enviada
```

```
Cenário CA-12: Toques repetidos no favorito
  Dado que a gravação local do estado de favorito ainda está pendente
  Quando o usuário toca novamente no mesmo controle
  Então o toque repetido é ignorado
  E o estado do favorito corresponde à primeira ação
```

```
Cenário CA-13: Fallback de host
  Dado que uma chamada ao host primário falha por timeout ou HTTP 5xx
  Quando a mesma chamada é repetida no host de fallback e tem sucesso
  Então o resultado é persistido normalmente
  E a próxima requisição começa novamente no host primário
  E uma resposta HTTP 4xx não aciona o fallback
```

```
Cenário CA-14: Cache permanece após expiração
  Dado que uma página está no Room e seu TTL expirou
  E o dispositivo está sem conexão
  Quando a página é consultada
  Então os dados continuam disponíveis no cache
  E são sinalizados como desatualizados, sem expurgo automático
```

```
Cenário CA-15: Relação ausente resolvida pela rede
  Dado que o detalhe principal está no Room
  E uma entidade relacionada não está no cache
  E há conexão disponível
  Quando o usuário abre o detalhe
  Então a entidade relacionada é buscada sob demanda
  E é persistida no Room antes de ser exibida
```

```
Cenário CA-16: Busca global com falha total e cache
  Dado que há correspondências locais para o termo
  E os três endpoints da busca falham
  Quando os resultados são exibidos
  Então as correspondências locais permanecem visíveis como desatualizadas
  E a falha de cada categoria é indicada
```

```
Cenário CA-17: Busca global com falha total sem cache correspondente
  Dado que não há correspondências locais para o termo
  E os três endpoints da busca falham
  Quando os resultados são exibidos
  Então um estado de erro com ação para tentar novamente é mostrado
```

```
Cenário CA-18: Ordem dos favoritos
  Dado que há dois favoritos do mesmo tipo com datas de inclusão diferentes
  Quando o usuário abre a aba Favoritos
  Então o favorito adicionado mais recentemente aparece primeiro no grupo
```

```
Cenário CA-19: Cache fresco em modo offline
  Dado que a primeira página de Pessoas está no Room e dentro do TTL
  E o dispositivo está sem conexão
  Quando o usuário abre a aba Pessoas
  Então a lista local é exibida
  E os dados são sinalizados como desatualizados
  E nenhuma chamada SWAPI é enviada
```

```
Cenário CA-20: Busca parcial com cache local
  Dado que uma categoria contém correspondências no Room
  E essa categoria falha na busca remota enquanto outras respondem
  Quando os resultados são exibidos
  Então as correspondências locais aparecem como desatualizadas
  E resultados remotos das outras categorias permanecem visíveis
  E a falha da categoria é indicada
```

```
Cenário CA-21: Busca global offline no Room
  Dado que há correspondências locais em mais de um recurso
  E o dispositivo está sem conexão
  Quando o usuário busca por um termo com pelo menos três caracteres
  Então os resultados locais são exibidos agrupados por recurso
  E o modo offline é sinalizado
  E nenhuma chamada SWAPI é enviada
```

```
Cenário CA-22: Atribuição institucional e finalidade demonstrativa
  Dado que uma pessoa consulte o README, a spec, o ADR e o comentário de entrada do aplicativo
  Quando verificar as informações de autoria e origem dos dados
  Então deve encontrar Henrik Software e o endereço https://henrik.software
  E identificar Ivam Marques como supervisor, com o contato ivam.marques@henrik.software
  E entender que o aplicativo é um portfólio demonstrativo sem finalidade comercial
  E identificar a SWAPI (https://swapi.dev) como serviço de terceiros usado como fonte de dados
  E não interpretar que o projeto reivindica os direitos dos conteúdos de Star Wars
```

# 19. Marcos de entrega

| **Marco** | **Entrega**                                                                    | **Critério de saída**                             |
| --------- | ------------------------------------------------------------------------------ | ------------------------------------------------- |
| M1        | Projeto base, tema, navegação, Hilt, módulo de rede com People listando da API | Lista renderiza com dados reais                   |
| M2        | Room, offline-first, paginação, estados de erro                                | CA-01 a CA-03, CA-14 e CA-19 passando             |
| M3        | Detalhes e relacionamentos                                                     | CA-11 e CA-15 passando; relações resolvidas       |
| M4        | Favoritos, busca, refresh                                                      | CA-04 a CA-10, CA-12, CA-16 a CA-18 e CA-20 a CA-21 |
| M5        | Testes, CI, README com screenshots e ADR                                       | CA-01 a CA-21 passando e README publicável        |
| M6        | Atribuição institucional em README, spec, ADR e comentário do app              | CA-22 verificado em todos os locais                |

# 20. Riscos e mitigações

| **Risco**                                     | **Impacto** | **Mitigação**                                                                             |
| --------------------------------------------- | ----------- | ----------------------------------------------------------------------------------------- |
| swapi.dev indisponível durante a avaliação    | Alto        | Fallback automático por requisição para swapi.info em falhas transitórias                  |
| Dados congelados nos seis filmes originais    | Baixo       | Assumido como característica do dataset, sem impacto na demo                              |
| Latência alta em horários de pico             | Médio       | Cache como SSOT, skeleton de carregamento, timeouts generosos                             |
| Relacionamentos exigirem N requisições extras | Médio       | Resolver primeiro do cache e limitar a uma requisição por item em detalhe, nunca em lista |
| Rate limit de 10.000 por dia por IP           | Baixo       | TTL de 24 h, debounce de busca, uma requisição em voo                                     |
| Escopo crescer para os seis recursos          | Médio       | D-02 e D-05 congelam o escopo da v1.0, extensão vai para o roadmap                        |

# 21. Definition of Done

Código compilando em release sem warnings de lint bloqueantes, testes unitários e de dados passando, cenários de aceite cobertos por teste ou verificação manual registrada, README com descrição, arquitetura, decisões (ADR), screenshots, atribuição institucional e instruções de build, nenhum texto em inglês na interface, nenhum TODO esquecido no código.

# 22. Roadmap pós-v1.0

Starships, Vehicles e Species usando o mesmo padrão de três arquivos; cache com Paging 3 se o dataset crescer; modo comparação entre personagens; suporte a tablet com ListDetailPaneScaffold; testes instrumentados no CI com Gradle Managed Devices.

# 23. Gate da clarificação

As decisões D-01 a D-31 foram resolvidas antes do planejamento da T-21. Não há perguntas abertas que afetem comportamento, persistência, privacidade, contratos ou testes. O planejamento correspondente está registrado em `specs/plan.md` e `specs/tasks.md`.