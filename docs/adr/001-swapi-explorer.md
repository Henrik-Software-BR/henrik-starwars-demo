# ADR 001: SWAPI Explorer offline-first

- **Status:** Aceito
- **Data:** 2026-12-30
- **Fonte de requisitos:** [`specs/spec.md`](../../specs/spec.md)

## Contexto

O scaffold Android continha uma feature de Notes, enquanto o produto aprovado é um explorador de Pessoas, Filmes e Planetas da SWAPI. O app precisa funcionar com conectividade instável, manter favoritos locais, resolver relações sob demanda e permitir evolução incremental do banco sem perder dados SWAPI. As decisões funcionais estão registradas em D-01..D-31 na spec.

O aplicativo é uma demonstração de portfólio sem finalidade comercial, desenvolvida pela Henrik Software (https://henrik.software) sob supervisão do desenvolvedor Ivam Marques (ivam.marques@henrik.software), para apresentar a qualidade de um frontend Android integrado à API de terceiros SWAPI (https://swapi.dev). A SWAPI é responsável pelo serviço e pelos dados que disponibiliza; os direitos dos conteúdos de Star Wars permanecem com os respectivos titulares.

## Decisões

1. **Room é a fonte única de verdade.** A UI observa entidades persistidas; respostas HTTP não são exibidas diretamente. Páginas normais usam `page_state` e TTL de 24 horas. Refresh explícito força atualização, e offline usa cache marcado como desatualizado sem chamar a rede.
2. **Busca usa entidades canônicas.** Resultados remotos fazem upsert em Pessoas, Filmes e Planetas; não criam nem alteram `page_state` e preservam a associação `page` já existente. Entidades obtidas somente por busca têm `page = null`; frescor usa `fetchedAt` e TTL de 24 horas, sem expurgo automático.
3. **Favoritos são locais e independentes.** A tabela `favorite` é a única fonte do estado de favorito. A navegação tem quatro abas: Pessoas, Filmes, Planetas e Favoritos.
4. **A integração SWAPI é somente leitura.** `swapi.dev` é primário e `swapi.info` é fallback apenas para falha de conexão, timeout ou HTTP 5xx; 4xx não aciona fallback. Uma nova chamada sempre começa no primário. O cliente limita chamadas concorrentes a uma, com timeout de conexão de 15 s e leitura de 20 s.
5. **Migrations Room são explícitas.** A v1→v2 adiciona as tabelas SWAPI e mantém `notes` durante a transição. Após a retirada dos consumidores Notes, v2→v3 remove somente `notes`; schemas v1/v2/v3 são exportados e versionados. `fallbackToDestructiveMigration()` não é usado.
6. **Baseline de plataforma e identidade.** `compileSdk`/`targetSdk` permanecem em 35, `minSdk` em 24 e `applicationId`/namespace em `software.henrik.starwarsdemo`. As versões AndroidX/Compose e OkHttp foram alinhadas a artefatos compatíveis com SDK 35; Kotlin 2.5.0 mantém metadata correspondente na configuração KSP conforme AD-20. O ID substitui a identidade do scaffold `software.henrik.template` e não migra automaticamente dados da instalação anterior.
7. **Sem autenticação nem imagens remotas.** A SWAPI é pública; não há tokens nem segredo. Avatares usam iniciais e uma paleta Material 3 indexada pelo hash do nome, sem serviço de imagem.

## Consequências

- O app pode mostrar cache e favoritos sem depender de disponibilidade da SWAPI; a complexidade de persistência e migration é maior que em uma implementação de rede direta.
- O Android identifica `software.henrik.starwarsdemo` como um app distinto de `software.henrik.template`; dados da instalação antiga não são transferidos automaticamente.
- Busca e detalhes persistem os recursos antes de apresentá-los, o que mantém consistência offline. A serialização global de requests pode aumentar a latência de busca, mas permite cumprir o limite de concorrência.
- Favoritos não são apagados por refresh de páginas; a remoção aprovada de Notes locais ocorre na migration v2→v3.
- As decisões e critérios de aceite permanecem rastreáveis na spec e no plano técnico.

## Alternativas rejeitadas

- **Renderizar respostas Retrofit diretamente:** rejeitado por quebrar Room como SSOT e impedir comportamento offline consistente.
- **Duplicar favorito em cada entidade:** rejeitado por criar duas fontes de verdade.
- **Usar fallback destrutivo do Room:** rejeitado por risco de perda de dados.
- **Elevar `compileSdk` para satisfazer versões AndroidX/Compose mais novas:** rejeitado; versões compatíveis foram fixadas para preservar o baseline 35.