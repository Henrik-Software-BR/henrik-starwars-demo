# Regras do projeto — Henrik Software (Android)

Leia `constitution.md` e `architecture.md` antes de qualquer ação.
`specs/NNN-nome/spec.md` e `plan.md` são a fonte de verdade do comportamento.

## Nunca
- Alterar spec, plan, tasks ou código sem autorização explícita.
- Inventar evidência: cite arquivo, linha e nome do teste.
- Adicionar dependência, permissão, schema ou migração sem AD no plan.md.
- Importar `android.*` em `domain/`, ou acessar DAO/Retrofit em composables.
- Usar LiveData, `Boolean` solto em ViewModel, `fallbackToDestructiveMigration()`,
  segredo em código ou PII em log.
- Tocar em `build/` ou artefato gerado.
- Prometer prazo ou resultado que a plataforma não garante.

## Sempre
- Seguir a ordem: spec → clarify → plan → tasks → implementação (uma T-nn por vez)
  → lint/test → commit → hardening (sessão separada) → verificação → PR.
- Escrever o teste a partir do CA, antes de olhar o código.
- Commit: Conventional Commits com T-nn e CA: `feat(notes): ... (T-04, CA-01)`.
- Se a spec não responde a dúvida: pare, registre pergunta aberta, não suponha.
- Rodar `./gradlew lint test` antes de propor commit.
- Verificar dispositivo/emulador antes de `connectedAndroidTest`.

## Comandos
/spec /clarify /plan /tasks /harden /verify /evolve
