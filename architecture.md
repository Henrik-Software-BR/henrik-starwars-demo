# Arquitetura — Henrik Software

## Camadas
- core: `AppResult`, `AppError`, dispatchers, extensões. Sem regra de negócio.
- domain: `model` (puro), `repository` (interfaces), `usecase` (um caso por classe).
- data: `local` (Room, DataStore), `remote` (Retrofit, DTOs), `mapper`, `repository` (impl).
- presentation: ViewModel + StateFlow + tela Compose.
- di: módulos Hilt.

## Fluxo (local-first híbrido)
UI → ViewModel → UseCase → NoteRepository (interface, domain)
                                    │
                          NoteRepositoryImpl (data)
                                    ├── NoteDao (Room) ← FONTE DE VERDADE
                                    └── RemoteNotesSource (opcional)
                                          ├── RemoteNotesSourceImpl     (REMOTE_ENABLED = true)
                                          └── RemoteNotesSourceDisabled (REMOTE_ENABLED = false)

## Decisões de arquitetura
AD-01 Stack: Kotlin 2.x, Compose, Material 3, single-activity, minSdk 24, JDK 17
AD-02 Arquitetura: Clean pragmática em módulo único `:app`, pacotes por camada
AD-03 DI: Hilt
AD-04 Dados: Room como fonte de verdade + DataStore para preferências
AD-05 Rede: Retrofit/OkHttp + Kotlin Serialization, ativa só se `BuildConfig.REMOTE_ENABLED`
AD-06 Assincronia: Coroutines + Flow, StateFlow na UI, sem LiveData
AD-07 Resultado: `AppResult<T>` tipado; exceção só para inesperada
AD-08 Testes: JUnit + MockK + Turbine, Room in-memory, Robolectric, Compose UI Test
AD-09 Processo: SDD em 8 fases com gate + passada adversarial (hardening.md, HR-nn)
AD-10 Agente: Junie no IDE como motor do SDD; revisão independente em sessão limpa
