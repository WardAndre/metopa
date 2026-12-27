# Metopa — Arquitetura

Documentação da arquitetura do backend do Metopa, incluindo organização modular, responsabilidades dos módulos, comunicação entre domínios, persistência, descoberta pública, moderação administrativa, segurança, concorrência, consistência entre PostgreSQL e filesystem, reconciliação de arquivos órfãos e integração com o frontend.

O documento descreve as decisões adotadas durante o desenvolvimento do MVP, as garantias oferecidas pela implementação atual e suas limitações conhecidas.

## 1. Visão geral

O Metopa é uma plataforma para publicação, descoberta e leitura de quadrinhos, mangás, graphic novels, webtoons e outros formatos de narrativa visual.

O backend é implementado em Java 25 com Spring Boot 4.1.1 e Spring Modulith 2.1.1.

A arquitetura utiliza um **monólito modular**: uma única aplicação executável, organizada em módulos com responsabilidades e fronteiras explícitas.

A infraestrutura do MVP é executada localmente, sem dependência obrigatória de serviços cloud pagos.

### Principais componentes

| Componente | Tecnologia | Responsabilidade |
|------------|------------|------------------|
| Aplicação | Java 25 / Spring Boot 4.1.1 | Execução do backend |
| Modularidade | Spring Modulith 2.1.1 | Organização e verificação das fronteiras entre módulos |
| HTTP | Spring Web MVC / Tomcat embarcado 11.0.24 | Exposição dos endpoints e processamento HTTP servlet |
| Segurança | Spring Security | Sessões, autenticação, autorização, CSRF e respostas de segurança |
| Codificação de senhas | Spring Security Crypto 7.1.1 / Bouncy Castle 1.87 (`bcprov-jdk18on`) | Argon2id para novas senhas e verificação dos hashes BCrypt legados |
| Validação | Bean Validation | Validação dos contratos de entrada |
| Persistência | Spring Data JPA / Hibernate | Mapeamento e acesso aos dados relacionais |
| Banco de dados | PostgreSQL 18.6 | Persistência, integridade e consultas públicas |
| Migrações | Flyway | Evolução versionada do schema |
| Armazenamento binário | Filesystem local | Armazenamento físico de páginas e capas |
| Infraestrutura local | Docker Compose | Execução do PostgreSQL |
| Build | Maven Wrapper | Compilação, execução, testes e empacotamento |
| Integração contínua | GitHub Actions | Validação automatizada do backend |

O backend inclui os domínios de identidade, catálogo, publicação, biblioteca, leitura, armazenamento binário, moderação administrativa e reconciliação de arquivos órfãos.

O escopo funcional planejado para o backend MVP foi concluído e integrado à branch `main` em 28 de novembro de 2026.

A conclusão dessa etapa está registrada pela tag anotada:

```text
backend-mvp-v0.1.0
```

A tag referencia o commit `4bfc47e`, correspondente ao merge do Pull Request #40.

O marco possui 495 testes automatizados aprovados.

A evolução posterior do backend inclui ajustes identificados durante a implementação e integração real do frontend.

A correção das respostas HTTP de segurança foi integrada à `main` em 15 de dezembro de 2026 pelo Pull Request #41, merge commit `2c9134e`, com 504 testes aprovados e sucesso no CI pré-merge e pós-merge. Ela está registrada na tag `backend-mvp-v0.1.1`.

Durante a revisão do contrato de cadastro no frontend, a branch `fix/password-encoding` foi criada para corrigir a incompatibilidade entre a política de senhas e o limite de 72 bytes do BCrypt. A correção adota Argon2id como algoritmo padrão de novas credenciais, preserva a verificação de hashes BCrypt legados e foi validada localmente em 21 de dezembro de 2026 com 522 testes aprovados, execução do JAR, requisições reais, verificação da persistência e medições de latência. Foi integrada em 22 de dezembro de 2026 pelo PR #42 (merge commit `61c312a`), após validação pré-merge e pós-merge, e está registrada na tag `backend-mvp-v0.1.2`.

Durante a validação operacional do cadastro e da autenticação pelo frontend, foi identificada a ausência de um atributo SameSite explícito no cookie de sessão, sem evidência de comprometimento da sessão ou bypass de CSRF. A branch `fix/session-cookie-samesite` explicitou a política `SameSite=Lax` mediante configuração nativa do Spring Boot, mantendo HttpOnly, a rotação e a invalidação da sessão, CSRF e autorização. Em 25 de dezembro de 2026, a validação local totalizou 524 testes aprovados; a correção também foi validada com o JAR executável e a integração real com o frontend. Foi integrada em 26 de dezembro de 2026 pelo PR #43 (merge commit `0f14fdf`), com CI pré-merge e pós-merge bem-sucedidas. A referência `backend-mvp-v0.1.3` foi publicada na mesma data.

Durante a verificação do contrato de autorização para a branch `feature/protected-navigation` do frontend, foi identificada a necessidade de disponibilizar os papéis efetivos da autenticação atual. A branch `feature/current-user-roles` estende de forma aditiva a resposta de `GET /api/auth/me`, preservando `username` e acrescentando o campo `roles`. A extensão permite que o frontend represente a navegação de acordo com as autoridades existentes, sem transferir a responsabilidade pela autorização ao cliente.

Em 26 de dezembro de 2026, a extensão foi validada localmente com 530 testes aprovados e através do JAR executável, com sessões independentes de usuário regular e administrador. A implementação e os testes estão registrados no commit `da2674e`.

As correções e a extensão preservam a estrutura modular, o modelo de persistência e os mecanismos existentes de autenticação por sessão e autorização. As tags `backend-mvp-v0.1.0`, `backend-mvp-v0.1.1`, `backend-mvp-v0.1.2` e `backend-mvp-v0.1.3` permanecem preservadas. A última referência publicada é `backend-mvp-v0.1.3`. A nova referência `backend-mvp-v0.1.4` está planejada para após a revisão documental, a aprovação do Pull Request, o merge protegido e a validação pós-merge.

### Organização dos repositórios

O Metopa utiliza uma organização baseada em repositórios independentes:

