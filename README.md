# Henrik Android Template

Template oficial da Henrik Software para iniciar projetos Android nativos. O repositório contém um app de exemplo com uma tela de notas; adapte os identificadores, os recursos e as regras de negócio ao criar um projeto derivado.

## O que está incluído

- App Android de módulo único (`:app`) com Kotlin e Jetpack Compose/Material 3.
- Exemplo de notas: a tela permite criar e listar notas, persistidas localmente com Room.
- Estrutura de camadas para domínio, dados, apresentação, injeção de dependências e componentes comuns.
- Base para preferências com DataStore e integração remota com Retrofit/OkHttp e Kotlin Serialization. A integração remota está desativada por padrão; a URL configurada é apenas um placeholder, não um endpoint funcional.

## Stack e requisitos

- JDK 17.
- Android SDK 35 (`compileSdk` e `targetSdk`); `minSdk` 24.
- Gradle Wrapper 9.6.0 e Android Gradle Plugin 9.5.3.
- Kotlin 2.5.0, Compose, Hilt, Room, DataStore, Coroutines e Flow.
- As versões de plugins e bibliotecas são centralizadas em [`gradle/libs.versions.toml`](gradle/libs.versions.toml).

Use o Android Studio com o JDK 17 configurado e instale a plataforma Android SDK 35. Abra a raiz do projeto e aguarde a sincronização Gradle.

## Compilar e validar

Na raiz do repositório, os comandos habituais são:

```bash
./gradlew :app:assembleDebug
./gradlew lint test
```

**Bloqueio conhecido (2026-12-23):** a execução de `./gradlew lint test` não conclui. A tarefa `:app:compileDebugKotlin` falha em `app/src/main/java/software/henrik/template/TemplateApp.kt:11` porque `_root_ide_package_` não é resolvido; por isso, lint e testes não são executados. O mesmo erro de compilação foi reproduzido com a versão anterior do AGP. Essa limitação permanece fora do escopo deste README.

## Estrutura e arquitetura

O fluxo segue `UI → ViewModel → UseCase → Repository`. O Room é a fonte de verdade local; a integração remota é opcional e está desativada por padrão. Consulte [`architecture.md`](architecture.md) para as decisões arquiteturais e [`constitution.md`](constitution.md) para as regras obrigatórias do projeto.

```text
app/src/main/java/software/henrik/template/
├── core/          # Tipos comuns, dispatchers e resultados
├── data/          # Room, DataStore, rede, mappers e repositórios
├── domain/        # Modelos, contratos de repositório e casos de uso
├── presentation/  # ViewModels e telas Compose
├── di/            # Módulos Hilt
└── ui/            # Tema e componentes visuais
```

## Convenções do projeto

- Mantenha dependências e versões no Version Catalog.
- Preserve as regras de camadas e as restrições de segurança descritas em `constitution.md` e `architecture.md`.
- Para uma mudança de produto, siga o processo SDD do projeto: spec, esclarecimento, plano, tarefas, implementação por tarefa e verificação.
