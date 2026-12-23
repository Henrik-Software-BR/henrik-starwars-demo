# Plano Técnico: README do template Android
Referência: spec.md (002)

## Arquitetura
- Alterar apenas `README.md` na raiz e os artefatos SDD da tarefa.
- Documentar a arquitetura existente conforme `architecture.md`; não alterar camadas ou comportamento.
- Referenciar `constitution.md` e `architecture.md` como documentação complementar.

## Modelo de dados (tabelas, campos, índices, migrações)
- Não aplicável; nenhuma alteração de dados ou schema.

## Contratos de API
- Não aplicável; nenhuma alteração de API.

## Autenticação e autorização
- Não aplicável.

## Dependências externas (uso | comportamento em falha)
- Nenhuma dependência nova. O README é Markdown e descreve somente dependências já declaradas no projeto.

## Estratégia de testes (unitário | integração | aceitação | carga)
- Revisar manualmente o conteúdo contra a spec, `constitution.md`, `architecture.md`, scripts Gradle e código de entrada relevante.
- Conferir referências relativas e comandos documentados.
- Não executar `lint`/`test` para uma mudança exclusivamente documental; registrar no README a falha de compilação já observada em `TemplateApp.kt:11`.

## Riscos técnicos (R-nn | risco | impacto | probabilidade | mitigação)
- R-01 | Documentação divergir do scaffold | médio | média | Conferir cada afirmação contra os arquivos atuais e evitar promessas de build bem-sucedido.
- R-02 | Bloqueio de compilação confundido com resultado dos comandos | médio | alta | Distinguir comandos recomendados do resultado atual e identificar a falha conhecida.

## Decisões de arquitetura (AD-nn | decisão | contexto | consequências)
- Nenhuma; o trabalho não altera arquitetura.

## Alternativas descartadas
- Alterar o código para corrigir o build: fora do escopo autorizado pela spec.
- Documentar a URL de exemplo como endpoint real: incorreto, pois `REMOTE_ENABLED` está `false` e a URL é placeholder.

## Rastreabilidade
| Item da spec | Onde é atendido no plano |
|---|---|
| CA-01 | README identifica o template e a tela de notas como exemplo. |
| CA-02 | README registra pré-requisitos e comandos conferidos na configuração Gradle. |
| CA-03 | README resume o módulo e as camadas sem contradizer as diretrizes. |
| CA-04 | README lista comandos de validação e informa o bloqueio conhecido sem afirmar sucesso. |
| RN-01 | README escrito em português. |
| RN-02 | Conteúdo conferido contra as fontes do projeto. |
| RN-03 | Integração remota indicada como desativada; URL placeholder não divulgada como endpoint. |