| Repositório | Responsabilidade |
|-------------|------------------|
| [metopa](https://github.com/WardAndre/metopa) | Backend, regras de negócio, persistência, segurança e API HTTP |
| [metopa-frontend](https://github.com/WardAndre/metopa-frontend) | Interface, navegação e integração com a API |

O frontend utiliza React, TypeScript e Vite, com arquitetura SPA baseada em renderização no cliente.

A API HTTP constitui a fronteira entre as aplicações.

Os repositórios possuem documentação, testes, integração contínua e ciclos de versionamento independentes.

A separação dos repositórios não modifica a decisão de implementar o backend como um monólito modular.

## 2. Decisão arquitetural: monólito modular

O Metopa utiliza Spring Modulith para manter os domínios organizados dentro de uma única aplicação.

Essa escolha permite:

- desenvolver o MVP sem infraestrutura distribuída;
- manter uma única aplicação de backend para execução e deployment;
- estabelecer responsabilidades claras entre módulos;
- reduzir o acoplamento entre domínios;
- realizar testes de integração sem introduzir comunicação entre serviços;
- utilizar transações locais para coordenar operações entre módulos;
- evoluir a arquitetura conforme surgirem necessidades concretas.

O uso de um monólito modular não elimina a necessidade de definir fronteiras arquiteturais.

As dependências entre módulos Java são verificadas por testes utilizando Spring Modulith.

O projeto mantém:

```text
spring-modulith-starter-core
spring-modulith-runtime
spring-modulith-starter-test
```

O `spring-modulith-starter-jpa` foi removido porque a aplicação não utiliza o registro persistente de publicação de eventos do Modulith.

Sua configuração introduzia uma dependência de uma tabela de eventos inexistente (`event_publication`), observada durante o encerramento do CLI.

Essa decisão não remove a persistência de domínio baseada em Spring Data JPA / Hibernate nem a verificação das fronteiras modulares.

Caso o projeto passe a depender de publicação durável de eventos, a configuração e as migrations necessárias deverão ser avaliadas explicitamente.

### Por que não microsserviços?

Nesta fase, não existem requisitos demonstrados que justifiquem a complexidade operacional de múltiplos serviços independentes.

Microsserviços acrescentariam preocupações como:

- comunicação distribuída;
- observabilidade;
- deployment individual;
- consistência eventual;
- tolerância a falhas distribuídas;
- infraestrutura adicional.

O monólito modular permite priorizar as regras de negócio e a estabilidade do MVP.

A arquitetura pode evoluir no futuro, mas não pressupõe a extração obrigatória dos módulos em serviços separados.

### Transações entre módulos

Os módulos compartilham a mesma aplicação e o mesmo banco PostgreSQL.

Isso permite coordenar operações relacionadas por meio de transações Spring.

Por exemplo, a resolução administrativa de uma denúncia pode envolver:

- alteração do estado da denúncia em `moderation`;
- alteração da visibilidade da obra em `catalog`;
- persistência da auditoria em `moderation`.

Quando essas operações participam da mesma transação, uma falha pode provocar o rollback das alterações relacionais.

Essa garantia não se estende automaticamente ao filesystem, que utiliza mecanismos específicos de compensação.

### Fronteira HTTP

A API HTTP constitui a camada de entrada das operações realizadas pelo frontend e por outros clientes.

As responsabilidades dessa camada incluem:

- interpretação das requisições;
- validação dos contratos de entrada;
- identificação do usuário autenticado;
- aplicação dos mecanismos de segurança;
- encaminhamento das operações aos serviços responsáveis;
- representação dos resultados através de respostas HTTP.

As regras de negócio permanecem nos respectivos módulos.

O frontend não acessa diretamente repositories, entidades JPA, banco de dados ou caminhos físicos do armazenamento.

## 3. Organização modular

Os módulos atuais estão organizados sob o pacote principal `metopa`:

```text
metopa
├── identity
├── catalog
├── publication
├── library
├── reading
├── media
├── moderation
└── reconciliation
```

Cada módulo concentra responsabilidades pertencentes ao seu domínio.

### 3.1. Identity

Responsável por contas de usuários, autenticação e papéis de acesso.

Principais funcionalidades:

- criação de contas;
- normalização de username e e-mail;
- validação dos dados;
- unicidade de username e e-mail;
- identificação de usuários por UUID;
- codificação de novas senhas utilizando Argon2id e verificação de hashes BCrypt legados;
- preservação da política de comprimento e da representação original das senhas;
- autenticação baseada em sessão HTTP;
- integração com o gerenciamento de cookies de sessão, com HttpOnly e SameSite=Lax;
- login e logout;
- consulta do usuário autenticado e representação dos seus papéis efetivos;
- integração com Spring Security;
- proteção CSRF;
- disponibilização do token CSRF;
- definição dos papéis `USER` e `ADMIN`;
- disponibilização das autoridades de acesso ao Spring Security;
- configuração das regras de acesso HTTP;
- tratamento estruturado das falhas de autenticação e autorização.

O domínio utiliza `AccountRole` para representar o papel persistido de uma conta. O cadastro público cria contas com o papel `USER`.

O papel `ADMIN` é utilizado para autorizar operações administrativas de moderação.

`IdentityUserDetailsService` traduz o papel persistido nas autoridades efetivas utilizadas pelo Spring Security: uma conta `USER` recebe `ROLE_USER`; uma conta `ADMIN` recebe `ROLE_USER` e `ROLE_ADMIN`.

A resposta HTTP do usuário atual apresenta os papéis públicos correspondentes às autoridades efetivas, sem o prefixo interno `ROLE_`. A representação é derivada da autenticação atual, não de uma nova leitura do papel no banco. A distinção entre papel persistido, autoridades e representação pública está descrita na seção 11.4.

A identidade autenticada é obtida pela aplicação e utilizada nas operações que precisam reconhecer o usuário.

O cliente não deve fornecer diretamente o identificador do administrador responsável por uma ação de moderação.

As regras de autenticação não devem ser duplicadas nos módulos de catálogo, publicação, biblioteca ou moderação.

#### Organização da segurança

Os componentes de segurança estão distribuídos principalmente entre:

```text
identity
├── internal
│   ├── AccountRole
│   ├── IdentityUserDetailsService
│   ├── SecurityConfiguration
│   ├── UserAccount
│   └── UserAccountRepository
└── web
    ├── AuthenticationController
    ├── CsrfController
    ├── CurrentUserResponse
    └── WebSecurityConfiguration
```

`SecurityConfiguration` disponibiliza os componentes necessários à autenticação, incluindo `PasswordEncoder` e `AuthenticationProvider`. O encoder é configurado como `DelegatingPasswordEncoder`, com identificador padrão `argon2` e suporte ao identificador legado `bcrypt`.

`CreateUserCommand` declara a política de validação do cadastro e normaliza os campos de identificação, preservando a senha original. `IdentityService` depende da interface `PasswordEncoder`, não de um algoritmo concreto, e persiste somente o hash através de `UserAccount` e seu repositório.

`IdentityUserDetailsService` fornece ao Spring Security as informações necessárias sobre a conta autenticada, incluindo o hash persistido para verificação pelo encoder correspondente. A escolha do algoritmo não pertence aos módulos consumidores de identidade nem ao frontend.

`WebSecurityConfiguration` configura a cadeia de filtros HTTP, as regras de acesso e os handlers das respostas de segurança.

`AuthenticationController` disponibiliza a consulta da identidade autenticada e converte as autoridades do objeto `Authentication` em papéis reconhecidos pelo contrato HTTP.

`CurrentUserResponse` representa a resposta pública composta por `username` e `roles`. A camada web não precisa consultar `UserAccountRepository` nem depender diretamente do enum interno `AccountRole` para produzir essa resposta.

`CsrfController` disponibiliza as informações necessárias ao envio do token CSRF.

O processamento de login e logout utiliza os mecanismos do Spring Security.

A política SameSite do cookie servlet é configurada pelo Spring Boot em `src/main/resources/application.properties`, sem introduzir um componente adicional no módulo `identity`. O Tomcat embarcado aplica a política ao cookie de sessão, preservando a cadeia de filtros e os mecanismos de rotação e invalidação já utilizados pelo Spring Security.

A configuração HTTP é condicionada à execução web servlet. Isso permite utilizar componentes não web do módulo `identity` durante a execução do CLI de reconciliação, sem inicializar a cadeia de filtros HTTP.

#### Tratamento das respostas de segurança

A configuração HTTP utiliza handlers específicos para representar as falhas de segurança:

- `AuthenticationEntryPoint`;
- authentication failure handler;
- `AccessDeniedHandler`.

Esses handlers utilizam o mecanismo compartilhado `writeProblem` para produzir respostas estruturadas.

O tratamento direto de acesso negado preserva respostas `403 Forbidden`, evitando que um processamento secundário de `/error` altere o status original da rejeição.

A correção pertence à camada de integração HTTP com Spring Security e não introduz novas regras de domínio no módulo `identity`.

Os detalhes dessa decisão estão descritos na seção 11.

### 3.2. Catalog

Responsável pelas obras, seus metadados e seu estado de visibilidade.

Principais funcionalidades:

- criação e atualização de obras;
- associação da obra ao proprietário autenticado;
- consulta de gerenciamento das obras do criador;
- definição do formato da obra;
- direção de leitura e modo de apresentação;
- descrição e título;
- associação de gêneros;
- definição, substituição, remoção e leitura de capas;
- remoção idempotente de capas;
- compensação de arquivos de capas em commits e rollbacks;
- exclusão física de capas após operações confirmadas;
- exclusão de obras sem installments;
- rejeição da exclusão de obras com installments;
- coordenação de operações concorrentes por bloqueio pessimista;
- coordenação da criação de installments com a exclusão de obras;
- controle da visibilidade `PUBLIC` e `RESTRICTED`;
- restrição administrativa de obras;
- restauração administrativa de obras;
- exposição de informações da obra para outros módulos através de APIs públicas do módulo.

A propriedade de uma obra pertence ao domínio `catalog`.

Outros módulos não devem modificar diretamente suas entidades ou acessar livremente seus repositories.

Quando `publication` precisa validar a propriedade de uma obra, utiliza uma API disponibilizada por `catalog`.

Um exemplo é `CatalogService.findWork()`, que fornece uma referência da obra com as informações necessárias à operação.

Para a criação de installments, o catálogo disponibiliza `CatalogService.findWorkForInstallmentCreation()`, responsável por adquirir bloqueio pessimista na obra dentro de uma transação existente.

A exclusão de obras é coordenada por `CatalogService.deleteWork()`.

O módulo define o contrato `WorkDeletionGuard`, utilizado para verificar se existem installments antes de permitir a exclusão.

A implementação concreta desse contrato pertence a `publication`.

Essa separação permite que o catálogo aplique sua regra de exclusão sem acessar diretamente os repositories internos de publicação.

#### Visibilidade das obras

A entidade `Work` possui um estado de visibilidade representado por `WorkVisibility`.

Estados:

```text
PUBLIC
RESTRICTED
```

A visibilidade é independente da publicação dos installments.

Uma obra `PUBLIC` pode participar da descoberta quando possui conteúdo publicado.

Uma obra `RESTRICTED` permanece persistida, mas não deve ser disponibilizada nos endpoints públicos.

As transições são realizadas através do domínio `catalog`.

Operações disponibilizadas por `CatalogService`:

```text
restrictWork(UUID workId)
restoreWork(UUID workId)
hasPublicVisibility(UUID workId)
```

As operações de restrição e restauração localizam a obra utilizando bloqueio pessimista e delegam a alteração de estado à entidade `Work`.

A entidade mantém as regras de transição através de:

```text
restrictVisibility()
restoreVisibility()
```

O módulo `moderation` solicita essas operações através de `CatalogService`.

Ele não altera diretamente a entidade JPA `Work`.

A restrição não exclui os registros ou arquivos associados à obra.

Para a reconciliação, `CatalogService.findReferencedCoverStorageKeys()` disponibiliza as chaves de todas as capas referenciadas, sem aplicar filtros de visibilidade ou publicação.

O repository interno consulta somente as chaves não nulas.

### 3.3. Publication

Responsável pelo conteúdo publicado nas obras e pela descoberta pública.

O módulo administra installments e páginas.

Um installment pode representar:

```text
CHAPTER
ISSUE
EPISODE
STRIP
```

Estados:

```text
DRAFT
PUBLISHED
```

Responsabilidades principais:

- criação de installments;
- atualização de installments em `DRAFT`;
- exclusão de installments em `DRAFT`;
- upload de páginas;
- exclusão e reordenação de páginas;
- publicação de installments;
- validação das regras de imutabilidade;
- consulta de gerenciamento para o proprietário;
- leitura pública do conteúdo publicado;
- descoberta pública de obras;
- busca parcial por título;
- filtragem por gênero;
- combinação de filtros de título e gênero;
- paginação, contagem e ordenação;
- verificação da visibilidade pública;
- bloqueio de acesso público a obras restritas;
- coordenação transacional com arquivos binários;
- implementação do contrato utilizado na exclusão de obras;
- utilização do bloqueio da obra durante a criação de installments.

Operações sobre installments publicados não podem alterar seus metadados ou páginas no MVP.

A classe `PublicationWorkDeletionGuard`, localizada em `publication.internal`, implementa o contrato `WorkDeletionGuard`, definido por `catalog`.

Essa implementação consulta `InstallmentRepository.existsByWorkId()`.

O repository permanece encapsulado em `publication.internal`.

Para a reconciliação, `PublicationService.findReferencedPageStorageKeys()` disponibiliza as chaves de todas as páginas persistidas, incluindo páginas de installments `DRAFT` e `PUBLISHED`, de obras públicas ou restritas.

O acesso ao `PageRepository` continua encapsulado em `publication`.

#### Responsabilidade pela descoberta pública

A descoberta pública é coordenada por `publication` porque a disponibilidade de uma obra depende da existência de conteúdo publicado.

O `PublicationService` utiliza `InstallmentRepository` para identificar as obras elegíveis para descoberta.

Depois de selecionar os identificadores, utiliza `CatalogService.findWorkSummary()` para recuperar os metadados necessários à resposta.

A implementação estabelece as seguintes responsabilidades:

- `publication` determina a elegibilidade de publicação;
- `catalog` mantém os metadados e a visibilidade;
- o controller expõe os resultados HTTP.

A descoberta precisa satisfazer simultaneamente as condições:

```text
Installment.status = PUBLISHED
Work.visibility = PUBLIC
```

A implementação utiliza consultas SQL nativas que acessam tabelas pertencentes a módulos diferentes.

Essa dependência relacional é uma decisão arquitetural explícita do MVP.

### 3.4. Library

Responsável pela biblioteca pessoal dos usuários.

Principais funcionalidades:

- inclusão de obras na biblioteca;
- prevenção de entradas duplicadas;
- listagem das obras adicionadas;
- isolamento por usuário;
- remoção idempotente de entradas;
- restrição das operações de inclusão a obras com conteúdo publicado.

A biblioteca não é responsável pela publicação ou moderação do conteúdo.

Sua responsabilidade é registrar a relação entre um usuário e as obras que ele adicionou.

A migration V10 introduziu uma foreign key entre `library_entry.work_id` e `work.id`, utilizando `ON DELETE CASCADE`.

Com isso, a exclusão de uma obra remove automaticamente suas referências de biblioteca.

A restrição administrativa de visibilidade não corresponde à exclusão da obra.

Consequentemente, uma restrição não deve ser confundida com uma operação de limpeza das entradas existentes de biblioteca.

### 3.5. Reading

Responsável pelo progresso de leitura.

Principais funcionalidades:

- registro da página atual;
- identificação da obra e do installment a partir da página;
- uma posição de leitura por usuário e obra;
- atualização do progresso existente;
- consulta da última posição registrada;
- validação de conteúdo publicado;
- bloqueio de criação e atualização de progresso em obras restritas.

O progresso de leitura é independente da biblioteca pessoal.

Uma obra não precisa estar adicionada à biblioteca para que seu progresso seja registrado.

A migration V10 introduziu uma foreign key entre `reading_progress.work_id` e `work.id`, utilizando `ON DELETE CASCADE`.

Essa restrição impede que referências permaneçam associadas a obras excluídas.

A moderação não utiliza exclusão física como mecanismo de restrição.

Portanto, o progresso de leitura existente permanece persistido quando uma obra recebe visibilidade `RESTRICTED`.

Novas atualizações de progresso são bloqueadas enquanto a obra estiver restrita.

### 3.6. Media

Responsável pela abstração de armazenamento de arquivos binários.

O módulo disponibiliza a interface `BinaryStorage`.

Principais operações:

- armazenar conteúdo binário;
- gerar internamente uma chave de armazenamento;
- recuperar conteúdo pela chave;
- excluir conteúdo;
- tratar de forma idempotente a exclusão de arquivos inexistentes;
- validar chaves e caminhos utilizados pelas operações de armazenamento;
- listar arquivos regulares gerenciados através de `listKeys()`, sem seguir links simbólicos;
- coordenar uploads e reconciliação por meio de `StorageOperationGuard`.

A implementação atual utiliza o filesystem local.

Páginas e capas compartilham essa abstração.

O módulo `media` não decide:

- se um installment pode ser publicado;
- se uma página pode ser excluída;
- se um usuário é proprietário de uma obra;
- se uma obra pode ser excluída;
- se uma obra deve ser restringida por moderação.

Essas regras pertencem aos módulos responsáveis pelos respectivos domínios.

O módulo `media` permanece responsável pelas operações de armazenamento físico e pelo mecanismo de coordenação de acesso ao storage.

Não determina quais chaves possuem referências de domínio nem decide quais arquivos são órfãos.

### 3.7. Moderation

Responsável pelo registro de denúncias, análise administrativa, resolução de violações, restrição e restauração de obras e auditoria.

A moderação mínima está implementada no backend MVP.

Principais funcionalidades:

- registro de denúncias relacionadas a obras;
- validação da existência da obra denunciada;
- consulta administrativa paginada de denúncias;
- filtragem por status;
- início de análise administrativa;
- resolução sem violação;
- resolução com restrição de obra;
- restauração de obra restringida;
- validação das transições permitidas;
- persistência de justificativas administrativas;
- auditoria das ações;
- coordenação transacional com `catalog`;
- controle de concorrência com bloqueio pessimista.

#### Organização interna

O módulo contém contratos públicos, serviços, entidades internas, repositories e controllers HTTP.

Componentes principais:

```text
moderation
├── CreateReportCommand
├── ModerationDecision
├── ModerationReportSummary
├── ModerationService
├── ReportReason
├── ReportStatus
├── internal
│   ├── ModerationReport
│   ├── ModerationReportRepository
│   ├── ModerationAuditAction
│   ├── ModerationAuditEntry
│   └── ModerationAuditEntryRepository
└── web
    ├── WorkReportController
    ├── AdminModerationReportController
    ├── ModerationExceptionHandler
    └── contratos HTTP
```

`ModerationService` centraliza a orquestração das operações do domínio.

`ModerationReport` representa a denúncia e suas transições de estado.

`ModerationAuditEntry` representa o histórico das ações administrativas.

Os repositories permanecem em `moderation.internal`.

#### Ciclo de vida da denúncia

Estados:

```text
OPEN
UNDER_REVIEW
RESOLVED
```

Fluxo:

```text
OPEN
  |
  | startReview()
  v
UNDER_REVIEW
  |
  | resolveNoViolation()
  | ou
  | resolveWorkRestriction()
  v
RESOLVED
```

Uma denúncia começa em `OPEN`.

Somente denúncias abertas podem iniciar análise.

A resolução exige uma denúncia em `UNDER_REVIEW`.

Depois de resolvida, a denúncia mantém seu histórico e sua decisão.

#### Decisões

O domínio possui as decisões:

```text
NO_VIOLATION
WORK_RESTRICTED
```

`NO_VIOLATION` resolve a denúncia sem restringir a obra.

`WORK_RESTRICTED` resolve a denúncia e solicita ao catálogo a restrição da visibilidade.

A restauração não representa uma terceira decisão de resolução.

Ela é uma operação administrativa posterior.

#### Auditoria

A auditoria utiliza os eventos:

```text
REVIEW_STARTED
REPORT_RESOLVED
WORK_RESTORED
```

Cada entrada associa a operação à denúncia e ao administrador responsável.

Também registra a justificativa e a data de criação.

A restauração preserva o estado `RESOLVED` e a decisão `WORK_RESTRICTED` da denúncia.

O evento `WORK_RESTORED` registra a alteração administrativa posterior.

Essa abordagem mantém separados:

- o resultado histórico da denúncia;
- a visibilidade atual da obra;
- as ações administrativas executadas.

#### Integração com Catalog

O módulo `moderation` não modifica diretamente `Work`.

As operações de restrição e restauração são delegadas a `CatalogService`.

Isso mantém a responsabilidade da visibilidade dentro do catálogo.

O módulo de moderação coordena a operação completa, incluindo:

- validação da denúncia;
- transição de estado, quando aplicável;
- chamada ao catálogo;
- persistência da auditoria.

#### Autorização

Os endpoints administrativos utilizam o prefixo:

```text
/api/admin/moderation
```

O Spring Security exige `ROLE_ADMIN` para essas operações.

A identificação do administrador é obtida a partir da sessão autenticada.

Essa identidade é utilizada nos registros de auditoria.

O tratamento das falhas de autenticação e autorização HTTP permanece centralizado na configuração de segurança do módulo `identity`.

As regras de transição administrativa e suas respectivas exceções de domínio permanecem em `moderation`.

### 3.8. Reconciliation

Responsável pela identificação e limpeza manual de arquivos binários gerenciados sem referência persistida.

Componentes:

```text
reconciliation
├── OrphanFileReconciliationService
├── OrphanFileReconciliationRunner
└── package-info.java
```

O módulo declara dependências permitidas de `media`, `catalog` e `publication` no `package-info.java`.

| Dependência | Responsabilidade utilizada |
|------------|---------------------------|
| `media` | Inventário, exclusão física e coordenação de acesso ao storage |
| `catalog` | Chaves de capas referenciadas |
| `publication` | Chaves de páginas referenciadas |

O serviço calcula os candidatos a partir das APIs públicas dos módulos, sem acessar seus repositories ou entidades diretamente.

Os estados de visibilidade e publicação não participam do critério de identificação de órfãos.

O runner é ativado somente pelo profile `reconciliation`.

Não há:

- controller HTTP;
- agendamento automático;
- fila persistente de limpeza;
- nova entidade de domínio para essa operação.

A implementação é detalhada na seção 10.9.

## 4. Comunicação entre módulos

As interações entre módulos utilizam interfaces e APIs expostas pelos próprios módulos.

As entidades JPA e repositories são mantidos como detalhes internos.

O projeto evita relacionamentos JPA diretos entre entidades pertencentes a módulos diferentes.

Em seu lugar, utiliza identificadores e referências de domínio.

### Exemplo: criação de uma página

```text
Cliente HTTP
    |
    v
Publication
    |
    | consulta installment
    | valida estado DRAFT
    |
    +----> Catalog
    |      verifica propriedade
    |
    +----> Media
    |      adquire lock compartilhado
    |      armazena arquivo
    |      retorna storageKey
    |
    +----> PostgreSQL
           persiste metadados
```

O módulo `publication` coordena a operação.

O catálogo fornece as informações de propriedade.

O módulo `media` fornece o lock transacional compartilhado e realiza o armazenamento.

O PostgreSQL mantém o registro e a referência.

### Exemplo: exclusão de uma obra

A exclusão de obras exige informações pertencentes ao módulo `publication`.

O catálogo não deve acessar diretamente os repositories internos de publicação.

Para preservar essa separação, utiliza o contrato `WorkDeletionGuard`.

```text
Cliente HTTP
    |
    v
WorkDeletionController
    |
    | identifica usuário
    v
CatalogService.deleteWork()
    |
    | bloqueia Work
    | valida proprietário
    v
WorkDeletionGuard
    ^
    |
PublicationWorkDeletionGuard
    |
    v
InstallmentRepository
    |
    | existsByWorkId(workId)
    v
PostgreSQL
```

O contrato pertence a `catalog`.

A implementação pertence a `publication`.

Essa abordagem permite consultar a existência de installments sem introduzir dependência direta sobre a persistência interna de publicação.

### Exemplo: descoberta pública paginada

Endpoint:

```http
GET /api/works
```

Parâmetros opcionais:

```text
title
genre
page
size
```

Fluxo:

```text
Cliente HTTP
    |
    v
PublishedWorkController
    |
    | recebe filtros
    | valida paginação
    v
PublicationService
    |
    | normaliza title
    | escapa caracteres especiais
    | seleciona consulta
    v
InstallmentRepository
    |
    | filtra PUBLISHED
    | filtra visibilidade PUBLIC
    | aplica título e gênero
    | agrupa por work_id
    | ordena e pagina
    v
PostgreSQL
    |
    | retorna Page<UUID>
    v
PublicationService
    |
    | consulta CatalogService
    | recupera WorkSummary
    | monta PublishedWorkSummary
    v
PublishedWorkController
    |
    | preserva paginação
    v
PublishedWorksPageResponse
```

A paginação é aplicada no PostgreSQL antes da recuperação dos resumos.

O serviço não carrega todas as obras publicadas para paginar a coleção em memória.

### Exemplo: registro de denúncia

```text
Cliente autenticado
    |
    v
WorkReportController
    |
    | identifica usuário
    | valida entrada
    v
ModerationService.createReport()
    |
    +----> CatalogService
    |      valida existência da obra
    |
    +----> ModerationReportRepository
           persiste denúncia OPEN
```

O módulo `moderation` mantém a responsabilidade pela denúncia.

O módulo `catalog` fornece informações sobre a obra.

A denúncia utiliza o identificador da obra, sem estabelecer uma associação JPA direta com `Work`.

### Exemplo: resolução com restrição

A resolução de uma denúncia com `WORK_RESTRICTED` envolve dois módulos de domínio.

```text
Administrador autenticado
    |
    v
Spring Security
    |
    | exige ROLE_ADMIN
    | valida CSRF
    v
AdminModerationReportController
    |
    | obtém adminUserId
    v
ModerationService
    |
    | inicia transação
    | bloqueia denúncia
    | valida UNDER_REVIEW
    |
    +----> ModerationReport
    |      registra decisão
    |      altera para RESOLVED
    |
    +----> CatalogService
    |      restrictWork(workId)
    |          |
    |          v
    |      WorkRepository
    |          |
    |          | bloqueio pessimista
    |          v
    |      Work.restrictVisibility()
    |
    +----> ModerationAuditEntryRepository
           registra REPORT_RESOLVED
    |
    v
Commit ou rollback
```

A operação utiliza uma transação Spring.

A alteração da denúncia, a visibilidade da obra e a auditoria devem ser confirmadas ou revertidas conjuntamente no PostgreSQL.

Se a restrição da obra falhar, a operação não deve deixar uma denúncia resolvida sem a alteração correspondente.

### Exemplo: restauração administrativa

```text
Administrador autenticado
    |
    v
Spring Security
    |
    v
AdminModerationReportController
    |
    v
ModerationService.restoreWork()
    |
    | bloqueia denúncia
    | valida RESOLVED
    | valida WORK_RESTRICTED
    |
    +----> CatalogService
    |      restoreWork(workId)
    |          |
    |          v
    |      Work.restoreVisibility()
    |
    +----> ModerationAuditEntryRepository
           registra WORK_RESTORED
    |
    v
Commit ou rollback
```

A restauração não altera a decisão original da denúncia.

A operação modifica a visibilidade atual da obra e acrescenta um novo registro ao histórico de auditoria.

### Exemplo: rejeição de segurança HTTP

Uma requisição pode ser rejeitada antes de alcançar qualquer serviço de domínio.

```text
Cliente HTTP
    |
    v
Spring Security
    |
    +----> Requisição rejeitada
    |          |
    |          v
    |      Handler de segurança
    |          |
    |          v
    |      Resposta HTTP estruturada
    |
    v
Controller
    |
    v
Serviço de domínio
```

Os handlers de segurança não precisam acessar os serviços de catálogo, publicação, biblioteca ou moderação para produzir respostas de autenticação obrigatória ou acesso negado.

Essa separação evita duplicar o tratamento de falhas de infraestrutura de segurança em cada módulo de negócio.

### Dependência SQL entre módulos

A descoberta pública utiliza consultas SQL nativas executadas por `InstallmentRepository`.

Essas consultas acessam tabelas de dois domínios:

| Tabela | Domínio | Utilização |
|--------|---------|------------|
| `installment` | `publication` | Estado de publicação e ordenação |
| `work` | `catalog` | Identificação, título e visibilidade |
| `work_genre` | `catalog` | Filtragem por gênero |

A consulta utiliza UUIDs para relacionar as tabelas.

Não existe associação JPA direta entre `Installment` e `Work`.

Entretanto, **a ausência de relacionamentos JPA entre módulos não significa ausência de acoplamento relacional**.

As consultas SQL conhecem nomes de tabelas e colunas pertencentes a `catalog`.

O Spring Modulith verifica dependências estruturais entre módulos Java, mas não valida automaticamente dependências SQL entre tabelas.

Esse acoplamento é aceito conscientemente no MVP porque:

- a aplicação utiliza um único PostgreSQL;
- a consulta precisa combinar publicação e visibilidade;
- os filtros precisam ser aplicados antes da paginação;
- a abordagem evita carregar todos os registros em memória;
- não exige infraestrutura de pesquisa adicional.

A decisão deve ser reavaliada caso a evolução dos módulos torne o acoplamento inadequado.

Alternativas futuras incluem modelos de leitura especializados ou mecanismos de projeção.

### Benefícios e limites da separação

A arquitetura mantém os seguintes benefícios:

- regras de domínio próximas de seus responsáveis;
- entidades e repositories internos encapsulados;
- detalhes de armazenamento fora dos contratos HTTP;
- ausência de associações JPA diretas entre módulos;
- verificação automatizada das fronteiras Java;
- dependências expressas por contratos públicos;
- coordenação transacional sem duplicar regras de domínio;
- tratamento centralizado das falhas de segurança HTTP.

A descoberta pública constitui um caso específico de dependência SQL de leitura entre tabelas de módulos distintos.

Esse acoplamento deve permanecer documentado quando o schema evoluir.

## 5. Persistência

O Metopa utiliza PostgreSQL 18.6 como banco de dados relacional.

O acesso aos dados é realizado por Spring Data JPA e Hibernate, complementado por consultas SQL nativas quando necessário.

As entidades possuem identificadores UUID.

### 5.1. Responsabilidade do PostgreSQL

O PostgreSQL armazena:

- contas e papéis de acesso;
- obras e metadados;
- visibilidade das obras;
- gêneros;
- installments;
- metadados das páginas;
- referências das capas;
- entradas de biblioteca;
- progresso de leitura;
- denúncias;
- decisões administrativas;
- registros de auditoria.

O conteúdo binário das imagens não é armazenado diretamente no banco.

O PostgreSQL também executa as consultas de filtragem, contagem, ordenação e paginação da descoberta pública.

### 5.2. Relacionamentos entre módulos

Os relacionamentos que atravessam as fronteiras dos módulos Java são representados por identificadores e contratos.

Por exemplo, um installment mantém o UUID da obra à qual pertence, mas `publication` não manipula diretamente a entidade JPA `Work`.

Da mesma forma, uma denúncia mantém o UUID da obra denunciada, enquanto a validação da obra é delegada ao catálogo.

Essa estratégia preserva o encapsulamento dos módulos Java.

Evitar associações JPA entre módulos não impede que o PostgreSQL utilize foreign keys entre suas tabelas.

A partir da migration V10, o banco reforça os relacionamentos entre obras, installments, biblioteca e progresso.

### 5.3. Integridade dos dados

O PostgreSQL reforça regras de integridade.

Entre as restrições relevantes estão:

- unicidade de tipo e número dos installments dentro da obra;
- unicidade do número de página por installment;
- relacionamentos necessários à consistência;
- exclusão em cascata das páginas de installments removidos;
- impedimento da exclusão de obras com installments;
- exclusão em cascata de referências de biblioteca;
- exclusão em cascata de registros de progresso;
- exclusão em cascata dos gêneros;
- valores válidos para papéis de contas;
- valores válidos para visibilidade;
- valores válidos para decisões de moderação;
- valores válidos para ações de auditoria.

As restrições relacionadas à exclusão de obras são:

| Tabela | Referência | Comportamento |
|--------|------------|---------------|
| `installment` | `work_id → work.id` | `ON DELETE RESTRICT` |
| `library_entry` | `work_id → work.id` | `ON DELETE CASCADE` |
| `reading_progress` | `work_id → work.id` | `ON DELETE CASCADE` |
| `work_genre` | `work_id → work.id` | `ON DELETE CASCADE` |

A restrição de `work_genre` foi introduzida na V9.

As três primeiras foram adicionadas na V10.

A aplicação continua responsável por validar regras de domínio antes de persistir alterações.

As constraints do banco complementam essas validações.

### 5.4. Descoberta pública e consultas paginadas

A descoberta pública utiliza consultas SQL nativas executadas pelo `InstallmentRepository`.

Endpoint:

```http
GET /api/works
```

Filtros disponíveis:

```text
title
genre
page
size
```

#### Elegibilidade

Uma obra somente participa da descoberta quando:

- possui pelo menos um installment `PUBLISHED`;
- possui visibilidade `PUBLIC`.

Obras sem installments ou apenas com installments `DRAFT` não são retornadas.

Obras `RESTRICTED` também são excluídas.

Como uma obra pode possuir vários installments publicados, as consultas agrupam os resultados por `work_id`.

Assim, cada obra aparece uma única vez.

#### Paginação

A descoberta utiliza `Pageable` e retorna `Page<UUID>` na camada de repository.

Parâmetros HTTP:

| Parâmetro | Padrão | Restrição |
|-----------|--------|-----------|
| `page` | `0` | Maior ou igual a zero |
| `size` | `20` | Entre 1 e 50 |

A paginação ocorre no PostgreSQL após os filtros e a ordenação.

A contagem utiliza consultas específicas com `COUNT(DISTINCT i.work_id)`.

Isso evita contabilizar vários installments da mesma obra como resultados independentes.

A resposta contém:

```text
content
page
size
totalElements
totalPages
```

Uma página sem resultados possui `content` vazio.

#### Ordenação

As obras são ordenadas pela atualização mais recente entre seus installments publicados.

Expressão SQL:

```sql
ORDER BY MAX(i.updated_at) DESC, i.work_id ASC
```

O UUID fornece o desempate determinístico.

A ordenação não utiliza a data de atualização dos metadados da obra nem uma pontuação de relevância textual.

#### Busca parcial por título

O filtro `title` permite pesquisar qualquer trecho do título, sem diferenciar maiúsculas e minúsculas.

A implementação utiliza PostgreSQL `ILIKE`.

Exemplo:

```sql
w.title ILIKE :titlePattern ESCAPE '!'
```

O `PublicationService` prepara o valor antes de chamar o repository.

O processamento inclui:

1. tratar `null` ou texto em branco como ausência de filtro;
2. remover espaços das extremidades com `strip()`;
3. escapar `!`;
4. escapar `%` e `_`;
5. adicionar `%` às extremidades para correspondência parcial.

O caractere `!` é utilizado como escape explícito.

Assim, `%` e `_` fornecidos pelo usuário são tratados literalmente.

A implementação não oferece busca avançada, pontuação de relevância ou normalização específica de acentos.

O uso de `ILIKE` não garante equivalência entre termos acentuados e não acentuados.

#### Combinação dos filtros

O repository disponibiliza quatro caminhos principais:

| Filtros | Método |
|---------|--------|
| Nenhum | `findPublishedWorkIds` |
| Apenas gênero | `findPublishedWorkIdsByGenre` |
| Apenas título | `findPublishedWorkIdsByTitle` |
| Título e gênero | `findPublishedWorkIdsByTitleAndGenre` |

Quando título e gênero são informados, os critérios são combinados por `AND`.

A associação de gêneros é verificada por `EXISTS`, evitando duplicações.

Exemplo ilustrativo da consulta combinada com visibilidade:

```sql
SELECT i.work_id
FROM installment i
JOIN work w ON w.id = i.work_id
WHERE i.status = 'PUBLISHED'
  AND w.visibility = 'PUBLIC'
  AND w.title ILIKE :titlePattern ESCAPE '!'
  AND EXISTS (
      SELECT 1
      FROM work_genre wg
      WHERE wg.work_id = i.work_id
        AND wg.genre = :genre
  )
GROUP BY i.work_id
ORDER BY MAX(i.updated_at) DESC, i.work_id ASC
```

A consulta de contagem aplica os mesmos filtros e utiliza `COUNT(DISTINCT i.work_id)`.

A visibilidade precisa ser considerada tanto na seleção dos resultados quanto na contagem.

#### Recuperação dos metadados

Depois de receber a página de UUIDs, o serviço consulta `CatalogService.findWorkSummary()` para recuperar os metadados necessários.

Os dados são convertidos para `PublishedWorkSummary`, preservando a ordem e os metadados da página.

A estratégia limita a recuperação dos resumos às obras selecionadas, mas pode produzir consultas individuais ao catálogo.

Esse padrão apresenta potencial de consultas N+1.

O limite de `size` reduz a quantidade máxima de resumos por requisição, mas não elimina o custo.

O desempenho deverá ser observado conforme o volume aumentar.

#### Decisões para o MVP

A implementação utiliza o PostgreSQL existente.

Não foram introduzidos:

- Elasticsearch;
- infraestrutura externa de pesquisa;
- índices específicos para `ILIKE`;
- mecanismos adicionais de indexação.

Uma evolução possível é avaliar índices com `pg_trgm`, conforme medições reais de desempenho.

A solução atual prioriza simplicidade operacional, correção dos resultados e reaproveitamento da infraestrutura existente.

### 5.5. Persistência da moderação

A moderação utiliza entidades próprias.

`ModerationReport` representa as denúncias e seus estados.

`ModerationAuditEntry` representa os eventos administrativos.

Os registros são persistidos por repositories internos ao módulo.

As decisões de resolução utilizam `ModerationDecision`.

Os eventos de auditoria utilizam `ModerationAuditAction`.

A visibilidade atual permanece no módulo `catalog`, armazenada na entidade `Work`.

Essa separação distingue:

| Informação | Domínio responsável |
|------------|---------------------|
| Denúncia | `moderation` |
| Status da denúncia | `moderation` |
| Decisão administrativa | `moderation` |
| Histórico de auditoria | `moderation` |
| Visibilidade atual da obra | `catalog` |
| Estado de publicação | `publication` |

A restauração modifica a visibilidade, mas preserva a decisão da denúncia.

O banco mantém o histórico da moderação independentemente da disponibilidade pública atual da obra.

### 5.6. Referências de armazenamento para reconciliação

A reconciliação utiliza os registros existentes no PostgreSQL, sem tabela própria de inventário ou de tarefas pendentes.

Os serviços de domínio fornecem listas de chaves por consultas de leitura:

| API do módulo | Origem |
|---------------|--------|
| `CatalogService.findReferencedCoverStorageKeys()` | `Work.coverStorageKey`, quando não nula |
| `PublicationService.findReferencedPageStorageKeys()` | `Page.storageKey` |

As consultas abrangem todas as referências, sem limitar os resultados a obras públicas ou installments publicados.

O serviço de reconciliação reúne as chaves em um conjunto para verificar a existência de referências a cada arquivo gerenciado.

## 6. Migrations

O Flyway é responsável pelo versionamento do schema PostgreSQL.

Arquivos:

```text
src/main/resources/db/migration/
```

As migrations existentes são:

```text
V1__create_user_account.sql
V2__add_password_to_user_account.sql
V3__create_work.sql
V4__create_installment.sql
V5__create_installment_page.sql
V6__create_library_entry.sql
V7__create_reading_progress.sql
V8__add_work_cover.sql
V9__create_work_genre.sql
V10__add_work_reference_constraints.sql
V11__create_moderation_report.sql
V12__add_user_account_role.sql
V13__create_moderation_audit_entry.sql
V14__add_moderation_report_decision.sql
V15__extend_moderation_resolution_constraints.sql
V16__add_work_visibility.sql
V17__allow_work_restricted_moderation_decision.sql
V18__allow_work_restored_moderation_audit_action.sql
```

### Migration V10 — Integridade referencial

A V10 introduziu foreign keys entre obras e registros dependentes.

As principais regras são:

- `ON DELETE RESTRICT` para installments;
- `ON DELETE CASCADE` para biblioteca;
- `ON DELETE CASCADE` para progresso.

A associação de gêneros já utilizava `ON DELETE CASCADE` desde a V9.

Essas restrições impedem a exclusão de obras com installments e preservam a integridade das referências.

### Migrations V11–V15 — Moderação e papéis

As migrations V11–V15 introduziram a base relacional da moderação:

| Migration | Responsabilidade |
|-----------|------------------|
| V11 | Criação da estrutura de denúncias |
| V12 | Inclusão do papel de acesso nas contas |
| V13 | Criação da auditoria administrativa |
| V14 | Inclusão das decisões de moderação |
| V15 | Ampliação das constraints de resolução |

Essas alterações permitem persistir denúncias, estados, decisões e histórico de ações administrativas.

### Migration V16 — Visibilidade de obras

A V16 introduziu o estado de visibilidade na entidade persistida `Work`.

Valores:

```text
PUBLIC
RESTRICTED
```

A visibilidade é armazenada independentemente do estado de publicação dos installments.

A aplicação passa a considerar essa informação nas operações públicas de descoberta e leitura.

### Migration V17 — Decisão de restrição

A V17 ampliou a constraint das decisões de moderação para permitir:

```text
WORK_RESTRICTED
```

Essa decisão permite resolver uma denúncia e restringir a obra associada.

### Migration V18 — Auditoria de restauração

A V18 ampliou a constraint de auditoria para permitir:

```text
WORK_RESTORED
```

Esse evento registra a restauração administrativa de uma obra.

A ação não substitui a decisão original da denúncia.

### Reconciliação e versão do schema

A reconciliação reutiliza as referências de capas e páginas existentes e os advisory locks nativos do PostgreSQL.

Não foi necessária uma migration V19.

### Correção das respostas de segurança

A correção das respostas HTTP de segurança não modifica:

- entidades persistidas;
- estrutura de contas;
- papéis de acesso;
- armazenamento de senhas;
- referências entre módulos;
- constraints do PostgreSQL.

A alteração pertence à configuração HTTP do Spring Security.

Não foram introduzidas novas migrations.

### Correção da codificação de senhas

A migration V2, `V2__add_password_to_user_account.sql`, define a coluna `user_account.password_hash` como `VARCHAR(255) NOT NULL`. O mapeamento de `UserAccount` mantém o mesmo limite.

A validação operacional no PostgreSQL confirmou que os hashes Argon2id da configuração adotada possuem 105 caracteres, incluindo o prefixo `{argon2}`. Os hashes BCrypt existentes possuem 68 caracteres com o prefixo `{bcrypt}`.

Ambos cabem na coluna atual. A correção não exige migration, conversão dos hashes existentes ou alteração das constraints e das entidades de persistência.

O schema permanece na versão V18.

### Política de cookies de sessão

A correção da política SameSite pertence à configuração do servidor HTTP. Não modifica entidades, hashes, papéis, referências, constraints ou migrations.

O schema permanece na versão V18. A execução não web do profile `reconciliation` continua independente da emissão de cookies HTTP.

### Representação dos papéis do usuário autenticado

A extensão `feature/current-user-roles` altera apenas a representação HTTP no módulo `identity`. O papel persistido continua sendo representado por `AccountRole`, sem alterar a entidade `UserAccount`, a coluna de papel ou as constraints existentes.

Não há novas migrations. O schema permanece na versão V18.

### Política de evolução do schema

Migrations já aplicadas não devem ser editadas.

Mudanças posteriores devem utilizar novas migrations versionadas.

A criação de novas foreign keys ou constraints exige considerar a existência de dados legados incompatíveis.

As consultas nativas que dependem de tabelas de diferentes módulos também precisam ser consideradas durante a evolução do schema.

## 7. Modelo de publicação e visibilidade

### 7.1. Installments

Um installment pertence a uma obra e possui tipo, número, título opcional e estado de publicação.

A combinação de tipo e número deve ser única dentro da obra.

Ao ser criado, começa em `DRAFT`.

A foreign key introduzida na V10 protege contra a persistência de installments associados a obras inexistentes.

### 7.2. Páginas

As páginas pertencem a um installment.

Cada página possui:

- UUID;
- identificador do installment;
- número de leitura;
- referência interna de armazenamento;
- `Content-Type`.

Os arquivos físicos são armazenados pelo módulo `media`.

### 7.3. Estado DRAFT

Enquanto um installment está em `DRAFT`, o proprietário pode:

- atualizar metadados;
- adicionar páginas;
- excluir páginas;
- reordenar páginas;
- excluir o installment;
- publicar o conteúdo quando existir pelo menos uma página.

### 7.4. Estado PUBLISHED

Após a publicação:

- o installment possui status `PUBLISHED`;
- suas páginas podem ser disponibilizadas publicamente;
- metadados e páginas não podem ser modificados;
- o installment não pode ser excluído no MVP.

A disponibilidade pública também depende da visibilidade da obra.

Uma obra `RESTRICTED` pode possuir installments `PUBLISHED`, mas seu conteúdo não é disponibilizado publicamente.

### 7.5. Visão pública e visão do criador

O Metopa distingue duas perspectivas.

**Visão pública:**

- apresenta obras com conteúdo publicado;
- exige visibilidade `PUBLIC`;
- apresenta somente installments `PUBLISHED`;
- não expõe drafts;
- disponibiliza capas e páginas conforme as regras de acesso;
- permite descobrir obras por título e gênero;
- utiliza listagem paginada.

**Visão do criador:**

- exige autenticação;
- valida propriedade;
- apresenta obras ainda sem conteúdo publicado;
- permite consultar installments `DRAFT` e `PUBLISHED`;
- disponibiliza metadados e conteúdo binário para gerenciamento.

A remoção da capa não altera o estado de publicação dos installments.

Uma obra pública com conteúdo publicado permanece disponível após remover sua capa.

### 7.6. Exclusão de obras

O MVP permite excluir uma obra somente quando ela não possui installments.

A restrição vale independentemente do estado:

- sem installments: exclusão permitida;
- com `DRAFT`: exclusão rejeitada;
- com `PUBLISHED`: exclusão rejeitada.

A exclusão é coordenada por `CatalogService.deleteWork()`.

A existência de installments é consultada por `WorkDeletionGuard`.

Se houver installments, a aplicação retorna `409 Conflict`.

Quando a exclusão é permitida:

- o registro da obra é removido;
- os gêneros são removidos;
- referências de biblioteca são removidas;
- registros de progresso são removidos;
- a capa física é excluída após commit, quando existir.

Chamadas repetidas não retornam necessariamente o mesmo status HTTP.

Após uma exclusão bem-sucedida, uma nova tentativa retorna `404 Not Found`.

### 7.7. Restrição e restauração de obras

A visibilidade possui dois estados:

```text
PUBLIC
RESTRICTED
```

Fluxo:

```text
PUBLIC
   |
   | decisão WORK_RESTRICTED
   v
RESTRICTED
   |
   | ação WORK_RESTORED
   v
PUBLIC
```

A restrição não modifica o estado dos installments.

Uma obra restrita mantém seus registros e arquivos.

Entretanto, seu conteúdo deixa de estar disponível nos endpoints públicos.

A restauração devolve a visibilidade `PUBLIC`.

Se a obra possuir installments publicados, seu conteúdo poderá voltar a ser disponibilizado.

A restauração não modifica retroativamente a decisão administrativa original.

## 8. Concorrência, bloqueio pessimista e advisory locks

O Metopa utiliza bloqueios pessimistas no PostgreSQL para coordenar operações concorrentes sobre o mesmo installment, obra ou denúncia.

A estratégia utiliza `PESSIMISTIC_WRITE` por meio de consultas específicas dos repositories.

### Operações coordenadas

Em `publication`:

- criação de páginas;
- exclusão de páginas;
- reordenação;
- atualização de metadados;
- publicação;
- exclusão de installments.

Em `catalog`:

- atualização de obras;
- definição e substituição de capas;
- remoção de capas;
- exclusão de obras;
- criação de installments;
- restrição de visibilidade;
- restauração de visibilidade.

Em `moderation`:

- início de análise;
- resolução de denúncias;
- restrição de obras;
- restauração administrativa;
- coordenação da persistência de auditoria.

### Funcionamento

```text
Transação A
    |
    v
Obtém bloqueio da entidade
    |
    v
Valida e modifica os dados
    |
    | Transação B tenta modificar
    | a mesma entidade
    |
    +----> Transação B aguarda
    |
    v
Commit ou rollback
    |
    v
Bloqueio liberado
    |
    v
Transação B continua
    |
    v
Reavalia estado persistido
```

O objetivo é impedir que operações incompatíveis modifiquem simultaneamente a mesma entidade sem observar o estado consolidado.

### 8.1. Reordenação concorrente com publicação

Uma transação reordena páginas enquanto outra tenta publicar o mesmo installment.

O bloqueio coordena as operações.

O resultado esperado é preservar a ordem confirmada das páginas e o estado final correto do installment.

### 8.2. Exclusão concorrente com publicação

A exclusão de installments utiliza bloqueio pessimista.

Quando a publicação confirma primeiro, a exclusão encontra o installment `PUBLISHED` e é rejeitada.

O conteúdo publicado permanece preservado.

### 8.3. Limites da estratégia para installments

O bloqueio coordena operações sobre a mesma linha do installment.

Ele não substitui constraints de unicidade ou integridade referencial.

Conflitos envolvendo registros diferentes continuam exigindo validações apropriadas.

### 8.4. Substituição concorrente de capas

O `WorkRepository` disponibiliza `findByIdForUpdate()` com `PESSIMISTIC_WRITE`.

`CatalogService.setCover()` adquire o bloqueio antes de verificar propriedade, identificar a capa anterior ou armazenar o novo arquivo.

Isso evita que duas substituições utilizem simultaneamente uma referência anterior desatualizada.

O bloqueio permanece associado à transação até commit ou rollback.

### 8.5. Concorrência entre metadados e capas

`CatalogService.updateWork()` também utiliza `findByIdForUpdate()`.

Como atualização de metadados e substituição de capa alteram a mesma entidade, ambas precisam observar o estado consolidado da transação anterior.

Essa coordenação reduz o risco de *lost updates*.

### 8.6. Concorrência entre remoção e substituição de capas

`CatalogService.removeCover()` utiliza o mesmo bloqueio da entidade `Work`.

Um cenário de integração valida:

1. uma transação inicia a remoção;
2. a referência é alterada, mas a transação permanece aberta;
3. outra transação tenta substituir a capa;
4. a substituição aguarda;
5. a remoção confirma e executa sua limpeza;
6. a substituição prossegue com o estado atualizado.

O estado final esperado preserva a referência e o arquivo da nova capa.

Esse comportamento foi validado em:

```text
WorkCoverIntegrationTests.shouldPreserveReplacementWhenCoverRemovalCommitsConcurrently()
```

### 8.7. Exclusão concorrente de obra e criação de installment

A exclusão de obras e a criação de installments envolvem dois módulos:

- `catalog`;
- `publication`.

Ambas utilizam bloqueio pessimista sobre `Work`.

**Exclusão confirma primeiro:**

1. a exclusão bloqueia a obra;
2. verifica que não existem installments;
3. remove a obra;
4. a criação concorrente aguarda;
5. a exclusão confirma;
6. a criação não encontra mais a obra;
7. nenhum installment órfão é persistido.

**Criação confirma primeiro:**

1. a criação bloqueia a obra;
2. persiste o installment;
3. a exclusão aguarda;
4. a criação confirma;
5. a exclusão identifica o installment;
6. a exclusão é rejeitada;
7. obra e installment permanecem preservados.

Esses cenários foram validados em `WorkDeletionIntegrationTests`.

A foreign key da V10 complementa a coordenação.

### 8.8. Concorrência na análise de denúncias

Uma denúncia somente pode iniciar análise enquanto estiver `OPEN`.

A transição utiliza bloqueio pessimista sobre o registro da denúncia.

Duas operações concorrentes não devem concluir validamente a mesma transição utilizando o estado anterior.

Após a primeira transação confirmar, a segunda precisa observar o estado atualizado.

Uma nova tentativa de iniciar análise em uma denúncia já `UNDER_REVIEW` é rejeitada.

A implementação possui testes de concorrência e consistência transacional para esse comportamento.

### 8.9. Resolução e restauração administrativas

A resolução exige uma denúncia `UNDER_REVIEW`.

A operação bloqueia a denúncia antes de aplicar a decisão.

Quando a decisão é `WORK_RESTRICTED`, o catálogo também bloqueia a obra antes de modificar sua visibilidade.

A restauração exige:

- denúncia `RESOLVED`;
- decisão `WORK_RESTRICTED`;
- obra atualmente `RESTRICTED`.

A alteração da visibilidade e o registro da auditoria participam da transação.

Uma restauração duplicada de obra já pública é rejeitada.

O rollback impede que uma operação rejeitada deixe novos registros de auditoria ou alterações relacionais parciais.

### 8.10. Limites da coordenação

Os bloqueios protegem os fluxos que utilizam a mesma estratégia de acesso.

Eles não tornam operações de filesystem transacionais.

Também não eliminam falhas de infraestrutura ou substituem constraints do PostgreSQL.

A coordenação pressupõe que outros fluxos de escrita respeitem os mecanismos definidos.

Testes concorrentes demonstram os cenários exercitados, mas não garantem ausência de todas as condições de corrida possíveis.

### 8.11. Coordenação entre uploads e reconciliação

O bloqueio pessimista de uma entidade não é suficiente para coordenar a varredura global do storage.

Um arquivo pode existir fisicamente enquanto sua referência ainda não está visível a outras transações.

`StorageOperationGuard`, fornecido por `media`, utiliza PostgreSQL Advisory Locks associados à transação.

Os dois tipos de lock utilizam a mesma chave composta:

```text
Namespace: 0x4D45544F
Lock ID:   1
```

| Operação | Método | Função PostgreSQL |
|----------|--------|-------------------|
| Upload de capa ou página | `lockForUpload()` | `pg_advisory_xact_lock_shared` |
| Reconciliação em modo `delete` | `lockForReconciliation()` | `pg_advisory_xact_lock` |

Ambos os métodos exigem uma transação existente (`Propagation.MANDATORY`).

Os locks são liberados pelo PostgreSQL ao terminar a transação, sem uma operação explícita de desbloqueio pela aplicação.

Os serviços `CatalogService.setCover()` e `PublicationService.createPage()` adquirem o lock compartilhado antes de `BinaryStorage.store()`, após as validações aplicáveis.

Os bloqueios pessimistas das entidades continuam sendo utilizados.

| Locks de transações distintas | Compatibilidade |
|-------------------------------|-----------------|
| Compartilhado × compartilhado | Compatíveis |
| Compartilhado × exclusivo | Incompatíveis |
| Exclusivo × exclusivo | Incompatíveis |

Quando um upload já possui o lock compartilhado, a reconciliação destrutiva aguarda o término da transação.

Quando a reconciliação possui o lock exclusivo, novos uploads que utilizam o guard aguardam antes da gravação física.

A reconciliação destrutiva rejeita a execução dentro de uma transação já ativa e utiliza `TransactionTemplate` com isolamento `READ_COMMITTED`.

O lock exclusivo é adquirido antes de enumerar os arquivos e consultar as referências.

Assim, as consultas posteriores podem observar referências de uploads confirmados enquanto a reconciliação aguardava o lock.

O `dry-run` não adquire o lock exclusivo e pode observar um arquivo cuja referência ainda não foi confirmada.

Seus resultados são informativos e nunca são reutilizados como lista definitiva de exclusão.

#### Limites do protocolo

O advisory lock é cooperativo: coordena operações no mesmo banco que utilizam a mesma chave e respeitam o protocolo.

Não substitui os locks de entidades nem protege contra processos externos que alterem o filesystem ou criem referências ignorando o guard.

Os callbacks de limpeza após commit ou rollback podem ocorrer próximos da reconciliação.

A exclusão idempotente de arquivos ausentes permite lidar com a limpeza concorrente da mesma chave.

Chaves de arquivos novos não devem ser reutilizadas.

A coordenação pressupõe uma conexão e uma transação válidas durante a operação.

Falhas de infraestrutura, perda da sessão PostgreSQL ou alterações externas ao protocolo não possuem garantia equivalente.

O lock exclusivo tem escopo global para o storage associado ao banco.

Inventários grandes ou exclusões demoradas podem aumentar o tempo de espera de uploads.

Essa escolha privilegia a simplicidade e a segurança dos fluxos cooperativos no MVP.

## 9. Armazenamento binário

O Metopa mantém os arquivos binários fora do PostgreSQL.

O banco persiste as referências necessárias para localizar o conteúdo.

A interface `BinaryStorage` abstrai o armazenamento físico.

### 9.1. Storage keys

A chave de armazenamento, denominada `storageKey`, é gerada internamente.

Ela não é fornecida diretamente pelo cliente nem exposta nos contratos públicos.

Os endpoints disponibilizam conteúdo através de identificadores de domínio, como `pageId` e `workId`.

A implementação local utiliza somente os formatos gerenciados:

```text
covers/<workId UUID>/<file UUID>
installments/<installmentId UUID>/<file UUID>
```

Os UUIDs são representados em formato canônico, com caracteres hexadecimais minúsculos.

O identificador final é gerado para cada novo arquivo.

A chave não inclui extensão, nome original do upload ou caminho absoluto.

### 9.2. Filesystem local

No MVP, os arquivos são armazenados em um diretório local configurado por `metopa.storage.root`, cujo padrão é `storage`, relativo ao diretório de execução.

`LocalBinaryStorage` normaliza a raiz para um caminho absoluto e implementa o contrato `BinaryStorage`:

```java
String store(String namespace, UUID ownerId, byte[] content);

byte[] read(String storageKey);

void delete(String storageKey);

List<String> listKeys();
```

O armazenamento cria arquivos com `CREATE_NEW`, evitando sobrescrever um arquivo já existente na mesma chave.

Isso permite executar o projeto sem contratar object storage externo.

A abstração `BinaryStorage` reduz o acoplamento entre regras de domínio e armazenamento.

### 9.3. Proteção de caminhos

As operações de armazenamento, leitura e exclusão validam o formato da chave e verificam se o caminho normalizado permanece dentro da raiz configurada.

A validação exige:

- namespaces `covers` ou `installments`;
- exatamente três componentes de caminho;
- UUIDs canônicos;
- caminhos relativos;
- componentes compatíveis com a estrutura gerenciada.

Chaves absolutas, travessias de diretórios, formatos não gerenciados e componentes adicionais são rejeitados.

A raiz e os componentes existentes abaixo dela são verificados com `NOFOLLOW_LINKS`.

Links simbólicos são rejeitados.

Componentes intermediários devem ser diretórios e o destino existente deve ser um arquivo regular.

Caminhos ausentes são permitidos quando necessários à criação de arquivos ou à exclusão idempotente.

A exclusão de arquivos inexistentes é idempotente.

Erros de I/O não são tratados como ausência de arquivos: são propagados como `BinaryStorageException`.

As verificações não constituem proteção atômica contra substituição concorrente de caminhos entre a validação e o acesso (TOCTOU).

A raiz, seus ancestrais e o conteúdo do storage devem permanecer sob controle de processos confiáveis.

A implementação não pretende ser uma sandbox para um filesystem controlado por terceiros.

### 9.4. Limite transacional

O PostgreSQL oferece transações relacionais.

O filesystem não participa automaticamente dessas transações.

Portanto, operações que combinam alterações no banco e no armazenamento não possuem atomicidade distribuída.

O Metopa utiliza mecanismos compensatórios para reduzir inconsistências.

### 9.5. Visibilidade e armazenamento físico

A restrição administrativa de uma obra não representa a exclusão de seus arquivos.

Arquivos de capas e páginas permanecem armazenados quando uma obra recebe visibilidade `RESTRICTED`.

O bloqueio ocorre nas regras de acesso público.

Essa separação permite restaurar uma obra sem precisar reconstruir seu conteúdo binário.

Também significa que arquivos pertencentes a obras restritas continuam possuindo referências válidas no banco.

Eles não devem ser considerados órfãos apenas porque não estão publicamente acessíveis.

### 9.6. Inventário de arquivos gerenciados

`BinaryStorage.listKeys()` fornece uma lista ordenada de chaves relativas à raiz.

`LocalBinaryStorage` utiliza `Files.find()` com profundidade máxima de três componentes, sem seguir links simbólicos.

A seleção considera apenas arquivos regulares com chaves no formato gerenciado.

Diretórios, links simbólicos, arquivos de outros namespaces e caminhos fora do padrão não são candidatos.

Uma raiz inexistente produz inventário vazio.

Uma raiz inválida ou erros de I/O não são silenciosamente convertidos em inventário vazio.

O inventário não é uma cópia consistente do filesystem por si só.

A reconciliação em modo `delete` utiliza o guard transacional para coordená-lo com uploads.

O `dry-run` pode observar alterações simultâneas.

## 10. Consistência transacional entre PostgreSQL e filesystem

A implementação diferencia cinco situações principais:

1. exclusão de páginas e installments existentes;
2. upload de conteúdo novo;
3. substituição de capa;
4. remoção de capa;
5. exclusão de obra com capa.

Cada situação exige coordenação entre PostgreSQL e `BinaryStorage`.

### 10.1. Exclusão física após commit

Nas operações `deletePage()` e `deleteInstallment()`, os arquivos não são removidos imediatamente após a exclusão dos registros.

O `PublicationService` utiliza um helper compartilhado, `deleteFilesAfterCommit()`.

O mecanismo utiliza:

- `TransactionSynchronizationManager`;
- `TransactionSynchronization`;
- callback `afterCommit()`.

Fluxo:

```text
DELETE de página ou installment
    |
    v
Validar estado e autorização
    |
    v
Remover registros na transação
    |
    v
Registrar afterCommit()
    |
    +----------------------------+
    |                            |
    v                            v
 COMMIT                       ROLLBACK
    |                            |
    v                            v
Excluir arquivos             Preservar arquivos
```

A exclusão física acontece somente quando o banco confirma a remoção.

Se houver rollback, a limpeza não é executada.

### 10.2. Exclusão de installments

A exclusão de installments `DRAFT` utiliza o relacionamento `ON DELETE CASCADE`.

Fluxo:

1. localizar e bloquear o installment;
2. validar a propriedade;
3. verificar o estado `DRAFT`;
4. coletar as referências das páginas;
5. excluir o installment;
6. executar `flush()`;
7. registrar limpeza física após commit.

Os registros das páginas são removidos em cascata.

Os arquivos correspondentes são excluídos após a confirmação da transação.

Installments `PUBLISHED` não podem ser excluídos.

### 10.3. Compensação de uploads após rollback

Na criação de páginas, o serviço adquire o lock compartilhado de armazenamento após as validações e antes de armazenar o arquivo.

A referência é persistida posteriormente na mesma transação.

Se a transação falhar, o banco pode reverter o registro enquanto o arquivo permanece fisicamente armazenado.

Para reduzir esse risco, `createPage()` registra uma compensação após o armazenamento bem-sucedido.

O mecanismo utiliza `TransactionSynchronization.afterCompletion()`.

Quando a transação termina com `STATUS_ROLLED_BACK`, solicita a exclusão do arquivo recém-criado.

Quando ocorre commit, o arquivo permanece.

```text
Upload de página
    |
    v
Validar installment e propriedade
    |
    v
Adquirir lock compartilhado
    |
    v
Armazenar arquivo em BinaryStorage
    |
    v
Registrar afterCompletion()
    |
    v
Persistir metadados
    |
    +----------------------------+
    |                            |
    v                            v
 COMMIT                       ROLLBACK
    |                            |
    v                            v
Preservar arquivo             Excluir arquivo novo
```

### 10.4. Consistência transacional de capas

O módulo `catalog` aplica compensações na criação e substituição de capas através de `CatalogService.setCover()`.

Depois de bloquear a obra e validar o proprietário, o método:

1. captura a referência da capa anterior;
2. adquire o lock compartilhado antes da gravação;
3. armazena o novo arquivo;
4. registra callbacks transacionais;
5. atualiza a referência e o `Content-Type`;
6. deixa commit ou rollback sob responsabilidade da transação.

**Commit:**

- preserva o novo arquivo;
- confirma a referência;
- exclui a capa anterior após commit, quando aplicável.

**Rollback:**

- preserva a referência anterior;
- preserva o arquivo antigo;
- solicita a remoção do novo arquivo.

```text
Upload ou substituição de capa
    |
    v
Bloquear Work
    |
    v
Validar proprietário
    |
    v
Adquirir lock compartilhado
    |
    v
Armazenar nova capa
    |
    v
Atualizar referência
    |
    +----------------------------+
    |                            |
    v                            v
 COMMIT                       ROLLBACK
    |                            |
    v                            v
Preservar capa nova           Preservar capa antiga
Excluir capa anterior         Excluir capa nova
```

A estratégia foi validada por testes de integração com PostgreSQL e filesystem local.

### 10.5. Remoção transacional de capas

`CatalogService.removeCover()` permite ao proprietário remover a capa.

Endpoint:

```http
DELETE /api/works/{workId}/cover
```

Fluxo:

1. localizar a obra com `findByIdForUpdate()`;
2. validar propriedade;
3. capturar a referência atual;
4. retornar normalmente caso não exista capa;
5. limpar `coverStorageKey` e `coverContentType`;
6. atualizar a entidade;
7. registrar `afterCommit()` para limpeza física;
8. confirmar ou reverter a transação.

O método `Work.clearCover()` modifica os atributos da capa e a data de atualização.

**Commit:**

- remove a referência;
- confirma a alteração;
- executa a limpeza física.

**Rollback:**

- preserva a referência;
- preserva o arquivo original;
- não executa a exclusão agendada.

#### Idempotência

A remoção é idempotente.

Quando a obra existe sem capa, a operação retorna normalmente.

Chamadas repetidas retornam `204 No Content`, desde que a obra exista e o usuário esteja autorizado.

A idempotência não elimina validações de propriedade.

#### Obra inexistente

Quando a obra não existe, o serviço lança `WorkNotFoundException`.

O `CatalogExceptionHandler` traduz a exceção para `404 Not Found`.

#### Limitação da limpeza após commit

Se a exclusão física falhar, a referência já poderá ter sido removida do PostgreSQL.

O arquivo anterior poderá permanecer armazenado sem referência.

Esse cenário pode ser tratado posteriormente pela reconciliação manual descrita na seção 10.9.

### 10.6. Exclusão transacional de obras

`CatalogService.deleteWork()` permite excluir uma obra sem installments.

Endpoint:

```http
DELETE /api/works/{workId}
```

Fluxo:

1. localizar e bloquear `Work`;
2. validar o proprietário;
3. consultar `WorkDeletionGuard.hasInstallments()`;
4. rejeitar se houver installments;
5. capturar `coverStorageKey`, quando existir;
6. remover a entidade;
7. registrar limpeza física após commit;
8. confirmar ou reverter a transação.

Quando existem installments, a operação lança `WorkHasInstallmentsException`.

O `CatalogExceptionHandler` retorna `409 Conflict`.

A obra, os installments, as páginas e a capa permanecem preservados.

Quando não existem installments, a exclusão pode prosseguir.

As associações e referências abrangidas por `ON DELETE CASCADE` são removidas pelo PostgreSQL.

#### Exclusão sem capa

Não é registrada limpeza física.

Uma segunda tentativa de excluir a mesma obra retorna `404 Not Found`.

#### Exclusão com capa

A referência é capturada antes da exclusão.

O arquivo não é removido imediatamente.

A limpeza é executada após commit.

**Commit:**

- remove o registro;
- remove referências dependentes conforme as constraints;
- solicita a exclusão física da capa.

**Rollback:**

- preserva a obra;
- preserva suas referências;
- preserva o arquivo.

```text
Exclusão de obra
    |
    v
Bloquear Work
    |
    v
Validar proprietário
    |
    v
Verificar installments
    |
    +----> Existem installments
    |      Rejeitar com 409
    |
    v
Remover Work no PostgreSQL
    |
    v
Registrar afterCommit() se houver capa
    |
    +----------------------------+
    |                            |
    v                            v
 COMMIT                       ROLLBACK
    |                            |
    v                            v
Obra removida                 Obra preservada
Referências removidas         Referências preservadas
Capa excluída após commit     Capa preservada
```

#### Concorrência com criação de installments

A criação e a exclusão utilizam o mesmo bloqueio pessimista da obra.

Isso impede que a exclusão conclua baseada em uma verificação de installments desatualizada.

Os cenários de concorrência foram validados por testes de integração.

#### Limitação da exclusão após commit

A limpeza física não faz parte da transação PostgreSQL.

Se `BinaryStorage.delete()` falhar, o registro poderá já estar excluído.

A exceção também poderá ser propagada ao fluxo da requisição sem desfazer o commit relacional.

O MVP não possui fila persistente de limpeza nem reconciliação agendada.

A reconciliação manual permite identificar e limpar resíduos em uma execução posterior.

### 10.7. Comparação das estratégias

| Operação | Momento da limpeza | Objetivo |
|----------|--------------------|----------|
| Exclusão de página | Após commit | Preservar arquivo durante rollback |
| Exclusão de installment | Após commit | Preservar arquivos de páginas durante rollback |
| Upload de página | Após rollback | Remover arquivo sem registro persistido |
| Primeiro upload de capa | Após rollback | Remover arquivo se o registro falhar |
| Substituição de capa — commit | Após commit | Remover capa anterior |
| Substituição de capa — rollback | Após rollback | Remover capa nova |
| Remoção de capa — commit | Após commit | Excluir arquivo após remover referência |
| Remoção de capa — rollback | Nenhuma | Preservar referência e arquivo |
| Exclusão de obra sem capa | Nenhuma | Não tentar excluir arquivo inexistente |
| Exclusão de obra com capa — commit | Após commit | Remover capa depois da exclusão |
| Exclusão de obra com capa — rollback | Nenhuma | Preservar obra e capa |
| Restrição administrativa | Nenhuma | Bloquear acesso sem excluir conteúdo |
| Restauração administrativa | Nenhuma | Restaurar visibilidade sem reconstruir arquivos |
| Reconciliação manual (`delete`) | Durante operação sob lock exclusivo | Remover arquivos gerenciados sem referência persistida |

As estratégias são complementares.

O armazenamento permanece encapsulado por `BinaryStorage`.

A coordenação transacional pertence aos módulos de negócio.

### 10.8. Limitações conhecidas

Os callbacks não transformam PostgreSQL e filesystem em um sistema com transações distribuídas.

A solução atual não oferece garantia durável de limpeza em todos os cenários.

Situações que ainda podem produzir arquivos órfãos incluem:

- encerramento abrupto da JVM antes de um callback;
- falhas de acesso ao filesystem;
- interrupção após commit e antes da limpeza;
- resultado transacional incerto;
- falhas entre armazenamento físico e registro da compensação;
- falhas na exclusão de arquivos depois de remover referências;
- outros fluxos binários sem compensação equivalente.

Se `BinaryStorage.delete()` falhar em `afterCommit()`, a transação relacional já terá sido confirmada.

A limpeza poderá ficar pendente.

Os callbacks atuais não persistem tarefas de limpeza para repetição posterior.

### 10.9. Reconciliação de arquivos órfãos

A reconciliação complementa os callbacks de compensação.

Seu objetivo é identificar arquivos físicos gerenciados que não possuem referência persistida e permitir sua remoção dentro das condições operacionais do MVP.

#### Identificação de candidatos

`OrphanFileReconciliationService.findCandidateKeys()` combina três fontes:

1. inventário de chaves gerenciadas obtido por `BinaryStorage.listKeys()`;
2. referências de capas obtidas por `CatalogService.findReferencedCoverStorageKeys()`;
3. referências de páginas obtidas por `PublicationService.findReferencedPageStorageKeys()`.

As referências são reunidas em um `HashSet`.

Cada chave do inventário é considerada candidata quando não existe no conjunto de referências.

```text
Candidatos = chaves gerenciadas presentes no storage
             − referências de capas e páginas no PostgreSQL
```

Uma obra `RESTRICTED`, um installment `DRAFT` ou uma obra sem conteúdo publicado não tornam seus arquivos órfãos.

Qualquer referência persistida de capa ou página protege a chave correspondente.

A operação não busca registros que apontam para arquivos ausentes, não restaura conteúdo e não modifica as entidades ou suas referências no banco.

#### Modos de execução

| Modo | Comportamento |
|------|---------------|
| `dry-run` | Lista candidatos sem excluir arquivos; não adquire o lock exclusivo |
| `delete` | Recalcula candidatos sob lock exclusivo e processa a exclusão física |

O modo padrão é `dry-run`.

O modo destrutivo exige `delete` explícito.

Valores inválidos são rejeitados e não são convertidos automaticamente em exclusão.

O `dry-run` é uma observação, não uma autorização permanente de exclusão.

Pode apresentar falsos positivos temporários por causa de uploads ainda não confirmados.

#### Reconciliação destrutiva

`OrphanFileReconciliationService.reconcileOrphanFiles()` rejeita transações previamente ativas e executa o processamento em uma transação própria com isolamento `READ_COMMITTED`.

```text
Iniciar transação READ_COMMITTED
    |
    v
Adquirir advisory lock exclusivo
    |
    v
Listar arquivos gerenciados
    |
    v
Consultar todas as referências de capas e páginas
    |
    v
Calcular candidatos sem referência
    |
    v
Excluir cada candidato por BinaryStorage.delete()
    |
    v
Encerrar transação e liberar lock
```

A lista é recalculada dentro do lock, mesmo quando um `dry-run` foi executado anteriormente.

O processamento não utiliza caminhos fornecidos pelo operador como lista de exclusão.

O retorno e os logs de `delete` representam chaves processadas com sucesso, não necessariamente arquivos efetivamente removidos: um arquivo já ausente é tratado de forma idempotente.

#### Falhas e repetição

A implementação interrompe o processamento se uma operação de inventário, consulta ou exclusão falhar.

Uma nova execução recalcula os candidatos a partir do estado atual.

Não existe fila persistente, retentativa automática ou registro durável por arquivo processado.

A transação do modo `delete` mantém o lock, mas não torna a exclusão física reversível.

Se a execução falhar após remover alguns arquivos, o rollback do PostgreSQL não os restaura.

A repetição é segura dentro das condições do protocolo: o inventário é atualizado, as referências são consultadas novamente e a exclusão de arquivos inexistentes não representa erro.

#### Execução operacional

`OrphanFileReconciliationRunner` é um componente ativado pelo profile `reconciliation`.

O arquivo `application-reconciliation.properties` define:

```properties
spring.main.web-application-type=none
spring.docker.compose.lifecycle-management=none
metopa.reconciliation.mode=dry-run
```

O CLI utiliza a aplicação e o datasource existentes, sem iniciar o servidor HTTP.

`WebSecurityConfiguration` é condicionada à execução web servlet, evitando carregar a configuração HTTP nesse modo.

Os componentes de segurança não web permanecem disponíveis quando necessários.

Após a execução bem-sucedida do runner, `MetopaApplication.main()` encerra o contexto pelo `SpringApplication.exit()` e retorna o código de saída ao sistema operacional através de `System.exit()`.

Falhas de inicialização ou processamento não são tratadas como sucesso.

O lifecycle do PostgreSQL não é encerrado pelo CLI.

A inicialização utiliza Flyway e pode aplicar migrations pendentes, inclusive no `dry-run`.

Portanto, o modo de simulação garante ausência de exclusão de arquivos pela reconciliação, não uma inicialização globalmente somente leitura.

A execução é manual, via Maven ou JAR, conforme instruções do [README](../README.md).

Não existe endpoint de reconciliação nem autorização HTTP associada a essa operação.

#### Condições de segurança e limitações

- O banco e a raiz do storage devem corresponder ao mesmo ambiente. Um banco incorreto pode classificar arquivos válidos como órfãos.
- Antes de utilizar `delete`, verificar a configuração, realizar `dry-run`, revisar os candidatos e manter backup apropriado do banco e dos arquivos.
- Todos os produtores de novas referências e arquivos devem respeitar o protocolo de locking e não reutilizar chaves.
- O storage e seus ancestrais devem permanecer sob controle confiável; a validação de caminhos não elimina TOCTOU nem protege contra mutações externas.
- O inventário e o conjunto de referências são mantidos em memória. O custo cresce com o volume de arquivos e referências.
- O lock exclusivo pode atrasar uploads enquanto a reconciliação está em execução.
- Não existe período mínimo de idade para arquivos candidatos, agendamento, quarentena ou restauração automática de arquivos excluídos.
- A comparação utiliza chaves canônicas. Dados legados incompatíveis com o formato devem ser investigados antes de operar sobre o storage real.

A solução prioriza a consistência dos fluxos cooperativos e a simplicidade operacional do MVP, sem oferecer atomicidade distribuída ou garantia absoluta contra toda falha de infraestrutura.

## 11. Segurança

O Metopa utiliza Spring Security com autenticação baseada em sessão HTTP.

O identificador da sessão é transmitido pelo cookie `JSESSIONID`, com HttpOnly e política explícita SameSite=Lax na configuração atual.

A segurança HTTP é coordenada pelo módulo `identity`, enquanto as regras específicas de propriedade, estados e transições continuam pertencendo aos módulos de domínio.

### 11.1. Senhas

A codificação e a verificação de senhas pertencem ao módulo `identity`. Os serviços utilizam a interface `PasswordEncoder` do Spring Security e senhas não são persistidas em texto puro.

#### Contexto e diagnóstico

O contrato de cadastro em `CreateUserCommand` combina `@NotBlank` e `@Size(min = 12, max = 128)`. O comprimento segue a semântica de `String.length()` em Java, isto é, unidades de código UTF-16 e não bytes UTF-8.

A configuração anterior utilizava `PasswordEncoderFactories.createDelegatingPasswordEncoder()`, que selecionava BCrypt para novas senhas. O limite de 72 bytes do encoder impedia o cadastro de parte das entradas aceitas pela validação de domínio. O problema foi reproduzido com as dependências resolvidas pelo Maven e por testes de integração do endpoint de cadastro.

Por exemplo, 72 caracteres ASCII ou 36 ocorrências de é representavam 72 bytes e eram aceitos pelo encoder anterior, enquanto 73 caracteres ASCII ou 37 ocorrências de é ultrapassavam o limite e eram rejeitados. Uma senha com 128 ocorrências de é está dentro do contrato de comprimento e possui 256 bytes em UTF-8.

A alteração da resposta HTTP durante o processamento interno do erro não era a causa primária do defeito. A correção está na configuração do encoder, sem alterar o tratamento HTTP de segurança já consolidado.

#### Decisão arquitetural

Adotar Argon2id como padrão de codificação de novas senhas e manter a verificação dos hashes BCrypt existentes através de `DelegatingPasswordEncoder`.

A configuração está localizada em:

```text
src/main/java/metopa/identity/internal/SecurityConfiguration.java
```

A implementação utiliza um `DelegatingPasswordEncoder` com o identificador padrão `argon2` e um mapa de encoders:

| Identificador | Implementação | Responsabilidade |
|---------------|---------------|------------------|
| `argon2` | `Argon2PasswordEncoder` | Codificação de novas senhas e verificação dos hashes Argon2id |
| `bcrypt` | `BCryptPasswordEncoder` | Verificação das credenciais BCrypt existentes |

A configuração de Argon2id utiliza os seguintes valores:

| Parâmetro | Valor |
|-----------|-------|
| Salt | 16 bytes |
| Hash | 32 bytes |
| Paralelismo | 1 |
| Memória | 19 MiB (19456 KiB) |
| Iterações | 2 |

A implementação de Argon2 do Spring Security Crypto utiliza Bouncy Castle. A dependência explicitamente declarada no `pom.xml` é `org.bouncycastle:bcprov-jdk18on:1.87`; a versão não estava gerenciada pelo effective POM do projeto.

O prefixo dos hashes novos é:

```text
{argon2}$argon2id$v=19$m=19456,t=2,p=1$
```

Os hashes legados mantêm o prefixo `{bcrypt}`. O prefixo identifica o encoder utilizado para verificar uma credencial persistida e não é exposto ao cliente. Os salts são gerados de forma independente para cada codificação.

#### Fluxo de cadastro

```text
POST /api/users
    |
    v
Proteção CSRF / validação do contrato
    |
    v
IdentityService
    |
    v
PasswordEncoder.encode(senha original)
    |
    v
DelegatingPasswordEncoder -> Argon2PasswordEncoder
    |
    v
UserAccount / UserAccountRepository
    |
    v
PostgreSQL (password_hash)
```

A senha é preservada sem trim, normalização Unicode ou truncamento na aplicação. A normalização de username, e-mail e display name permanece independente da política de senha.

A resposta de sucesso do cadastro continua sendo `201 Created`, contendo o UUID da conta. Entradas inválidas continuam sujeitas à validação existente. O cliente não precisa conhecer o encoder, seu custo ou o hash persistido.

#### Fluxo de verificação

```text
POST /api/auth/login
    |
    v
Proteção CSRF
    |
    v
DaoAuthenticationProvider
    |
    +--> IdentityUserDetailsService -> hash persistido
    |
    v
DelegatingPasswordEncoder.matches(senha original, hash)
    |
    +--> {argon2} -> Argon2PasswordEncoder
    |
    +--> {bcrypt} -> BCryptPasswordEncoder
    |
    v
Resultado da autenticação / contexto de sessão
```

`AuthenticationProvider` continua configurado com `DaoAuthenticationProvider`, o serviço de informações do usuário e o mecanismo de validação das senhas. A mudança de codificação não altera o modelo de autenticação por sessão, a proteção CSRF ou a autorização.

As mensagens de falha de autenticação não revelam se determinado username está cadastrado.

#### Compatibilidade e persistência

O comprimento dos hashes Argon2id gerados com os parâmetros atuais é de 105 caracteres, incluindo o prefixo. O hash BCrypt legado utilizado na validação operacional possui 68 caracteres. A coluna `VARCHAR(255) NOT NULL` comporta ambos.

Não há migração em massa, atualização automática dos hashes após autenticação ou redefinição obrigatória das senhas existentes nesta entrega. A autenticação de uma conta legada foi validada e seu hash permaneceu exatamente igual. Uma eventual política de atualização gradual das credenciais deverá ser avaliada separadamente.

#### Alternativas não adotadas

- Reduzir o limite declarado da senha ou limitar o cadastro a 72 bytes UTF-8: alteraria o contrato de entrada.
- Truncar ou transformar a senha para acomodar o BCrypt: modificaria a entrada fornecida pelo usuário e poderia impedir a distinção de senhas diferentes.
- Exigir redefinição das senhas ou migrar credenciais de forma destrutiva: comprometeria a compatibilidade legada.

A decisão preserva o contrato existente e encapsula a mudança no componente responsável pela codificação.

#### Limites operacionais

Os parâmetros foram validados em desenvolvimento, com execução sequencial e PostgreSQL real. As médias observadas para login foram de 54,60 ms (Argon2id ASCII), 54,12 ms (Argon2id multibyte) e 91,36 ms (BCrypt legado), considerando 20 autenticações medidas por cenário após o aquecimento.

Esses números representam a latência HTTP de autenticação e não isolam o custo dos algoritmos. A comparação não mede a resistência criptográfica nem a capacidade sob carga concorrente. A configuração de memória e custo deverá ser reavaliada considerando os recursos e os requisitos de segurança de um futuro ambiente de produção.

### 11.2. Proteção CSRF

A proteção CSRF permanece habilitada.

Operações protegidas que alteram estado exigem token válido.

Isso inclui:

- criação de contas;
- login;
- logout;
- criação e atualização de obras;
- uploads e exclusões;
- publicação;
- modificações de biblioteca;
- atualização de progresso;
- registro de denúncias;
- início de análise administrativa;
- resolução de denúncias;
- restauração de obras.

O token é disponibilizado através de:

```http
GET /api/auth/csrf
```

O cliente deve utilizar o header e o token retornados pela API, preservando o contexto de sessão correspondente.

Operações que dispensam autenticação prévia não estão automaticamente dispensadas da proteção CSRF.

O login constitui um exemplo importante dessa separação.

A requisição pode ser pública do ponto de vista de autenticação e, simultaneamente, exigir token CSRF válido.

#### Processamento da proteção CSRF

O `CsrfFilter` pode rejeitar uma requisição antes do processamento das credenciais ou das demais regras de autorização.

Requisições rejeitadas pela proteção CSRF retornam:

```http
403 Forbidden
```

Esse comportamento também se aplica a requisições anônimas, quando o filtro CSRF rejeita a operação antes da autenticação.

A correção das respostas HTTP de segurança não desabilita o `CsrfFilter` nem introduz exceções de proteção CSRF para login ou logout. A explicitação de SameSite=Lax também não substitui ou atenua essas exigências.

#### CSRF e mudanças de sessão

O cliente deve considerar que operações de autenticação e encerramento de sessão podem invalidar o token anteriormente utilizado.

Após essas operações, um novo token deve ser obtido antes de executar uma nova requisição protegida, quando necessário.

O frontend é responsável por gerenciar as informações fornecidas pela API, mas a validação efetiva permanece no backend.

### 11.3. Autorização por propriedade

As operações de gerenciamento do criador utilizam a identidade autenticada e a propriedade da obra.

O cliente não informa `ownerId`.

A aplicação verifica a propriedade antes de permitir alterações ou leituras de gerenciamento.

Na remoção de capas, a propriedade é validada antes de modificar a entidade.

Na exclusão de obras, a propriedade é validada antes da consulta aos installments.

Usuários sem autorização não podem excluir ou modificar obras de terceiros.

A autenticação bem-sucedida não concede automaticamente acesso a todos os recursos persistidos.

### 11.4. Autorização por papéis

Cada conta possui um papel persistido em `AccountRole`: `USER` ou `ADMIN`.

O serviço `IdentityUserDetailsService` estabelece as autoridades efetivas na autenticação:

| Papel persistido | Autoridades efetivas | Papéis públicos em `roles` |
|------------------|----------------------|---------------------------|
| `USER` | `ROLE_USER` | `["USER"]` |
| `ADMIN` | `ROLE_USER`, `ROLE_ADMIN` | `["USER", "ADMIN"]` |

A presença de `USER` na resposta de uma conta administrativa deriva da autoridade `ROLE_USER` efetivamente concedida durante a autenticação. Não representa um segundo papel persistido.

Os endpoints administrativos de moderação exigem:

```text
ROLE_ADMIN
```

O prefixo administrativo é:

```text
/api/admin/**
```

Usuários regulares não podem executar operações administrativas de moderação.

A autenticação por sessão fornece a identidade utilizada na auditoria.

O papel administrativo não substitui automaticamente as regras de propriedade aplicáveis aos endpoints do criador.

A configuração `hasRole("ADMIN")` em `WebSecurityConfiguration` continua exigindo `ROLE_ADMIN`. A correção das respostas de segurança e a extensão da representação de papéis não modificam os papéis disponíveis nem os requisitos de autorização administrativa.

#### Representação pública dos papéis efetivos

A branch `feature/current-user-roles` atende à necessidade de a interface distinguir usuários regulares e administradores durante a recuperação de uma sessão autenticada. A decisão é estender o endpoint existente `GET /api/auth/me`, em vez de criar outro endpoint de permissões ou efetuar consultas adicionais à persistência.

```text
user_account.role / AccountRole
    |
    v
IdentityUserDetailsService
    |
    | autoridades ROLE_USER / ROLE_ADMIN
    v
Spring Security / Authentication da sessão
    |
    | nome e autoridades efetivas
    v
AuthenticationController
    |
    | seleção explícita dos papéis reconhecidos
    v
CurrentUserResponse (username, roles)
    |
    v
GET /api/auth/me — representação HTTP
```

O fluxo de autenticação estabelece as autoridades; o controller apenas produz uma representação delas. O endpoint não altera o contexto de segurança, a conta ou a sessão.

A resolução reúne as autoridades retornadas por `Authentication.getAuthorities()` em um conjunto e percorre uma lista explícita dos valores públicos `USER` e `ADMIN`, nessa ordem. Um valor é incluído exclusivamente se a autoridade correspondente, com prefixo `ROLE_`, estiver presente.

| Autoridades efetivas na autenticação | Resultado de `roles` |
|--------------------------------------|----------------------|
| `ROLE_USER` | `["USER"]` |
| `ROLE_USER`, `ROLE_ADMIN` | `["USER", "ADMIN"]` |
| `ROLE_ADMIN`, autoridade desconhecida, `ROLE_USER`, duplicatas | `["USER", "ADMIN"]` |
| Somente `ROLE_ADMIN` | `["ADMIN"]` |
| Somente autoridades não reconhecidas | `[]` |

Os três últimos cenários também são exercitados com autenticações sintéticas nos testes. Eles não introduzem novos tipos de conta nem alteram o mapeamento de autoridades realizado por `IdentityUserDetailsService`.

A representação pública possui valores em maiúsculas, sem prefixo interno, sem duplicatas e com ordem determinística. Autoridades não reconhecidas são omitidas. A presença de `ROLE_ADMIN` isoladamente não permite inferir `ROLE_USER`. O resultado é uma lista não nula, produzida com `toList()`.

Essa abordagem mantém a lista de papéis públicos explícita, evitando expor indiscriminadamente autoridades internas e mantendo a camada web independente dos detalhes da persistência.

#### Limites da representação

- Os papéis retornados descrevem a autenticação atual, não uma consulta em tempo real à tabela de contas.
- Uma alteração externa do papel persistido não implica atualização automática das autoridades de uma sessão já autenticada. Não foi introduzido um mecanismo de sincronização de papéis ou revogação de sessões.
- O campo `roles` não representa uma lista de todas as permissões de negócio nem garante acesso a qualquer recurso específico.
- A navegação administrativa no frontend pode consumir os papéis, mas não constitui uma barreira de segurança do backend.
- A autorização efetiva continua sendo aplicada pela cadeia Spring Security e pelas regras dos módulos responsáveis, incluindo propriedade e estado dos recursos.
- Uma resposta administrativa `403 Forbidden` não encerra, por si só, a sessão autenticada.
- A extensão não introduz gerenciamento de papéis, elevação de privilégios por API, novas dependências, alterações no encoder de senhas ou migrations.

### 11.5. Ordem das validações

A segurança da aplicação ocorre em diferentes níveis.

```text
Requisição HTTP
    |
    v
Filtros do Spring Security
    |
    v
Controller
    |
    v
Serviço de domínio
    |
    v
Entidades e repositories
```

Os filtros podem rejeitar a requisição antes que o controller ou os serviços de negócio sejam executados.

A proteção CSRF pode atuar antes da autenticação e da autorização.

Por isso, a ausência de autenticação não implica que toda requisição protegida por CSRF retornará necessariamente `401 Unauthorized`.

Uma falha CSRF pode produzir `403 Forbidden` antes da avaliação das demais condições.

No domínio, também existem decisões sobre a ordem das validações.

Na exclusão de installments, a propriedade é validada antes de verificar `DRAFT` ou `PUBLISHED`.

Isso evita revelar o estado de publicação a usuários não autorizados.

Na remoção de capas, a propriedade é validada antes de verificar a existência da capa.

Na exclusão de obras, a ordem é:

1. localizar e bloquear;
2. verificar propriedade;
3. consultar installments;
4. excluir somente quando permitido.

Na moderação, a autorização administrativa é aplicada antes da execução das operações de negócio.

Depois da autorização, o serviço valida a existência e o estado da denúncia.

Essa separação impede que usuários regulares executem transições administrativas.

### 11.6. Separação de conteúdo público

Os endpoints públicos apresentam somente conteúdo que atende às regras de publicação e visibilidade.

As condições principais são:

```text
Installment.status = PUBLISHED
Work.visibility = PUBLIC
```

Drafts e obras restritas são tratados como indisponíveis.

A descoberta pública não retorna obras `RESTRICTED`.

O conteúdo público de installments e páginas também respeita a visibilidade da obra.

A restrição não remove fisicamente o conteúdo.

A restauração permite que obras com conteúdo publicado voltem a ser disponibilizadas.

### 11.7. Respostas HTTP

O projeto utiliza códigos apropriados para autenticação, autorização e regras de negócio.

Entre eles:

```text
400 Bad Request
401 Unauthorized
403 Forbidden
404 Not Found
409 Conflict
```

A remoção de capas utiliza:

- `204` para remoção bem-sucedida;
- `204` quando a obra existe sem capa;
- `401` quando a autenticação é necessária;
- `403` para ausência de autorização ou falha CSRF;
- `404` quando a obra não existe.

A exclusão de obras utiliza:

- `204` quando a exclusão é permitida;
- `401` quando a autenticação é necessária;
- `403` para ausência de autorização ou falha CSRF;
- `404` para obra inexistente;
- `409` quando existem installments.

Os endpoints administrativos de moderação utilizam:

- `200` para consultas;
- `204` para transições concluídas;
- `400` para dados inválidos;
- `401` para ausência de autenticação;
- `403` para ausência de autoridade administrativa ou falha CSRF;
- `404` para recursos não encontrados;
- `409` para transições inválidas.

O projeto utiliza `ProblemDetail` em tratamentos específicos de exceções.

Para conflitos de transição da moderação, o tratamento HTTP utiliza o título:

```text
Invalid moderation transition
```

Os contratos detalhados estão em [API.md](API.md).

#### Configuração de segurança HTTP

A configuração está localizada em:

```text
src/main/java/metopa/identity/web/WebSecurityConfiguration.java
```

A classe configura a instância de `SecurityFilterChain` utilizada pelo Spring Security.

As responsabilidades incluem:

- integração com `AuthenticationProvider`;
- definição das regras de acesso público;
- proteção dos endpoints administrativos;
- autenticação obrigatória para os demais endpoints protegidos;
- configuração do login;
- configuração do logout;
- tratamento das falhas de autenticação;
- tratamento das falhas de autorização.

A configuração utiliza:

```text
@ConditionalOnWebApplication(
        type = ConditionalOnWebApplication.Type.SERVLET
)
```

Essa condição mantém a configuração HTTP restrita à execução web servlet.

O profile `reconciliation` continua operando sem inicializar o servidor HTTP.

#### Handlers de segurança

Os handlers possuem responsabilidades distintas.

| Componente | Responsabilidade |
|------------|------------------|
| `AuthenticationEntryPoint` | Representar situações em que a autenticação é necessária |
| Authentication failure handler | Representar tentativas de autenticação malsucedidas |
| `AccessDeniedHandler` | Representar rejeições de acesso, incluindo falhas CSRF |
| Authentication success handler | Confirmar autenticação bem-sucedida |
| Logout success handler | Confirmar encerramento de sessão |

As falhas de segurança utilizam o mecanismo compartilhado `writeProblem`.

Esse mecanismo escreve diretamente:

- o status HTTP;
- o tipo de conteúdo;
- a codificação UTF-8;
- o corpo JSON.

O tipo de conteúdo utilizado é:

```text
application/problem+json
```

O corpo contém os campos `title`, `status` e `detail`.

A resposta de autenticação obrigatória é:

```json
{
  "title": "Authentication required",
  "status": 401,
  "detail": "Authentication is required to access this resource."
}
```

A resposta de credenciais inválidas é:

```json
{
  "title": "Authentication failed",
  "status": 401,
  "detail": "Invalid username or password."
}
```

A resposta de acesso negado é:

```json
{
  "title": "Access denied",
  "status": 403,
  "detail": "Access to this resource is denied."
}
```

Essas respostas são produzidas pelos handlers do Spring Security.

O tratamento de exceções dos controllers e dos serviços de domínio permanece independente.

#### Inconsistência identificada durante a integração

Durante a implementação da infraestrutura HTTP do frontend, foi identificada uma inconsistência na resposta do backend para tentativas de login sem token CSRF.

A rejeição original produzida pela proteção CSRF correspondia a:

```http
403 Forbidden
```

Entretanto, o comportamento observado pelo cliente era:

```http
401 Unauthorized
```

Com o corpo:

```json
{
  "title": "Authentication required",
  "status": 401,
  "detail": "Authentication is required to access this resource."
}
```

Essa resposta não representava corretamente a causa original da rejeição.

A investigação identificou um processamento secundário de erro após a rejeição CSRF.

O tratamento de acesso negado utilizava o mecanismo de erro do servidor servlet, que podia encaminhar o processamento internamente para `/error`.

Como a requisição não estava autenticada e `/error` permanecia protegido pelas regras de segurança, o processamento secundário acionava a resposta de autenticação obrigatória.

O comportamento observado era:

```text
POST /api/auth/login
    |
    | Token CSRF ausente
    v
CsrfFilter
    |
    | Rejeição original
    v
403 Forbidden
    |
    | Tratamento padrão de erro
    v
Internal error dispatch to /error
    |
    | Recurso protegido
    v
AuthenticationEntryPoint
    |
    v
401 Unauthorized
```

O problema não estava na ausência de proteção CSRF.

A proteção estava ativa e rejeitava corretamente a requisição.

A inconsistência ocorria na representação final da rejeição HTTP após o processamento interno de erro.

#### Decisão arquitetural da correção

A solução adotada foi configurar explicitamente um `AccessDeniedHandler` em `WebSecurityConfiguration`.

O handler utiliza o mecanismo existente `writeProblem` para produzir diretamente a resposta de acesso negado.

Trecho representativo da configuração:

```text
.accessDeniedHandler(
        (request, response, accessDeniedException) ->
                writeProblem(
                        response,
                        HttpStatus.FORBIDDEN,
                        "Access denied",
                        "Access to this resource is denied."
                )
)
```

O `AccessDeniedHandler` define o status HTTP e escreve diretamente o corpo da resposta, sem utilizar `sendError` nesse fluxo.

O comportamento resultante é:

```text
POST /api/auth/login
    |
    | Token CSRF ausente
    v
CsrfFilter
    |
    v
AccessDeniedHandler
    |
    v
writeProblem()
    |
    v
403 Forbidden
application/problem+json
```

A rejeição original permanece representada pelo status correto.

O `AuthenticationEntryPoint` continua responsável pelas situações que exigem autenticação.

O handler de falha de login continua responsável pelas credenciais inválidas.

Essa abordagem preserva a separação entre:

- proteção CSRF;
- autenticação;
- autorização;
- representação HTTP das falhas de segurança.

#### Alternativas não adotadas

A correção não utiliza:

- desabilitação global da proteção CSRF;
- exclusão do login da proteção CSRF;
- exclusão do logout da proteção CSRF;
- autorização pública global do endpoint `/error`;
- autorização indiscriminada de dispatches de erro;
- substituição da autenticação por sessão;
- introdução de JWT;
- alterações nas regras de acesso aos endpoints administrativos.

Essas alternativas modificariam aspectos da configuração de segurança que não precisavam ser alterados para corrigir o comportamento observado.

A decisão priorizou uma alteração localizada, preservando as proteções existentes.

#### Preservação das responsabilidades

A correção permanece restrita à configuração HTTP de segurança.

Não foram introduzidos:

- novos módulos;
- novos serviços de domínio;
- novas entidades;
- novos repositories;
- novas dependências;
- novas migrations;
- novos endpoints;
- alterações no modelo de papéis de acesso.

As regras de autorização por propriedade continuam nos módulos responsáveis.

As regras de estado e visibilidade permanecem inalteradas.

A proteção CSRF permanece habilitada.

O endpoint `/error` continua sujeito às regras de segurança existentes.

#### Contrato resultante

| Situação | Resposta |
|----------|----------|
| Recurso protegido sem autenticação | `401 Unauthorized` |
| Login com CSRF válido e credenciais inválidas | `401 Unauthorized` |
| Login sem token CSRF | `403 Forbidden` |
| Login com token CSRF inválido | `403 Forbidden` |
| Logout sem token CSRF | `403 Forbidden` |
| Usuário autenticado sem autoridade administrativa | `403 Forbidden` |
| Login bem-sucedido | `200 OK` |
| Logout bem-sucedido | `200 OK` |

Uma requisição rejeitada pela proteção CSRF não deve ser interpretada automaticamente como ausência de autenticação.

Da mesma forma, uma tentativa de logout rejeitada pela proteção CSRF não deve encerrar a sessão autenticada.

A resposta `403 Forbidden` permanece genérica e não introduz códigos específicos para todas as possíveis causas de acesso negado.

### 11.8. Segurança da operação de manutenção

O profile `reconciliation` é uma alternativa de execução do backend, sem servidor HTTP.

O acesso à operação depende das permissões do operador sobre o ambiente, as credenciais PostgreSQL e o filesystem, não do papel `ADMIN` da API.

A separação de arquivos gerenciados, o `dry-run` padrão e a exigência de modo `delete` explícito reduzem riscos operacionais, mas não substituem a conferência do ambiente nem backups.

Não se deve utilizar `metopa_test` ou `metopa_ci` para reconciliar o storage de desenvolvimento ou produção.

A correção das respostas HTTP de segurança não altera o funcionamento do CLI de reconciliação.

### 11.9. Sessões e integração com o frontend

A autenticação baseada em sessão permanece como decisão arquitetural do MVP.

O backend utiliza o cookie `JSESSIONID` para identificar a sessão HTTP.

A existência do cookie não representa necessariamente autenticação bem-sucedida.

Sessões também podem existir antes do login, por exemplo, durante a obtenção de um token CSRF.

A verificação da autenticação utiliza:

```http
GET /api/auth/me
```

A extensão do contrato em `feature/current-user-roles` preserva o campo `username` e acrescenta `roles` como array de strings com os papéis efetivos da sessão. Para um usuário regular autenticado, a resposta HTTP 200 é:

```json
{
  "username": "reader",
  "roles": ["USER"]
}
```

Para um administrador autenticado:

```json
{
  "username": "moderator",
  "roles": ["USER", "ADMIN"]
}
```

Uma requisição não autenticada continua retornando HTTP 401 com `application/problem+json`, sem um objeto de usuário autenticado. Uma requisição autenticada com apenas autoridades não reconhecidas recebe um array vazio, não uma resposta de ausência de autenticação.

A lista de papéis pode orientar a navegação autenticada e administrativa da interface, mas a autorização efetiva permanece no servidor. O contrato detalhado está documentado em [API.md](API.md).

O frontend deve preservar os cookies retornados pelo servidor através dos mecanismos apropriados do cliente HTTP.

Não deve depender da extração manual do identificador da sessão para implementar um mecanismo próprio de autenticação.

#### Contexto da política SameSite

Durante a integração operacional do cadastro e da autenticação, a inspeção pelo Chrome DevTools confirmou HttpOnly, a rotação do identificador no login, a proteção CSRF e o funcionamento do logout. O header `Set-Cookie`, entretanto, não declarava explicitamente SameSite.

A pendência dizia respeito à configuração observável do cookie, não a uma mudança no contrato de autenticação ou a uma evidência de comprometimento da sessão. O objetivo foi estabelecer uma política explícita e verificável, sem depender do comportamento padrão do navegador.

#### Decisão arquitetural: configuração nativa do servidor

A branch `fix/session-cookie-samesite` adiciona uma propriedade ao arquivo `src/main/resources/application.properties`:

```properties
spring.application.name=metopa

server.servlet.session.cookie.same-site=lax
```

O suporte à propriedade foi confirmado nos metadados de `spring-boot-web-server-4.1.1.jar`, com tipo `org.springframework.boot.web.server.Cookie$SameSite`. O servidor servlet efetivamente resolvido pelo Maven é o Tomcat embarcado 11.0.24.

A responsabilidade pela emissão e configuração do cookie permanece no servidor servlet. O Spring Security continua responsável pela autenticação, pela proteção CSRF, pelas regras de autorização, pelo gerenciamento do contexto autenticado, pela rotação da sessão e por sua invalidação.

```text
application.properties
    |
    | server.servlet.session.cookie.same-site=lax
    v
Spring Boot / configuração do servidor servlet
    |
    v
Tomcat embarcado
    |
    | Set-Cookie: JSESSIONID=[REDACTED]; Path=/; HttpOnly; SameSite=Lax
    v
Cliente HTTP / navegador
```

A ordem dos atributos do header não constitui parte do contrato. O exemplo real, com o identificador oculto, é:

```http
Set-Cookie: JSESSIONID=[REDACTED]; Path=/; HttpOnly; SameSite=Lax
```

A decisão evita filtros personalizados de reescrita de headers, configuração programática de outro gerenciador de sessões, dependências adicionais ou mudanças no contrato do frontend. Não modifica `WebSecurityConfiguration.java`, os mecanismos de segurança existentes ou as migrations. A política Lax atende ao escopo de integração atual; não foi introduzida configuração SameSite=None ou Strict para outra topologia de implantação.

A política é definida uma única vez no recurso principal da aplicação. A configuração específica de testes foi transferida para `src/test/resources/config/application.properties`, para permitir o carregamento da configuração principal durante a suíte. A organização e a precedência dos recursos estão descritas na seção 12.

Referências: [configuração de cookies de sessão do Spring Boot](https://docs.spring.io/spring-boot/reference/web/servlet.html) e [configuração externalizada](https://docs.spring.io/spring-boot/reference/features/external-config.html).

#### Limites da decisão

A configuração foi validada com HTTP local e com o proxy de desenvolvimento do Vite, sem alteração no frontend. O navegador recebe e gerencia o cookie na origem `http://localhost:5173`, enquanto o proxy encaminha as requisições à API local.

A correção não substitui a proteção CSRF, não redefine os limites de autorização e não representa validação de todos os cenários cross-site. HTTPS, o atributo Secure e outras políticas de cookies para produção permanecem requisitos a avaliar na preparação para deployment.

#### Fluxo de autenticação

```text
Frontend
    |
    v
GET /api/auth/csrf
    |
    | token e contexto de sessão
    v
POST /api/auth/login
    |
    | credenciais + CSRF
    v
Spring Security
    |
    | autenticação bem-sucedida
    v
Rotação do identificador da sessão
    |
    | Set-Cookie com HttpOnly e SameSite=Lax
    v
Sessão autenticada
    |
    v
GET /api/auth/me
    |
    v
Identidade autenticada (username e roles)
```

Após a autenticação, o cliente deve aceitar o novo cookie emitido e obter um token CSRF adequado ao contexto atualizado antes de realizar novas operações protegidas.

O identificador anterior à rotação não pode recuperar a autenticação. A validação HTTP real confirmou a rejeição desse identificador com HTTP 401. A recuperação do estado de autenticação após recarregamento da interface continua utilizando `GET /api/auth/me`.

#### Fluxo de encerramento de sessão

```text
Frontend
    |
    v
POST /api/auth/logout
    |
    | sessão + CSRF válido
    v
Spring Security
    |
    v
Sessão invalidada
    |
    v
200 OK
```

Uma consulta subsequente a `/api/auth/me` retorna `401 Unauthorized` enquanto não houver nova autenticação bem-sucedida. A reutilização do identificador invalidado também foi rejeitada na validação HTTP real.

A invalidação da sessão ocorre no servidor e não depende da remoção imediata do cookie armazenado pelo navegador. A consulta da identidade autenticada, e não a mera presença do cookie, continua sendo a referência de autenticação.

Quando o logout é rejeitado pela proteção CSRF, a operação não deve produzir a invalidação da sessão como efeito da rejeição.

#### Responsabilidades da integração

| Responsabilidade | Backend | Frontend |
|------------------|---------|----------|
| Validar credenciais e aplicar a política de senha | Sim | Não |
| Codificar, persistir e verificar hashes de senhas | Sim | Não |
| Preservar a senha original e enviar dados de cadastro e login | Recebe | Sim |
| Gerenciar contexto autenticado no servidor | Sim | Não |
| Representar os papéis efetivos da autenticação atual | Sim | Consome |
| Controlar a apresentação e a navegação administrativa | Fornece o contrato | Sim |
| Definir os atributos do cookie servlet e aplicar a política SameSite | Sim, via Spring Boot/Tomcat | Não |
| Rotacionar e invalidar a sessão | Sim | Não |
| Validar autoridade de acesso | Sim | Não |
| Validar propriedade de recursos | Sim | Não |
| Emitir token CSRF | Sim | Não |
| Validar token CSRF | Sim | Não |
| Preservar cookies nas requisições | — | Sim, por meio do navegador/cliente HTTP |
| Enviar token CSRF nas operações protegidas | — | Sim |
| Representar o estado de autenticação na interface | — | Sim |
| Interpretar respostas HTTP | Produz | Consome |

O frontend pode utilizar informações de autenticação e autorização para controlar a apresentação da interface. A lista `roles` fornece os dados necessários para distinguir sessões autenticadas regulares e administrativas sem deduzir o papel a partir de nomes de usuário ou testar endpoints administrativos como mecanismo de descoberta.

Esse comportamento não substitui as verificações realizadas pelo backend. O planejamento de `feature/protected-navigation` utiliza o contrato estendido para navegação e feedback de acesso negado, mas sua implementação aguarda a consolidação da nova referência do backend.

#### Tratamento de respostas no frontend

O contrato HTTP deve permitir distinguir adequadamente:

- ausência de autenticação;
- credenciais inválidas;
- acesso negado;
- falhas CSRF;
- conflitos de domínio;
- falhas de infraestrutura.

Uma resposta `401 Unauthorized` durante o login pode representar credenciais inválidas.

Uma resposta `401 Unauthorized` durante a consulta de um recurso protegido pode representar ausência de autenticação.

Uma resposta `403 Forbidden` pode representar falha CSRF ou ausência de autorização suficiente.

A resposta `403` não implica automaticamente que a sessão deixou de existir.

O cliente deve considerar o contexto da requisição e, quando necessário, consultar o estado da autenticação.

A arquitetura não pressupõe que toda resposta `403 Forbidden` possa ser recuperada por uma nova obtenção de token CSRF.

### 11.10. Limites de segurança do MVP

A segurança implementada atende aos mecanismos definidos para o desenvolvimento e integração do MVP.

O sucesso dos testes não constitui uma avaliação completa de segurança de produção.

Uma futura implantação deverá considerar requisitos adicionais relacionados a:

- transporte seguro por HTTPS;
- configuração definitiva de cookies (incluindo Secure e requisitos da topologia de deployment);
- exposição de rede;
- gerenciamento de credenciais e segredos;
- observabilidade de segurança;
- políticas operacionais de moderação;
- configuração adequada de origens e integração entre aplicações;
- backups e recuperação;
- atualização de dependências;
- dimensionamento da codificação de senhas e avaliação de consumo de memória sob concorrência;
- avaliação de uma política futura de atualização gradual das credenciais BCrypt legadas.

Esses pontos não devem ser interpretados como funcionalidades adicionais já implementadas.

## 12. Testes de arquitetura e integração

A validação completa local de **26/12/2026**, na branch `feature/current-user-roles`, executou **530 testes com sucesso**, sem falhas, erros ou testes ignorados.

Comando:

```bash
./scripts/test-backend.sh
```

O script recria o banco dedicado de testes e executa `./mvnw clean verify`.

Resultado:

```text
Tests run: 530
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

A execução também concluiu o empacotamento do backend como JAR executável do Spring Boot, com duração total de aproximadamente 2 min 06 s.

### Histórico das validações

| Data | Etapa | Testes aprovados |
|------|-------|------------------|
| 21/11/2026 | Backend com moderação mínima | 441 |
| 28/11/2026 | Conclusão do backend MVP com reconciliação | 495 |
| 14/12/2026 | Correção das respostas HTTP de segurança | 504 |
| 21/12/2026 | Correção da codificação de senhas com Argon2id | 522 |
| 25/12/2026 | Política explícita SameSite=Lax para cookies de sessão | 524 |
| 26/12/2026 | Representação dos papéis efetivos no usuário autenticado | 530 |

A reconciliação introduziu 54 testes adicionais em relação à validação de 21 de novembro de 2026.

A correção das respostas de segurança introduziu nove novos testes de integração e ampliou as verificações de testes de autorização existentes.

Os checks pré-merge e pós-merge do Pull Request #40 foram concluídos com sucesso, consolidando a implementação da reconciliação na branch `main`.

A tag `backend-mvp-v0.1.0` permanece associada ao marco de 495 testes aprovados.

A correção das respostas HTTP de segurança foi integrada pelo PR #41, com validação pré-merge e pós-merge concluída e a tag `backend-mvp-v0.1.1` associada aos 504 testes.

A correção da codificação de senhas introduziu 18 novos testes: dez da configuração do encoder e oito de integração de cadastro e autenticação. A validação local totalizou 522 testes e a verificação operacional do JAR foi concluída. O PR #42 foi integrado à `main` com CI pré-merge e pós-merge bem-sucedidas, consolidando a tag `backend-mvp-v0.1.2` no merge commit `61c312a`.

A correção da política de cookies de sessão acrescentou dois testes de integração com servidor HTTP real, totalizando 524 testes aprovados localmente. As validações operacionais com o JAR e com o frontend também foram concluídas. O PR #43 foi integrado à `main` em 26 de dezembro de 2026, com CI pré-merge e pós-merge bem-sucedidas, consolidando a tag `backend-mvp-v0.1.3` no merge commit `0f14fdf`.

A extensão da consulta do usuário autenticado introduziu seis testes em `CurrentUserRolesIntegrationTests`, totalizando 530 testes aprovados localmente. A implementação e os testes foram registrados no commit `da2674e`; a validação operacional do JAR foi concluída com contas regulares e administrativas. A integração protegida e a publicação de `backend-mvp-v0.1.4` ainda são etapas posteriores.

### Cobertura arquitetural

A suíte valida:

- fronteiras entre módulos com Spring Modulith;
- regras de domínio;
- persistência real no PostgreSQL;
- autenticação;
- configuração efetiva dos cookies de sessão, rotação do identificador e rejeição da sessão anterior;
- codificação Argon2id e verificação de credenciais BCrypt legadas;
- compatibilidade da política de comprimento com senhas ASCII e multibyte;
- preservação da entrada original e da persistência dos hashes legados;
- autorização por propriedade;
- autorização por papéis;
- representação determinística dos papéis efetivos da autenticação atual;
- proteção CSRF;
- contratos Spring MVC;
- tratamento estruturado das respostas de segurança;
- preservação dos status HTTP de segurança;
- integração com servidor HTTP real;
- armazenamento e leitura binária;
- exclusões transacionais;
- compensação de uploads em rollback;
- substituição e remoção de capas;
- concorrência com transações independentes;
- bloqueios pessimistas;
- integridade referencial;
- descoberta pública;
- busca por título e gênero;
- paginação e ordenação;
- moderação administrativa;
- restrição e restauração de obras;
- auditoria;
- rollback das transições administrativas;
- proteção do conteúdo de obras restritas;
- inventário e validação de chaves e caminhos de storage;
- coordenação entre uploads e reconciliação por advisory locks;
- identificação, preservação e limpeza de arquivos gerenciados sem referência;
- execução e configuração do runner de reconciliação.

### Testes de capas

As operações de capas possuem cobertura para:

1. remoção após commit;
2. preservação após rollback;
3. remoção idempotente;
4. autorização por propriedade;
5. ausência de autenticação;
6. ausência de CSRF;
7. obra inexistente;
8. concorrência entre remoção e substituição;
9. exclusão física após commit;
10. ausência de limpeza física em rollback.

Os testes utilizam PostgreSQL e filesystem local quando necessário.

### Testes de exclusão de obras

`WorkDeletionIntegrationTests` valida cenários como:

1. exclusão de obra sem installments;
2. rejeição quando existe `DRAFT`;
3. rejeição quando existe `PUBLISHED`;
4. remoção da capa após commit;
5. preservação após rollback;
6. autorização por propriedade;
7. autenticação e CSRF;
8. obra inexistente;
9. concorrência entre exclusão e criação de installment;
10. integridade referencial;
11. remoção de referências dependentes.

Os cenários de concorrência utilizam transações independentes.

### Testes da descoberta pública

A descoberta possui cobertura em diferentes camadas.

**Repository — `InstallmentRepositoryTests`**

Valida:

- paginação de obras distintas;
- filtragem por gênero;
- busca por título;
- correspondência case-insensitive;
- combinação de filtros;
- ordenação;
- contagem;
- caracteres especiais;
- exclusão de obras restritas.

**Service — `PublicationServiceTests`**

Valida:

- seleção da consulta correta;
- normalização de títulos;
- escape de `%`, `_` e `!`;
- conversão para resumos públicos;
- metadados de paginação;
- páginas vazias;
- regras de visibilidade.

**HTTP — `PublishedWorkControllerTests`**

Valida:

- recebimento dos parâmetros;
- encaminhamento dos filtros;
- paginação;
- formato da resposta;
- validação HTTP.

**Integração — `PublishedWorkDiscoveryIntegrationTests`**

Valida:

- publicação e descoberta;
- exclusão de drafts;
- prevenção de duplicados;
- filtros de título e gênero;
- paginação e ordenação;
- contagem;
- caracteres especiais;
- ocultação de obras restritas;
- restauração de acesso público.

A integração também valida o ciclo de acesso público:

```text
PUBLIC
  ↓
200 OK

RESTRICTED
  ↓
404 Not Found

RESTORED
  ↓
200 OK
```

### Testes da moderação

A implementação possui testes unitários, de persistência, HTTP e integração.

| Classe ou grupo | Responsabilidade validada |
|-----------------|---------------------------|
| `ModerationReportTests` | Estados, decisões e transições |
| `ModerationServiceTests` | Operações de criação e regras de negócio |
| `ModerationServiceStartReviewTests` | Início de análise e rejeição de transições inválidas |
| `ModerationServiceResolveTests` | Decisões administrativas e regras de resolução |
| `ModerationReportRepositoryTests` | Persistência das denúncias |
| `ModerationAuditEntryTests` | Modelo dos eventos administrativos |
| `ModerationAuditEntryRepositoryTests` | Persistência da auditoria |
| `WorkReportControllerTests` | Contrato HTTP de registro de denúncias |
| Testes dos controllers administrativos | Autenticação, autorização, parâmetros e respostas HTTP |
| `AdminModerationResolveIntegrationTests` | Resolução, restrição, restauração e preservação da auditoria |
| `ModerationResolveTransactionIntegrationTests` | Consistência transacional das operações de resolução |
| `ModerationStartReviewConcurrencyIntegrationTests` | Transições concorrentes de análise |
| `ModerationStartReviewTransactionIntegrationTests` | Comportamento transacional e rollback do início de análise |

Os testes de integração utilizam autenticação e persistência reais quando necessário.

A cobertura inclui rejeição de operações duplicadas e inválidas, preservação do histórico administrativo e rollback de alterações relacionais.

### Testes da reconciliação

| Classe | Cenários principais |
|--------|---------------------|
| `LocalBinaryStorageTests` | Inventário, operações de arquivo, formato de chaves, contenção de caminhos e links simbólicos |
| `StorageOperationGuardIntegrationTests` | Compatibilidade entre locks compartilhados e espera entre locks compartilhados e exclusivos |
| `OrphanFileReconciliationServiceTests` | Identificação de candidatos, exclusão, falhas e coordenação transacional |
| `OrphanFileReconciliationIntegrationTests` | Preservação de referências, simulação, exclusão idempotente, concorrência e obras restritas |
| `OrphanFileReconciliationRunnerTests` | Modos de execução e propagação de falhas |
| `OrphanFileReconciliationRunnerConfigurationTests` | Ativação por profile e seleção do modo |

Os testes de repository verificam a recuperação das referências de capas e páginas.

Os testes de serviço verificam a aquisição do lock antes da gravação física e sua ausência nos uploads rejeitados.

Os cenários de integração utilizam PostgreSQL e filesystem local.

Incluem:

- possibilidade de um `dry-run` observar temporariamente um arquivo de upload não confirmado;
- espera de uploads durante o lock exclusivo;
- preservação de referências após a confirmação de um upload concorrente.

Foram realizadas seis validações operacionais via Maven:

1. inventário vazio em `dry-run`;
2. inventário com candidatos;
3. exclusão;
4. repetição da exclusão;
5. modo inválido;
6. modo padrão.

O JAR executável também foi validado em `dry-run`, com um candidato sintético, preservação dos dois arquivos do diretório temporário, encerramento do contexto e código de saída `0`.

O modo `delete` foi validado via Maven e por testes automatizados, não diretamente pelo JAR.

### Testes das respostas HTTP de segurança

A correção das respostas de segurança utiliza duas camadas complementares de validação.

| Classe | Responsabilidade |
|--------|------------------|
| `WebSecurityAuthorizationTests` | Regras de acesso e respostas de autorização |
| `SecurityErrorResponseIntegrationTests` | Comportamento completo das respostas de segurança através de servidor HTTP real |

#### Testes de autorização HTTP

A classe `WebSecurityAuthorizationTests` mantém seis testes automatizados.

As verificações existentes foram ampliadas para validar o comportamento das respostas produzidas pela configuração de segurança.

Esses testes complementam as verificações de autenticação e autorização dos módulos de negócio.

#### Testes com servidor HTTP real

A classe `SecurityErrorResponseIntegrationTests` utiliza uma aplicação Spring Boot com servidor web real em uma porta aleatória.

Essa estratégia permite exercitar:

- cadeia real de filtros do Spring Security;
- proteção CSRF;
- processamento de login;
- gerenciamento de cookies;
- manutenção da sessão autenticada;
- processamento de logout;
- autorização HTTP;
- respostas produzidas pelo servidor servlet.

A utilização de um servidor HTTP real é relevante porque a inconsistência investigada envolvia o processamento interno de erros pelo ambiente servlet.

Testes utilizando exclusivamente uma representação simulada da camada HTTP podem não reproduzir integralmente esse comportamento.

Os nove cenários de regressão abrangem:

1. tentativa de login sem token CSRF;
2. tentativa de login com token CSRF inválido;
3. tentativa de login com CSRF válido e credenciais inválidas;
4. autenticação bem-sucedida;
5. tentativa de logout sem CSRF, preservando a autenticação;
6. logout bem-sucedido com CSRF válido;
7. acesso anônimo a recurso protegido;
8. acesso anônimo direto a `/error`;
9. acesso anônimo à descoberta pública.

A validação específica confirmou:

```text
SecurityErrorResponseIntegrationTests

Tests run: 9
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

A validação de `WebSecurityAuthorizationTests` confirmou:

```text
Tests run: 6
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

Os seis testes de autorização já existentes não representam seis novos testes adicionados à contagem total.

O aumento da suíte de 495 para 504 corresponde aos nove novos testes de integração.

#### Regressão do contrato de segurança

Os testes verificam que a correção não transforma recursos protegidos em recursos públicos.

Também verificam que a proteção CSRF continua rejeitando requisições inválidas.

O objetivo não é apenas confirmar o novo status `403`, mas demonstrar que os demais mecanismos continuam apresentando os comportamentos esperados.

O acesso a recursos públicos permanece disponível.

O acesso a recursos protegidos permanece condicionado à autenticação e à autorização.

#### Validação operacional através do JAR

Além dos testes automatizados, a aplicação foi executada diretamente através do JAR produzido pelo Maven.

O ambiente utilizado incluiu:

- Tomcat embarcado;
- PostgreSQL real;
- banco `metopa_test`;
- credenciais configuradas explicitamente;
- armazenamento temporário isolado;
- servidor HTTP vinculado à interface `127.0.0.1`;
- porta `8080`;
- logs de segurança em nível `DEBUG` durante a investigação.

As 18 migrations existentes foram validadas pelo Flyway.

Foram executadas requisições HTTP reais através de `curl`.

Resultados:

| Cenário | Antes da correção | Depois da correção |
|---------|-------------------|--------------------|
| `GET /api/auth/me` sem autenticação | `401` | `401` |
| `POST /api/auth/login` sem CSRF | `401` incorreto | `403` |
| `GET /error` sem autenticação | `401` | `401` |

As respostas apresentaram o formato `application/problem+json` e os campos estruturados esperados.

A validação confirmou que o comportamento corrigido também está presente na aplicação empacotada, fora da execução dos testes automatizados.

A realização dessa validação não modifica o contrato de execução do CLI de reconciliação.

### Testes da codificação de senhas

A correção é validada em duas camadas complementares:

| Classe | Testes | Responsabilidade |
|--------|-------:|------------------|
| `SecurityConfigurationTests` | 10 | Algoritmo padrão, compatibilidade BCrypt, parâmetros, salts independentes, verificação de senhas e comprimento dos hashes |
| `UserRegistrationIntegrationTests` | 8 | Cadastro e autenticação por HTTP real, política de senha, preservação da entrada, persistência e compatibilidade legada |

Os testes de regressão verificam a aceitação de senhas ASCII e multibyte de 128 caracteres, a distinção de senhas após os primeiros 72 bytes e a rejeição de credenciais incorretas. Os testes de cadastro verificam os limites de 12 e 128 caracteres, respostas de erro para 11 e 129, ausência de credenciais na resposta, autenticação das contas e preservação de espaços e da representação Unicode.

A integração utiliza PostgreSQL real e servidor HTTP para validar a execução da configuração completa, e inclui uma conta BCrypt legada cujo hash permanece inalterado depois do login.

Os testes existentes de autenticação (5), autorização HTTP (6) e respostas HTTP de segurança (9) também foram executados com sucesso.

A validação operacional utilizou o JAR executável, banco `metopa_test`, armazenamento temporário e requisições contra `127.0.0.1:8080`. Foram confirmados cadastro com 128 bytes ASCII e 256 bytes UTF-8, persistência Argon2id com 105 caracteres, autenticação correta, falhas com HTTP 401, proteção CSRF com HTTP 403 e compatibilidade BCrypt. As contas sintéticas e o diretório temporário foram removidos após a validação.

Além dos testes funcionais, foram executadas três rodadas de aquecimento e vinte rodadas de medição por cenário, com sessões independentes e requisições sequenciais. As 60 autenticações medidas foram bem-sucedidas. Consulte [TESTING.md](TESTING.md) para a metodologia e os resultados completos.

### Testes da política de cookies de sessão

A classe `SessionCookieIntegrationTests` utiliza `@SpringBootTest` com servidor HTTP real em porta aleatória e clientes HTTP independentes, permitindo verificar os headers de resposta do Tomcat e o contexto de sessão mantido pelo cliente.

| Cenário | Responsabilidade |
|---------|------------------|
| Emissão inicial de `JSESSIONID` ao obter CSRF | Confirmar HttpOnly e SameSite=Lax |
| Login com sessão anônima e CSRF válido | Confirmar rotação do identificador, preservação dos atributos, autenticação com o novo identificador e rejeição do anterior |

Os dois testes falharam inicialmente pela ausência de SameSite no cookie (RED) e foram aprovados após a correção da configuração (GREEN). Os nove testes de `SecurityErrorResponseIntegrationTests` e os seis testes de `WebSecurityAuthorizationTests` também foram aprovados, totalizando 17 testes focados. A suíte completa de 524 testes passou sem falhas, erros ou testes ignorados.

A validação operacional iniciou o JAR em `127.0.0.1:8080` com banco `metopa_test`, storage temporário e configuração SameSite proveniente do próprio artefato. O arquivo de configuração exclusivo de testes não está empacotado no JAR.

O ciclo HTTP real confirmou cadastro, login, rotação, HttpOnly e SameSite=Lax antes e depois da autenticação, consulta autenticada, rejeição do identificador anterior, logout sem CSRF com sessão preservada, logout válido e rejeição da sessão invalidada.

A integração com o frontend no commit `04a9398` (PR #11) confirmou a mesma política no header e no armazenamento de cookies do Chrome, a compatibilidade com o cadastro e o login, a persistência da autenticação após recarregamento e o encerramento de sessão. Não foram necessárias mudanças no frontend. As duas contas sintéticas e o storage temporário foram removidos após a validação.

Os testes HTTP verificam a configuração efetivamente emitida pelo servidor, mas não reproduzem todas as regras de envio de cookies do navegador. A validação manual do Chrome complementa essa cobertura na topologia local atual, sem validar todos os cenários cross-site. Consulte [TESTING.md](TESTING.md) para os detalhes.

### Testes dos papéis efetivos do usuário autenticado

A classe `CurrentUserRolesIntegrationTests` utiliza `@SpringBootTest` e `@AutoConfigureMockMvc` para verificar a integração do contrato HTTP com a configuração de segurança, incluindo autenticação de contas persistidas e autenticações sintéticas destinadas a exercitar a projeção das autoridades.

| Cenário | Responsabilidade |
|---------|------------------|
| Acesso anônimo | HTTP 401, sem campos de usuário autenticado |
| Conta regular autenticada | Preservação de `username` e retorno de `["USER"]` |
| Conta administrativa autenticada | Preservação de `username` e retorno de `["USER", "ADMIN"]` |
| Autoridades reconhecidas fora de ordem, duplicadas e desconhecidas | Ordem determinística, ausência de duplicatas e exposição apenas dos valores reconhecidos |
| Autenticação com somente `ROLE_ADMIN` | Retorno de `["ADMIN"]`, sem inferir `USER` |
| Autenticação com autoridades não reconhecidas | Retorno de array vazio, não nulo |

Na etapa RED, cinco dos seis testes falharam pela ausência de `$.roles` na resposta; a validação da resposta anônima já passou. Na etapa GREEN, os seis testes passaram após a extensão do controller e do DTO.

Também foram executadas com sucesso verificações de regressão dos serviços de identidade, autenticação, autorização administrativa, respostas HTTP de segurança, cookies de sessão e cadastro. A suíte consolidada passou com 530 testes, sem falhas, erros ou testes ignorados.

A validação operacional complementar utilizou o JAR executável, PostgreSQL `metopa_test`, storage temporário e clientes HTTP independentes conectados a `127.0.0.1:8080`. Duas contas sintéticas foram cadastradas como `USER`, e uma foi promovida exclusivamente no banco de testes antes do login, para exercitar a autenticação administrativa real. Essa preparação não representa uma funcionalidade de elevação de papéis pela API.

Os resultados confirmaram:

| Cenário | Resultado |
|---------|-----------|
| Consulta anônima do usuário atual | HTTP 401 |
| Login sem CSRF | HTTP 403 |
| Cadastro das contas de teste | HTTP 201 |
| Login com CSRF válido | HTTP 200; rotação da sessão, Path=/, HttpOnly e SameSite=Lax |
| Consulta com o identificador anterior à rotação | HTTP 401 |
| Consulta autenticada como USER | HTTP 200; username e `["USER"]` |
| Acesso USER a `GET /api/admin/moderation/reports` | HTTP 403; sessão preservada |
| Consulta autenticada como ADMIN | HTTP 200; username e `["USER", "ADMIN"]` |
| Acesso ADMIN a `GET /api/admin/moderation/reports` | HTTP 200 |
| Logout sem CSRF | HTTP 403; sessão e papéis preservados |
| Logout com CSRF válido | HTTP 200; consulta subsequente e identificador invalidado rejeitados com HTTP 401 |

As sessões permaneceram independentes, inclusive após o logout de um dos usuários. As duas contas temporárias foram excluídas de `metopa_test`, com confirmação de zero registros remanescentes; o diretório temporário foi verificado vazio.

Os testes MockMvc validam a integração da aplicação e a representação HTTP; a execução do JAR confirma adicionalmente o comportamento do servidor real e dos cookies de sessão. A integração com a futura navegação protegida do frontend será validada na branch correspondente, após publicação da nova referência. Consulte [TESTING.md](TESTING.md) para a estratégia de testes.

### Isolamento do ambiente de testes

O ambiente local separa o banco de desenvolvimento `metopa` do banco de testes `metopa_test`, utilizando o mesmo serviço PostgreSQL.

| Recurso | Desenvolvimento | Testes locais | CI |
|---------|-----------------|---------------|----|
| Banco | `metopa` | `metopa_test` | `metopa_ci` |
| Storage padrão | `storage/` | `target/test-storage/` | `target/test-storage/` |
| Persistência do ambiente | Persistente | Descartável | Temporária |

O arquivo:

```text
src/test/resources/config/application.properties
```

Desabilita a integração automática do Docker Compose, configura a URL de `metopa_test`, limita o pool Hikari e define `target/test-storage` como raiz padrão de testes.

Cenários específicos podem sobrescrever essa raiz.

#### Organização e precedência da configuração

Antes da correção SameSite, a configuração específica dos testes utilizava um arquivo de mesmo nome que a configuração principal, na raiz dos recursos de testes. Essa organização podia sombrear a configuração principal no classpath de testes.

A branch `fix/session-cookie-samesite` moveu o arquivo específico de testes para o diretório `config/`, sem alterar seu conteúdo:

```text
src/
├── main/
│   └── resources/
│       ├── application.properties
│       └── application-reconciliation.properties
└── test/
    └── resources/
        └── config/
            └── application.properties
```

O Spring Boot carrega os arquivos `application.properties` na raiz do classpath e no subdiretório `config/`. A configuração no subdiretório possui precedência sobre os valores da raiz para as mesmas chaves. Assim, durante os testes, a configuração principal é carregada e os valores específicos do ambiente de testes são aplicados como substituições, preservando também as propriedades exclusivas da aplicação.

A política de cookies permanece declarada exclusivamente no arquivo principal, sem replicação da propriedade SameSite na configuração de testes. Isso permite que os testes de integração verifiquem a política real da aplicação e identifiquem sua eventual remoção.

| Localização | Responsabilidade |
|-------------|------------------|
| `src/main/resources/application.properties` | Nome da aplicação e política de cookies de sessão |
| `src/main/resources/application-reconciliation.properties` | Configuração específica da execução CLI de reconciliação |
| `src/test/resources/config/application.properties` | Substituições específicas de testes (Docker Compose, datasource, pool e storage) |

O JAR executável contém os dois arquivos de configuração principais, sem a configuração exclusiva de testes. A inspeção do JAR confirmou a presença da propriedade SameSite no artefato. As variáveis de ambiente do script local e do CI continuam fornecendo as configurações de datasource necessárias em seus respectivos ambientes.

A relocação não exige alteração de scripts, workflows ou profiles. A suíte completa e a validação operacional confirmaram o funcionamento da configuração.

#### Preparação do ambiente

O script:

```text
scripts/test-backend.sh
```

Verifica a disponibilidade do PostgreSQL e a configuração do banco de desenvolvimento, recria somente `metopa_test` e configura o datasource por variáveis de ambiente.

Sem argumentos, executa `clean verify`.

Com uma classe, executa `clean test` para essa classe.

O Flyway recria o schema a partir das migrations versionadas.

O script isola execuções consecutivas, não cada teste individual.

Não deve ser executado simultaneamente em mais de um processo que utilize o mesmo banco.

Os testes de integração podem confirmar transações, de modo que o isolamento não depende exclusivamente de rollback automático.

O acesso por Maven ou IDE fora do script exige configuração correta de credenciais e datasource e pode acumular registros entre execuções.

As variáveis exportadas pelo script permanecem no processo de execução correspondente e não são automaticamente propagadas ao terminal após sua conclusão.

Os bancos utilizam o mesmo servidor e usuário local, portanto a separação não constitui isolamento de privilégios.

Durante validações operacionais que utilizam `metopa_test`, a execução do servidor deve ser encerrada antes da recriação desse banco pelo script.

### Integração contínua do backend

O projeto possui um workflow GitHub Actions.

O ambiente utiliza:

- Java 25;
- PostgreSQL 18.6;
- Maven Wrapper;
- execução da suíte;
- empacotamento da aplicação.

Comando:

```bash
./mvnw -B -ntp clean verify
```

O CI utiliza um serviço PostgreSQL próprio com banco `metopa_ci`, sem depender do Docker Compose local ou do script de recriação.

As variáveis de ambiente do workflow substituem a URL local de testes e fornecem as credenciais do serviço.

O workflow valida Pull Requests direcionados à `main` e alterações integradas à branch principal.

A branch `main` possui regras de proteção que exigem a utilização de Pull Requests e aprovação das verificações automatizadas obrigatórias antes do merge.

O processo também inclui a validação posterior à integração na branch principal.

A execução local continua recomendada antes de abrir Pull Requests.

### Limites da validação

Os testes aumentam a confiança na implementação, mas não garantem ausência de todos os defeitos possíveis.

Em especial:

- testes de concorrência exercitam cenários definidos;
- callbacks transacionais e reconciliação manual não eliminam todas as falhas de filesystem;
- advisory locks protegem apenas os fluxos cooperativos no mesmo banco;
- testes de respostas HTTP não representam uma avaliação completa de segurança;
- a quantidade de testes não equivale a uma medição de cobertura de código;
- a cobertura de moderação não substitui políticas futuras de operação;
- o sucesso do CI não significa que mecanismos ainda planejados estejam implementados;
- a validação local não substitui a aprovação das verificações obrigatórias de integração.

A estratégia completa está documentada em [TESTING.md](TESTING.md).

## 13. Princípios de evolução

A evolução do Metopa segue algumas diretrizes:

- preservar os limites entre módulos;
- manter regras de negócio próximas de seus domínios;
- evitar dependências JPA diretas entre módulos;
- utilizar APIs públicas para comunicação interna;
- encapsular detalhes de armazenamento;
- reforçar integridade com constraints PostgreSQL;
- proteger operações concorrentes quando necessário;
- utilizar transações para alterações relacionadas;
- preservar histórico de auditoria;
- não confundir visibilidade com exclusão de conteúdo;
- introduzir abstrações conforme necessidades concretas;
- desenvolver incrementos pequenos;
- validar alterações com testes automatizados;
- implementar testes de regressão para defeitos identificados;
- registrar decisões e limitações arquiteturais;
- priorizar paginação no banco;
- documentar acoplamentos SQL;
- avaliar otimizações com medições;
- preservar os mecanismos de segurança existentes durante correções;
- validar os contratos de integração através de HTTP real quando necessário;
- utilizar CI na integração das alterações;
- preservar referências históricas relevantes do projeto.

### Estado atual do backend MVP

As seguintes etapas do roadmap foram concluídas:

- [x] Contas de usuários e autenticação baseada em sessão.
- [x] Catálogo de obras.
- [x] Gerenciamento de capas.
- [x] Publicação e leitura de installments e páginas.
- [x] Biblioteca pessoal.
- [x] Progresso de leitura.
- [x] Paginação da descoberta pública.
- [x] Busca parcial por título.
- [x] Combinação dos filtros de título e gênero.
- [x] Moderação mínima.
- [x] Autorização administrativa por papéis.
- [x] Restrição e restauração de obras.
- [x] Auditoria administrativa.
- [x] Reconciliação de arquivos órfãos.
- [x] Isolamento do ambiente de testes.
- [x] Integração contínua.
- [x] Consolidação do marco `backend-mvp-v0.1.0`.

O escopo funcional planejado para o backend MVP está implementado, validado e integrado à branch `main`.

O marco está identificado pelo commit `4bfc47e` e pela tag anotada `backend-mvp-v0.1.0`, criada em 29 de novembro de 2026.

Esse marco permanece preservado como referência histórica.

### Evolução decorrente da integração com o frontend

A implementação do frontend ocorre em um repositório independente.

A fundação técnica do frontend inclui:

- configuração da arquitetura;
- ferramentas de desenvolvimento;
- integração contínua;
- estrutura principal da aplicação;
- design tokens;
- componentes compartilhados;
- infraestrutura compartilhada de comunicação HTTP.

A branch `feature/http-client` foi integrada em 12 de dezembro de 2026 através do Pull Request #9 do frontend.

O merge está identificado pelo commit `28a8fba`, com 146 testes automatizados aprovados e sucesso nas verificações pré-merge e pós-merge.

A integração real identificou a necessidade de corrigir a representação das falhas CSRF no backend.

A branch `fix/security-error-responses` implementou essa correção sem introduzir uma mudança na arquitetura de autenticação. Sua integração foi concluída em 15 de dezembro de 2026 pelo PR #41, merge commit `2c9134e`.

Estado da correção das respostas HTTP (tag `backend-mvp-v0.1.1`):

- [x] Reprodução da inconsistência.
- [x] Identificação do processamento secundário de erro.
- [x] Configuração explícita de `AccessDeniedHandler`.
- [x] Preservação dos mecanismos existentes de segurança.
- [x] Testes de regressão com servidor HTTP real.
- [x] Validação completa local dos 504 testes.
- [x] Validação operacional através do JAR.
- [x] Consolidação da documentação.
- [x] Integração à branch `main`.
- [x] Validação pré-merge e pós-merge.
- [x] Publicação da tag `backend-mvp-v0.1.1`.

A branch `feature/session-authentication` do frontend foi integrada pelo PR #10, merge commit `492103f`, com 267 testes aprovados. A incompatibilidade de codificação de senhas identificada durante a verificação do contrato de cadastro motivou a correção independente `fix/password-encoding`.

Estado da correção de codificação de senhas (tag `backend-mvp-v0.1.2`):

- [x] Diagnóstico da incompatibilidade BCrypt.
- [x] Testes de regressão do encoder e do cadastro.
- [x] Introdução da dependência Bouncy Castle.
- [x] Configuração Argon2id com verificação legada BCrypt.
- [x] Preservação da política de senha, da segurança HTTP e do schema.
- [x] Validação de cadastro, autenticação e persistência.
- [x] Validação completa local de 522 testes.
- [x] Validação operacional do JAR, desempenho local e limpeza de recursos temporários.
- [x] Consolidação da documentação.
- [x] Integração protegida pelo PR #42 e CI.
- [x] Validação pós-merge.
- [x] Publicação da tag `backend-mvp-v0.1.2` em 22 de dezembro de 2026 (merge commit `61c312a`).

A branch `feature/user-registration` do frontend foi integrada em 24 de dezembro de 2026 pelo PR #11 (merge commit `04a9398`), com 381 testes aprovados em 27 arquivos, CI pré-merge e pós-merge bem-sucedidas e referência de integração `backend-mvp-v0.1.2`.

Durante a validação real desse fluxo, a ausência de SameSite explícito motivou a correção independente `fix/session-cookie-samesite`.

Estado da correção da política de cookies de sessão (tag `backend-mvp-v0.1.3`):

- [x] Diagnóstico da ausência do atributo SameSite explícito no ambiente local.
- [x] Testes de regressão com servidor HTTP real (RED).
- [x] Configuração nativa do Spring Boot para SameSite=Lax (GREEN).
- [x] Relocação da configuração exclusiva de testes, sem duplicação da política.
- [x] Preservação de HttpOnly, rotação, invalidação da sessão, CSRF e autorização.
- [x] Validação completa local de 524 testes.
- [x] Validação operacional do JAR e dos contratos HTTP.
- [x] Validação da integração com o frontend no Chrome DevTools.
- [x] Limpeza das contas sintéticas e do storage temporário.
- [x] Revisão final consolidada da documentação técnica.
- [x] Integração protegida pelo PR #43 e CI.
- [x] Validação pós-merge.
- [x] Publicação da tag `backend-mvp-v0.1.3` em 26 de dezembro de 2026 (merge commit `0f14fdf`).

A branch `feature/protected-navigation` do frontend foi iniciada em 26 de dezembro de 2026, como quarta branch do M03 — HTTP and Authentication, a partir da main no commit `04a9398`, com baseline de 381 testes aprovados. Durante a verificação inicial dos contratos, a necessidade de expor os papéis efetivos da autenticação motivou a extensão independente `feature/current-user-roles` no backend.

Essa evolução é uma extensão aditiva do contrato de identidade, não uma correção de defeito na autorização administrativa existente.

Estado da extensão do usuário autenticado (referência `backend-mvp-v0.1.4` planejada):

- [x] Verificação do contrato existente e do mapeamento de autoridades.
- [x] Testes de regressão do campo `roles` (RED).
- [x] Extensão de `AuthenticationController` e `CurrentUserResponse` (GREEN).
- [x] Derivação dos papéis da autenticação atual, sem consulta adicional à persistência.
- [x] Preservação de username, autenticação por sessão, CSRF, HttpOnly, SameSite=Lax, rotação e autorização.
- [x] Preservação das dependências, entidades e migrations existentes.
- [x] Validação completa local de 530 testes e empacotamento do JAR.
- [x] Commit e push da implementação e dos testes (`da2674e`).
- [x] Validação operacional de sessões USER e ADMIN, acesso administrativo e logout.
- [x] Remoção das contas sintéticas e verificação do storage temporário vazio.
- [ ] Revisão final consolidada da documentação técnica.
- [ ] Integração protegida pelo Pull Request e CI.
- [ ] Validação pós-merge.
- [ ] Publicação da tag `backend-mvp-v0.1.4`.

Os marcos `backend-mvp-v0.1.0`, `backend-mvp-v0.1.1`, `backend-mvp-v0.1.2` e `backend-mvp-v0.1.3` permanecem preservados. A última referência publicada é `backend-mvp-v0.1.3`, correspondente ao merge commit `0f14fdf`.

A branch `feature/protected-navigation` permanece pausada no incremento de verificação dos contratos, sem alterações de implementação. A retomada utilizará a nova referência consolidada para proteção de rotas autenticadas, navegação administrativa, destinos internos seguros após login e feedback de acesso negado. Essas funcionalidades da interface ainda não foram implementadas nem validadas operacionalmente.

O desenvolvimento do frontend não elimina a necessidade de evolução incremental do backend.

Defeitos, ajustes de contrato e necessidades arquiteturais identificados durante a integração devem ser avaliados e tratados sem descaracterizar as decisões existentes.

### Evoluções futuras possíveis

Outras necessidades poderão ser avaliadas posteriormente:

- armazenamento binário fora do filesystem local;
- mecanismos duráveis de limpeza e agendamento de reconciliação, quando necessários;
- observabilidade adicional;
- revisão das estratégias de consistência;
- otimização da busca por título com `pg_trgm`;
- revisão do acoplamento SQL entre módulos;
- redução de consultas individuais na recuperação de resumos;
- estratégias adicionais de pesquisa;
- evolução dos recursos de moderação;
- implementação e integração dos demais fluxos do frontend MVP;
- evolução da infraestrutura de deployment;
- avaliação de requisitos adicionais de segurança para produção;
- avaliação de atualização gradual de hashes legados e de dimensionamento do encoder em produção.

Essas possibilidades não constituem funcionalidades já implementadas.

A adoção de novas tecnologias deverá ser orientada por necessidades concretas, medições e evidências.

## Documentação relacionada

- [README — Visão geral do Metopa](../README.md)
- [API HTTP](API.md)
- [Estratégia de testes](TESTING.md)
- [Repositório do frontend](https://github.com/WardAndre/metopa-frontend)
