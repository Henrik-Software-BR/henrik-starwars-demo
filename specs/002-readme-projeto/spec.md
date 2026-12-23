# Spec: README do template Android
Identificador: 002
Status: aprovada
Responsável: Henrik Software
Data: 2026-12-23

## Contexto
Este repositório é o template oficial para projetos Android nativos da Henrik Software. Ainda não há README na raiz; novos integrantes precisam de uma orientação confiável para entender o propósito do template e começar a trabalhar nele.

## Histórias de usuário
- Como pessoa desenvolvedora da Henrik Software, quero entender a estrutura, a stack e os comandos básicos do template para iniciar um projeto derivado com segurança.

## Critérios de aceitação
### CA-01
Dado que uma pessoa desenvolvedora abra o repositório,
Quando leia o README da raiz,
Então deve identificar que se trata de um template Android nativo e que a tela de notas é uma implementação de exemplo.

### CA-02
Dado que a pessoa queira configurar o ambiente,
Quando consulte os pré-requisitos e os passos iniciais no README,
Então deve encontrar apenas requisitos e comandos compatíveis com os arquivos de build do projeto.

### CA-03
Dado que a pessoa queira localizar ou estender uma camada,
Quando consulte a descrição da arquitetura e da estrutura,
Então o README deve refletir o módulo `:app`, as camadas e o fluxo definido em `architecture.md`, sem contradizer `constitution.md`.

### CA-04
Dado que o README documente validação e compilação,
Quando apresente comandos de build, lint ou testes,
Então deve distingui-los como instruções de execução, sem afirmar que passaram se a validação atual estiver bloqueada.

## Regras de negócio
- RN-01: Usar português, alinhado ao idioma das diretrizes do projeto.
- RN-02: Tratar `constitution.md`, `architecture.md` e a configuração efetiva do projeto como fontes de verdade; não inventar componentes ou integrações disponíveis.
- RN-03: Descrever a integração remota como desativada por padrão; não publicar a URL placeholder como endpoint funcional.

## Exceções e erros esperados
- EX-01: Se as instruções usuais de build/teste encontrarem uma falha preexistente, documentar o comando sem declarar sucesso e registrar a ressalva conforme esclarecimento do solicitante.

## Requisitos não funcionais
- Conteúdo conciso, navegável por títulos e exemplos de comandos copiáveis.
- Não incluir segredos, dados pessoais ou informações de ambiente local.

## Fora de escopo
- Corrigir código, build, dependências ou configuração do app.
- Alterar `constitution.md`, `architecture.md` ou a especificação anterior de versões.
- Documentar processos de publicação/assinatura sem configuração correspondente no repositório.

## Entidades conceituais
- README do projeto: guia de entrada na raiz do repositório.

## Perguntas abertas
- Nenhuma.

## Decisões e dúvidas resolvidas
- O público principal é a equipe de engenharia que usará ou adaptará o template.
- A tela de notas deve ser apresentada como exemplo do scaffold, não como produto final.
- O solicitante confirmou que o README deve mencionar o bloqueio atual de compilação em `TemplateApp.kt:11`.