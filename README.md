# SWAPI Explorer

Aplicativo Android nativo para explorar Pessoas, Filmes e Planetas de Star Wars. As quatro abas principais são Pessoas, Filmes, Planetas e Favoritos; a busca global é iniciada nas três listas de recursos.

## Autoria e finalidade

Este aplicativo foi desenvolvido pela Henrik Software (https://henrik.software), sob supervisão do desenvolvedor Ivam H. Z. Marques (ivam.marques@henrik.software), como demonstração de portfólio sem finalidade comercial. O objetivo é demonstrar a qualidade de um frontend Android integrado a um backend de terceiros, consumido pela SWAPI (https://swapi.dev).

Os dados são fornecidos pela SWAPI, que responde pelo serviço e pelo conteúdo que disponibiliza. O aplicativo não reivindica a propriedade dos conteúdos de Star Wars; os direitos pertencem aos respectivos titulares.

![Lista de pessoas](docs/screenshots/people-list.png)

![Lista com um favorito](docs/screenshots/people-list-favorite.png)

![Aba Favoritos](docs/screenshots/favorites.png)

## Funcionalidades

- Listas paginadas e detalhes de Pessoas, Filmes e Planetas, com relações carregadas sob demanda.
- Favoritos locais agrupados por recurso e ordenados do mais recente para o mais antigo.
- Avatares sem imagens remotas: iniciais e paleta local determinística pelo nome.
- Busca global com debounce de 350 ms e mínimo de três caracteres, resultados por categoria e fallback para dados locais.
- Room como fonte única de verdade: respostas remotas são persistidas antes de serem observadas pela UI.
- Operação offline com cache marcado como desatualizado; sem conectividade confirmada, o app não envia chamadas à SWAPI.
- Interface em pt-BR, Material 3, navegação tipada e controles com semântica acessível.

## Stack e requisitos

- JDK 17 e Android SDK 35 (`compileSdk` e `targetSdk`); `minSdk` 24.
- Gradle Wrapper 9.6.0 e Android Gradle Plugin 9.5.3.
- Kotlin 2.5.0, Jetpack Compose BOM 2025.10.01, Hilt 2.61, Room 2.8.5, Navigation Compose 2.9.6, Retrofit, OkHttp e Kotlin Serialization.
- As versões de plugins e bibliotecas estão centralizadas em [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

Abra o projeto no Android Studio com JDK 17 e instale a plataforma Android SDK 35. O `applicationId` e o namespace Kotlin são `software.henrik.starwarsdemo`. Instalações antigas com `software.henrik.template` são tratadas pelo Android como um app separado, sem transferência automática de dados.

## Compilar e testar

Na raiz do repositório:

```bash
./gradlew lint test
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
```

Para compilar os testes instrumentados e executá-los em dispositivo/emulador:

```bash
./gradlew :app:assembleDebugAndroidTest
adb devices -l
./gradlew :app:connectedDebugAndroidTest
```

Execute `connectedDebugAndroidTest` somente depois de confirmar um dispositivo ou emulador conectado com `adb devices -l`. O workflow de CI cria um emulador Android API 30 para essa etapa.

## Arquitetura e persistência

O fluxo é `Compose → ViewModel → UseCase → Repository → Room`. O domínio contém modelos Kotlin puros e contratos; as APIs Android, Room e Retrofit ficam nas camadas de dados/apresentação apropriadas. Com conectividade online, o repositório atualiza o cache; Room continua sendo a fonte dos dados consumidos pela UI. O TTL de páginas é 24 horas, o refresh explícito ignora o TTL, e dados locais não são removidos automaticamente.

A busca persiste resultados nas entidades canônicas sem marcar `page_state` nem alterar a associação de página existente. Favoritos são armazenados separadamente. O banco final é Room v3, com migrations explícitas v1→v2→v3 e schemas exportados em `app/schemas/`; a migration v2→v3 remove a tabela transitória `notes` e mantém os dados SWAPI.

O host primário é `swapi.dev`; `swapi.info` é fallback somente para falha de conexão, timeout ou HTTP 5xx. Chamadas são GET, não exigem conta/token e têm timeout de 15 s para conexão e 20 s para leitura. O app usa `INTERNET` e `ACCESS_NETWORK_STATE`; nenhum segredo é embutido no projeto.

```text
app/src/main/java/software/henrik/starwarsdemo/
├── core/          # Resultados e utilitários compartilhados
├── data/          # Room, DTOs, rede, mappers e repositórios
├── domain/        # Modelos puros, contratos e casos de uso
├── presentation/  # ViewModels, navegação e Compose
└── di/            # Módulos Hilt
```

## Decisões e referências

- [ADR 001 — SWAPI Explorer](docs/adr/001-swapi-explorer.md)
- [Spec](specs/spec.md), [plano técnico](specs/plan.md) e [tarefas](specs/tasks.md)
- [Arquitetura](architecture.md) e [constituição](constitution.md)

Para mudanças de produto, siga o fluxo SDD do projeto: spec, esclarecimento, plano, tarefas, implementação por tarefa e verificação.
