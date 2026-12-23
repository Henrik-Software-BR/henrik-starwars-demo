# Verificação: auditoria e atualização do Version Catalog

Data da auditoria: 2026-12-23  
Tarefa: T-01  
Critérios: CA-01, CA-02 e CA-03

## Matriz de auditoria de versões

As versões estáveis foram comparadas com metadados oficiais dos repositórios indicados ou páginas de release dos mantenedores. `Manter` indica que o catálogo já contém a versão estável elegível mais recente, inclusive quando uma release posterior exige SDK acima de 35.

| Entrada | Declarada | Mais recente estável consultada | Decisão para este projeto | Fonte |
|---|---:|---:|---|---|
| `agp` | `9.4.1` | `9.5.3` | Atualizar para `9.5.3`; AGP requer Gradle `9.6.0` e JDK `17`, já atendidos. | [Notas oficiais do AGP](https://developer.android.com/studio/releases/gradle-plugin), [Google Maven](https://dl.google.com/dl/android/maven2/com/android/tools/build/gradle/maven-metadata.xml) |
| `kotlin` | `2.5.0` | `2.5.0` | Manter: release estável mais recente consultada. | [Releases Kotlin](https://kotlinlang.org/docs/releases.html) |
| `ksp` | `2.3.16` | `2.3.16` | Manter: release estável mais recente consultada; inclui suporte a Kotlin embutido do AGP. | [Releases KSP](https://github.com/google/ksp/releases) |
| `hilt` | `2.61` | `2.61` | Manter: release estável mais recente consultada. | [Releases Dagger/Hilt](https://github.com/google/dagger/releases), [Maven Central](https://repo.maven.apache.org/maven2/com/google/dagger/hilt-android/maven-metadata.xml) |
| `hiltNavigationCompose` | `1.3.0` | `1.4.0` | Manter `1.3.0`: `1.4.0` exige `minCompileSdk=37`. | [Google Maven](https://dl.google.com/dl/android/maven2/androidx/hilt/hilt-navigation-compose/maven-metadata.xml), [AAR metadata 1.4.0](https://dl.google.com/dl/android/maven2/androidx/hilt/hilt-navigation-compose/1.4.0/hilt-navigation-compose-1.4.0.aar) |
| `composeBom` | `2026.06.01` | `2026.12.00` | Manter `2026.06.01`: a BOM `2026.12.00` seleciona Compose UI `1.13.1`, que exige `minCompileSdk=37`; a atual seleciona `1.11.4`, compatível com SDK 35. | [BOM mapping oficial](https://developer.android.com/develop/ui/compose/bom/bom-mapping), [Google Maven](https://dl.google.com/dl/android/maven2/androidx/compose/compose-bom/maven-metadata.xml), [AAR metadata UI 1.13.1](https://dl.google.com/dl/android/maven2/androidx/compose/ui/ui-android/1.13.1/ui-android-1.13.1.aar), [AAR metadata UI 1.11.4](https://dl.google.com/dl/android/maven2/androidx/compose/ui/ui-android/1.11.4/ui-android-1.11.4.aar) |
| `activityCompose` | `1.10.1` | `1.13.1` | Manter `1.10.1`: `1.13.1` exige `minCompileSdk=36`; `1.10.1` requer SDK 35. | [Google Maven](https://dl.google.com/dl/android/maven2/androidx/activity/activity-compose/maven-metadata.xml), [AAR metadata 1.13.1](https://dl.google.com/dl/android/maven2/androidx/activity/activity-compose/1.13.1/activity-compose-1.13.1.aar) |
| `lifecycle` | `2.10.0` | `2.11.1` | Manter `2.10.0`: os artefatos Compose de Lifecycle `2.11.1` exigem `minCompileSdk=37`; `2.10.0` requer SDK 35. | [Google Maven](https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-runtime-ktx/maven-metadata.xml), [AAR metadata Lifecycle Compose 2.11.1](https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-runtime-compose-android/2.11.1/lifecycle-runtime-compose-android-2.11.1.aar), [AAR metadata Lifecycle Compose 2.10.0](https://dl.google.com/dl/android/maven2/androidx/lifecycle/lifecycle-runtime-compose-android/2.10.0/lifecycle-runtime-compose-android-2.10.0.aar) |
| `coreKtx` | `1.16.0` | `1.20.0` | Manter `1.16.0`: `1.17.0` e `1.18.0` exigem SDK 36; `1.19.1` e `1.20.0` exigem SDK 37. | [Google Maven](https://dl.google.com/dl/android/maven2/androidx/core/core-ktx/maven-metadata.xml), [AAR metadata Core 1.16.0](https://dl.google.com/dl/android/maven2/androidx/core/core/1.16.0/core-1.16.0.aar), [AAR metadata Core 1.20.0](https://dl.google.com/dl/android/maven2/androidx/core/core/1.20.0/core-1.20.0.aar) |
| `room` | `2.8.5` | `2.8.5` | Manter: release estável mais recente consultada. | [Google Maven](https://dl.google.com/dl/android/maven2/androidx/room/room-runtime/maven-metadata.xml), [release notes Room](https://developer.android.com/jetpack/androidx/releases/room) |
| `datastore` | `1.3.0` | `1.3.0` | Manter: release estável mais recente consultada. | [Google Maven](https://dl.google.com/dl/android/maven2/androidx/datastore/datastore-preferences/maven-metadata.xml), [release notes DataStore](https://developer.android.com/jetpack/androidx/releases/datastore) |
| `retrofit` | `3.0.0` | `3.0.0` | Manter: release estável mais recente consultada. | [Maven Central](https://repo.maven.apache.org/maven2/com/squareup/retrofit2/retrofit/maven-metadata.xml), [releases Retrofit](https://github.com/square/retrofit/releases) |
| `okhttp` | `5.5.1` | `5.5.1` | Atualizar para `5.3.2`: `5.5.0`/`5.5.1` exigem `minCompileSdk=37`, e `5.4.0` exige SDK 36; `5.3.2` aceita SDK 35. | [Maven Central](https://repo.maven.apache.org/maven2/com/squareup/okhttp3/okhttp/maven-metadata.xml), [AAR metadata 5.5.1](https://repo.maven.apache.org/maven2/com/squareup/okhttp3/okhttp-android/5.5.1/okhttp-android-5.5.1.aar), [AAR metadata 5.3.2](https://repo.maven.apache.org/maven2/com/squareup/okhttp3/okhttp-android/5.3.2/okhttp-android-5.3.2.aar) |
| `serialization` | `1.13.0` | `1.13.0` | Manter: release estável mais recente consultada. | [Maven Central](https://repo.maven.apache.org/maven2/org/jetbrains/kotlinx/kotlinx-serialization-json/maven-metadata.xml), [releases Serialization](https://github.com/Kotlin/kotlinx.serialization/releases) |
| `retrofitSerialization` | `1.0.0` | `1.0.0` | Manter: última versão estável publicada; repositório do mantenedor está arquivado. | [Maven Central](https://repo.maven.apache.org/maven2/com/jakewharton/retrofit/retrofit2-kotlinx-serialization-converter/maven-metadata.xml), [releases do conversor](https://github.com/JakeWharton/retrofit2-kotlinx-serialization-converter/releases) |
| `coroutines` | `1.11.0` | `1.11.0` | Manter: `1.12.0` estava em pré-lançamento, excluído pelo critério de stable-only. | [Maven Central](https://repo.maven.apache.org/maven2/org/jetbrains/kotlinx/kotlinx-coroutines-android/maven-metadata.xml), [releases Coroutines](https://github.com/Kotlin/kotlinx.coroutines/releases) |
| `timber` | `5.0.1` | `5.0.1` | Manter: release mais recente consultada. | [Maven Central](https://repo.maven.apache.org/maven2/com/jakewharton/timber/timber/maven-metadata.xml), [releases Timber](https://github.com/JakeWharton/timber/releases) |
| `junit` | `4.13.2` | `4.13.2` | Manter: release estável mais recente consultada. | [Maven Central](https://repo.maven.apache.org/maven2/junit/junit/maven-metadata.xml) |
| `mockk` | `1.14.13` | `1.14.13` | Manter: release estável mais recente consultada. | [Maven Central](https://repo.maven.apache.org/maven2/io/mockk/mockk/maven-metadata.xml), [releases MockK](https://github.com/mockk/mockk/releases) |
| `turbine` | `1.2.1` | `1.2.1` | Manter: release estável mais recente consultada. | [Maven Central](https://repo.maven.apache.org/maven2/app/cash/turbine/turbine/maven-metadata.xml), [releases Turbine](https://github.com/cashapp/turbine/releases) |
| `coroutinesTest` | `1.11.0` | `1.11.0` | Manter: mesma versão estável de `kotlinx-coroutines` usada pelo catálogo. | [Maven Central](https://repo.maven.apache.org/maven2/org/jetbrains/kotlinx/kotlinx-coroutines-test/maven-metadata.xml), [releases Coroutines](https://github.com/Kotlin/kotlinx.coroutines/releases) |
| `robolectric` | `4.18.1` | `4.18.1` | Manter: release estável mais recente consultada. | [Maven Central](https://repo.maven.apache.org/maven2/org/robolectric/robolectric/maven-metadata.xml), [releases Robolectric](https://github.com/robolectric/robolectric/releases) |
| `androidxTestJunit` | `1.3.0` | `1.3.0` | Manter: release estável mais recente consultada. | [Google Maven](https://dl.google.com/dl/android/maven2/androidx/test/ext/junit/maven-metadata.xml), [release notes AndroidX Test](https://developer.android.com/jetpack/androidx/releases/test) |
| `espresso` | `3.7.0` | `3.7.0` | Manter: release estável mais recente consultada. | [Google Maven](https://dl.google.com/dl/android/maven2/androidx/test/espresso/espresso-core/maven-metadata.xml), [release notes AndroidX Test](https://developer.android.com/jetpack/androidx/releases/test) |
| `multidex` | `2.0.1` | `2.0.1` | Manter: release estável mais recente consultada. | [Google Maven](https://dl.google.com/dl/android/maven2/androidx/multidex/multidex/maven-metadata.xml) |

## Migração de build e limites

- `gradle/wrapper/gradle-wrapper.properties` já fixa Gradle `9.6.0`, requisito mínimo do AGP `9.5.3`; a documentação do AGP declara JDK mínimo `17`.
- `app/build.gradle.kts` já usa `kotlin.compilerOptions` com JVM target `17`, e os plugins Kotlin Compose/Serialization estão declarados sem plugin `org.jetbrains.kotlin.android`. Não foi necessário alterar build scripts.
- `compileSdk = 35`, `targetSdk = 35` e `minSdk = 24` foram preservados. Versões que exigem compile SDK maior foram retidas conforme EX-01.
- Apenas `agp` e `okhttp` foram atualizados no catálogo; aliases e coordenadas permaneceram inalterados.

## Validação

| CA | Verificação | Resultado | Evidência |
|---|---|---|---|
| CA-01 | Auditoria das 25 entradas com metadados dos repositórios e fontes acima. | Aprovado; decisões registradas por entrada. | Matriz de auditoria nesta página. |
| CA-02 | Revisão do diff e dos requisitos de compatibilidade. | Aprovado. | Alterações somente nos valores `agp` e `okhttp` em `gradle/libs.versions.toml`; nenhuma coordenada, alias, SDK ou comportamento alterado. |
| CA-03 | `./gradlew lint test` | Bloqueado por falha de compilação preexistente. | Com AGP `9.5.3` e OkHttp `5.3.2`, `:app:checkDebugAarMetadata` passou, mas `:app:compileDebugKotlin` falhou em `app/src/main/java/software/henrik/template/TemplateApp.kt:11` por `_root_ide_package_`. O mesmo erro ocorreu com AGP `9.4.1` ao executar `./gradlew :app:compileDebugKotlin`. |

## Conformidade com a constituição

- [x] Padrões de código (alteração apenas de metadados)
- [ ] Testes (`./gradlew lint test` bloqueado pela falha preexistente em `TemplateApp.kt:11`)
- [x] Segurança e dados (sem alterações)
- [x] Restrições (sem nova dependência; SDK/JDK e arquitetura preservados)

## Desvios

| ID | Desvio | Decisão (código ou spec) | Responsável | Status |
|---|---|---|---|---|
| EX-01 | Releases estáveis atuais de Compose, Core, Activity, Lifecycle Compose e Hilt Navigation requerem compile SDK `36` ou `37`; OkHttp `5.5.0`/`5.5.1` exigem SDK 37 e `5.4.0` exige SDK 36. | Manter as versões compatíveis do AndroidX e fixar OkHttp na versão estável elegível `5.3.2`, conforme exige a spec. | Henrik Software | Aplicado |
| B-01 | `./gradlew lint test` falha em `TemplateApp.kt:11` por referência não resolvida `_root_ide_package_`; reproduzido também com AGP `9.4.1`. | Código de runtime está fora do escopo da T-01; não alterado. Requer correção autorizada em tarefa separada. | Henrik Software | Aberto |

## Conclusão: aprovado com ressalvas