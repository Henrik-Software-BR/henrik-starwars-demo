# Spec: Renomear o projeto para Henrik Star Wars Demo
Identificador: 003
Status: em revisão
Responsável: Henrik Software
Data: 2026-12-30

## Contexto
O projeto ainda apresenta a identidade do scaffold Android original, embora sua pasta já seja `henrik-starwars-demo`. A identidade do projeto, do app, do pacote e da documentação deve refletir o demo Star Wars para que esta base possa ser usada como um projeto independente.

## Histórias de usuário
- Como equipe de engenharia, quero que o projeto e o aplicativo usem a identidade Henrik Star Wars Demo para que a base esteja pronta para continuar o desenvolvimento como um demo, e não como um template.

## Critérios de aceitação
### CA-01
Dado que uma pessoa abra ou inspecione o projeto,
Quando veja o nome do projeto ou do aplicativo,
Então a identidade apresentada deve ser Henrik Star Wars Demo, sem identificadores de produto que ainda indiquem o template anterior.

### CA-02
Dado que o aplicativo seja compilado,
Quando seus componentes forem identificados,
Então o namespace e o identificador do aplicativo devem ser `software.henrik.starwarsdemo`.

### CA-03
Dado que uma pessoa consulte a documentação ou os registros SDD existentes,
Quando encontre referências à identidade deste projeto,
Então elas devem refletir o demo Henrik Star Wars, preservando inalterados os usos genéricos de templates e instruções de processo.

### CA-04
Dado que o projeto seja entregue como base para outro repositório,
Quando a renomeação e a validação forem concluídas,
Então os metadados Git locais devem ser removidos sem apagar ou descartar os arquivos do projeto.

## Regras de negócio
- RN-01: A identidade oficial do projeto é `henrik-starwars-demo`; o nome de apresentação é Henrik Star Wars Demo.
- RN-02: O pacote e identificador do aplicativo são `software.henrik.starwarsdemo`.
- RN-03: O comportamento Star Wars e o destino da funcionalidade de notas serão definidos após clarificação; outras alterações funcionais permanecem fora do escopo.
- RN-04: A remoção do Git deve preservar os arquivos da árvore de trabalho; apenas os metadados locais de controle de versão serão removidos.
- RN-05: O termo template permanece quando descreve modelos ou procedimentos genéricos, e não a identidade atual do projeto.

## Exceções e erros esperados
- EX-01: Se a validação revelar referências antigas que façam parte de modelos ou procedimentos genéricos, preservá-las; se forem identificadores ativos do projeto, atualizá-las antes de concluir.

## Requisitos não funcionais
- A renomeação deve preservar os requisitos de segurança, acessibilidade e comportamento já existentes.
- A validação deve confirmar a coerência da identidade do projeto e a compilação/testes conforme os comandos do projeto.

## Fora de escopo
- Implementar funcionalidades diferentes do recorte Star Wars que será definido na clarificação.
- Alterar dependências, permissões, dados persistidos, schemas ou migrações.
- Renomear os modelos genéricos de SDD ou as instruções de processo.
- Excluir ou alterar arquivos da árvore de trabalho que não sejam necessários à renomeação.

## Entidades conceituais
- Projeto Henrik Star Wars Demo: base Android identificada pelo nome `henrik-starwars-demo`.
- Aplicativo Henrik Star Wars Demo: aplicativo identificado pelo pacote `software.henrik.starwarsdemo`.
- Metadados Git locais: histórico e configuração de controle de versão armazenados na pasta `.git`.

## Perguntas abertas
- Qual conteúdo Star Wars será exibido, qual será sua fonte de dados e quais interações serão oferecidas?
- A funcionalidade de notas existente será substituída ou preservada?

## Decisões e dúvidas resolvidas
- D-01: Pacote e identificador do aplicativo confirmados pelo solicitante como `software.henrik.starwarsdemo`.
- D-02: Criar esta spec como mudança 003 e atualizar também as referências históricas nas specs 001/002 e seus planos, tarefas e verificações.
- D-03: Preservar referências genéricas a templates nos modelos e instruções SDD.
- D-04: Remover `.git` ao final; preservar as alterações locais preexistentes na árvore de trabalho.
- D-05: A pasta de trabalho já tem o nome `henrik-starwars-demo`; não é necessário renomeá-la.
- D-06: O solicitante ampliou o escopo para incluir um demo Star Wars funcional; requisitos de produto ainda aguardam clarificação.