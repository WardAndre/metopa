# Metopa — Estratégia de Testes

Documentação da estratégia de testes automatizados do backend do Metopa.

Os testes são utilizados para validar regras de domínio, persistência, autenticação, autorização, proteção CSRF, contratos HTTP, modularidade, descoberta pública, moderação administrativa, armazenamento binário, consistência transacional, concorrência e reconciliação de arquivos órfãos.

O projeto utiliza Java 25, Spring Boot 4.1.1, Spring Modulith 2.1.1, Spring Security Crypto 7.1.1, Bouncy Castle 1.87, JUnit, Mockito, Spring Test e PostgreSQL 18.6.

## 1. Estado atual

A última execução local completa da suíte apresentou:

```text
Tests run: 530
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

A execução foi realizada em **26 de dezembro de 2026**, durante o desenvolvimento da branch:

```text
feature/current-user-roles
```

Comando utilizado:

```bash
./scripts/test-backend.sh
```

O script recriou o banco `metopa_test` e executou `./mvnw clean verify`.

O tempo total registrado foi de aproximadamente 2 minutos e 06 segundos.

O Maven também concluiu a geração e o reempacotamento do artefato executável:

```text
target/metopa-0.0.1-SNAPSHOT.jar
```

A extensão da consulta do usuário autenticado acrescentou seis testes em `CurrentUserRolesIntegrationTests` à baseline de 524 testes. A resposta de `GET /api/auth/me` preserva `username` e apresenta `roles`, uma lista determinística de papéis públicos derivados das autoridades efetivas da autenticação atual.

Os novos testes verificam a resposta anônima, os papéis das contas USER e ADMIN, a ordem e ausência de duplicatas, a exclusão de autoridades não reconhecidas e a ausência de inferência de papéis não concedidos. A validação operacional do JAR confirmou o contrato HTTP, a autorização administrativa e o ciclo de sessão de duas contas independentes, preservando HttpOnly, SameSite=Lax, rotação, CSRF e logout.

A implementação e os testes estão registrados no commit `da2674e`. A revisão documental, a integração protegida à `main`, os checks pré-merge e pós-merge e a publicação de `backend-mvp-v0.1.4` são etapas posteriores à validação local. A última referência publicada é `backend-mvp-v0.1.3`, consolidada pelo PR #43 em 26/12/2026.

### Referência histórica do backend MVP

O backend MVP foi concluído em 29 de novembro de 2026, após a integração da reconciliação de arquivos órfãos pelo Pull Request #40.

| Informação | Valor |
|------------|-------|
| Tag | `backend-mvp-v0.1.0` |
| Commit de referência | `4bfc47e` |
| Testes aprovados | 495 |
| Módulos | 8 |
| Migrations Flyway | 18 |
| CI pré-merge | Aprovado |
| CI pós-merge | Aprovado |

A tag permanece como referência histórica imutável da conclusão do backend MVP.

A correção posterior das respostas de segurança não altera essa tag.

A segunda referência foi consolidada em 15 de dezembro de 2026:

| Informação | Valor |
|------------|-------|
| Tag | `backend-mvp-v0.1.1` |
| Commit de referência | `2c9134e` |
| Pull Request | #41 |
| Testes aprovados | 504 |
| CI pré-merge | Aprovado |
| CI pós-merge | Aprovado |

A terceira referência foi publicada em 22 de dezembro de 2026, após a correção da codificação de senhas:

| Informação | Valor |
|------------|-------|
| Tag | `backend-mvp-v0.1.2` |
| Commit de referência | `61c312a` |
| Pull Request | #42 |
| Testes aprovados | 522 |
| CI pré-merge | Aprovado |
| CI pós-merge | Aprovado |

A quarta referência foi publicada em 26 de dezembro de 2026, após a correção da política de cookies de sessão:

| Informação | Valor |
|------------|-------|
| Tag | `backend-mvp-v0.1.3` |
| Commit de referência | `0f14fdf` |
| Pull Request | #43 |
| Testes aprovados | 524 |
| CI pré-merge | Aprovado |
| CI pós-merge | Aprovado |

As quatro referências permanecem preservadas. A branch `feature/current-user-roles` parte de `0f14fdf`, com 530 testes aprovados localmente. A tag `backend-mvp-v0.1.4` está planejada para após a integração protegida e a validação pós-merge.

### Histórico de validações

| Data | Testes aprovados | Contexto |
|------|------------------|----------|
| 29/10/2026 | 258 | Remoção de capas |
| 02/11/2026 | 273 | Exclusão de obras e integridade referencial |
| 07/11/2026 | 304 | Descoberta pública paginada e busca por título |
| 21/11/2026 | 441 | Moderação mínima, visibilidade, autorização administrativa e auditoria |
| 28/11/2026 | 495 | Reconciliação de arquivos órfãos, segurança do filesystem, advisory locks e ambiente isolado de testes |
| 14/12/2026 | 504 | Correção das respostas HTTP de segurança e testes com servidor HTTP real |
| 21/12/2026 | 522 | Argon2id, política de senhas, cadastro, autenticação e compatibilidade BCrypt |
| 25/12/2026 | 524 | Política explícita de cookies de sessão, HttpOnly, rotação e validação com servidor HTTP real |
| 26/12/2026 | 530 | Papéis efetivos na consulta do usuário autenticado, regressão de autorização e validação operacional |

O histórico representa as validações completas registradas durante o desenvolvimento.

A evolução de 304 para 441 testes inclui ajustes e testes de regressão relacionados aos módulos existentes.

A evolução de 441 para 495 testes acrescentou 54 testes, além de ajustes nos testes existentes.

A evolução de 495 para 504 testes acrescentou nove testes de integração relacionados às respostas de segurança.

Os seis testes existentes de `WebSecurityAuthorizationTests` também foram revisados, sem aumentar a quantidade de testes dessa classe.

A evolução de 504 para 522 testes acrescentou dez testes de configuração de codificação de senhas e oito testes de integração do cadastro e autenticação.

A evolução de 522 para 524 testes acrescentou dois testes de integração em `SessionCookieIntegrationTests`. Os testes de respostas de segurança e autorização existentes permanecem na suíte.

A evolução de 524 para 530 testes acrescentou seis testes em `CurrentUserRolesIntegrationTests`. A extensão é aditiva e não altera a quantidade de testes das classes existentes.

A quantidade de testes não representa, isoladamente, uma medida de qualidade ou cobertura percentual.

### Evolução da cobertura

A exclusão de obras introduziu cenários relacionados a:

- exclusão de obras sem installments;
- rejeição da exclusão de obras com installments `DRAFT`;
- rejeição da exclusão de obras com installments `PUBLISHED`;
- exclusão física da capa após commit;
- preservação da obra e da capa após rollback;
- autorização baseada na propriedade;
- autenticação e CSRF;
- tratamento de recursos inexistentes;
- conflitos HTTP;
- concorrência entre exclusão e criação de installments;
- integridade referencial;
- exclusão de referências de biblioteca, progresso e gêneros.

Posteriormente, a descoberta pública passou a oferecer paginação, busca parcial por título e combinação com o filtro de gênero.

Os testes verificam:

- listagem paginada;
- exclusão de obras sem conteúdo publicado;
- prevenção de resultados duplicados;
- contagem de obras distintas;
- ordenação determinística;
- busca parcial por título;
- correspondência sem diferenciar maiúsculas e minúsculas;
- combinação de título e gênero;
- tratamento literal de `%`, `_` e `!`;
- validação dos parâmetros HTTP;
- preservação dos metadados de paginação.

A implementação da moderação mínima ampliou a cobertura para:

- registro de denúncias;
- persistência de motivos e descrições;
- estados `OPEN`, `UNDER_REVIEW` e `RESOLVED`;
- decisões `NO_VIOLATION` e `WORK_RESTRICTED`;
- autorização baseada em `USER` e `ADMIN`;
- autenticação administrativa;
- listagem e paginação de denúncias;
- início de análise;
- resolução administrativa;
- restrição e restauração de obras;
- auditoria das ações;
- transições inválidas;
- operações duplicadas;
- rollback;
- concorrência;
- visibilidade dos conteúdos públicos;
- preservação do histórico de moderação.

A reconciliação de arquivos órfãos acrescentou cenários relacionados a:

- inventário de arquivos gerenciados;
- formato canônico das chaves;
- proteção contra caminhos inválidos;
- links simbólicos;
- tipos de arquivo incompatíveis;
- preservação de referências de capas e páginas;
- preservação de arquivos de obras restritas e installments em draft;
- identificação de candidatos sem exclusão no modo `dry-run`;
- exclusão de candidatos no modo `delete`;
- advisory locks compartilhados e exclusivos;
- coordenação com uploads em transações ainda abertas;
- falhas de inventário, consultas e exclusão;
- recálculo dos candidatos em nova execução;
- idempotência;
- configuração e execução operacional do CLI.

A correção das respostas de segurança ampliou a cobertura para:

- distinção entre `401 Unauthorized` e `403 Forbidden`;
- login sem CSRF;
- login com CSRF inválido;
- credenciais inválidas com CSRF válido;
- autenticação bem-sucedida;
- logout sem CSRF;
- preservação da autenticação após logout rejeitado;
- logout bem-sucedido;
- consulta do usuário autenticado;
- acesso anônimo a recursos protegidos;
- acesso direto ao endpoint `/error`;
- preservação dos endpoints públicos;
- respostas `application/problem+json`;
- comportamento real da cadeia de filtros do Spring Security;
- validação através de servidor HTTP embarcado.

A correção da codificação de senhas ampliou a cobertura para:

- seleção de Argon2id como padrão de novas senhas;
- parâmetros da configuração, tamanhos do salt e do hash e salts independentes;
- codificação e verificação de senhas ASCII e multibyte de até 128 caracteres;
- distinção de senhas que divergem após os primeiros 72 bytes;
- rejeição de senhas incorretas;
- respeito aos limites de comprimento do contrato de cadastro;
- preservação de espaços e da representação Unicode da senha;
- persistência de hashes Argon2id compatíveis com `VARCHAR(255)`;
- autenticação de novas contas com sessões reais;
- autenticação BCrypt legada sem alteração do hash armazenado.

A correção da política de cookies de sessão ampliou a cobertura para:

- emissão inicial de `JSESSIONID` através de `GET /api/auth/csrf`;
- presença explícita de `SameSite=Lax` no header HTTP `Set-Cookie`;
- preservação de `HttpOnly`;
- rotação do identificador de sessão após login;
- preservação da política de cookies após a rotação;
- acesso autenticado com a nova sessão;
- rejeição do identificador de sessão anterior.

A extensão da consulta do usuário autenticado ampliou a cobertura para:

- manutenção de HTTP 401 e ausência de campos de usuário autenticado quando não há autenticação;
- preservação de `username`;
- representação de `ROLE_USER` como `USER` e de `ROLE_ADMIN` como `ADMIN`;
- papéis efetivos de usuários regulares e administradores;
- ordenação determinística dos papéis públicos e eliminação de duplicatas;
- exclusão de autoridades desconhecidas;
- retorno de array vazio quando nenhuma autoridade reconhecida está presente;
- ausência de inferência de `USER` a partir de uma autoridade administrativa isolada.

Os cenários complementares de autorização administrativa e de sessão permanecem cobertos pelos testes existentes e pela validação operacional do JAR.

A suíte também mantém a cobertura de consistência transacional das capas, incluindo compensação após rollback, limpeza após commit e operações concorrentes.

A migration V10 introduziu foreign keys entre `work` e as tabelas `installment`, `library_entry` e `reading_progress`.

Como consequência, quatro classes de testes de repositório foram ajustadas para preparar registros válidos de obras antes de persistir entidades dependentes:

- `InstallmentRepositoryTests`;
- `PageRepositoryTests`;
- `LibraryEntryRepositoryTests`;
- `ReadingProgressRepositoryTests`.

As migrations V11–V18 acrescentaram a persistência e as restrições relacionadas à moderação, aos papéis de acesso e à visibilidade das obras.

A reconciliação de arquivos órfãos, a correção das respostas de segurança, a correção da codificação de senhas, a configuração da política de cookies de sessão e a extensão da representação dos papéis efetivos não exigiram novas migrations. O schema permanece na versão V18.

**O objetivo principal da estratégia de testes é verificar comportamentos relevantes, regras de negócio, contratos e possíveis regressões, e não simplesmente aumentar a quantidade de testes.**

## 2. Objetivos

A estratégia de testes busca:

- verificar regras de negócio;
- identificar regressões;
- garantir a integridade dos dados;
- validar contratos HTTP;
- verificar autenticação e autorização;
- verificar a representação dos papéis efetivos no contrato de identidade;
- preservar a proteção CSRF;
- distinguir corretamente falhas de autenticação e autorização;
- validar respostas de segurança observadas pelo cliente;
- preservar limites arquiteturais;
- validar operações com arquivos binários;
- verificar comportamentos transacionais;
- testar situações de concorrência;
- verificar integridade referencial;
- validar filtros, buscas e paginação;
- verificar ordenação e contagem;
- validar transições de moderação;
- proteger operações administrativas;
- verificar o histórico de auditoria;
- validar a visibilidade pública das obras;
- impedir alterações parciais em operações transacionais;
- verificar a reconciliação de arquivos sem referência;
- preservar conteúdo válido;
- validar a coordenação de uploads com operações de manutenção;
- validar a integração entre backend e frontend;
- permitir a evolução incremental do projeto;
- fornecer feedback automatizado através da CI.

O Metopa utiliza testes automatizados como parte do fluxo de desenvolvimento, especialmente em alterações que envolvem persistência, segurança, consultas públicas, operações destrutivas e transições de estado.

A validação local é complementada pelo GitHub Actions.

Quando o comportamento depende do processamento real de requisições HTTP, a validação também pode incluir testes com servidor embarcado e execução operacional do JAR.

## 3. Tipos de teste

### 3.1. Testes unitários

Os testes unitários verificam comportamentos específicos de classes e componentes, geralmente sem iniciar toda a aplicação Spring.

O Mockito é utilizado para simular dependências quando necessário.

Esses testes são adequados para:

- validações de comandos;
- normalização de dados;
- regras de domínio;
- tratamento de conflitos;
- transições de estado;
- interações entre serviços;
- verificação de chamadas a repositories;
- seleção de consultas;
- conversão de resultados;
- preservação de metadados de paginação;
- operações realizadas através de `BinaryStorage`;
- registro e execução de callbacks transacionais;
- decisões administrativas;
- auditoria;
- restrição e restauração de visibilidade.

Os testes unitários permitem identificar problemas rapidamente durante o desenvolvimento.

Entretanto, não substituem testes de integração quando o comportamento depende de transações reais, SQL, bloqueios PostgreSQL, configuração do Spring Security ou processamento de requisições pelo servidor HTTP.

#### Catalog

Os testes verificam o uso de `findByIdForUpdate()` em operações de escrita.

Essa verificação confirma a interação com o repository, mas não demonstra, isoladamente, a aquisição do bloqueio no PostgreSQL.

Os testes de remoção de capas verificam:

- remoção da referência na entidade;
- exclusão física solicitada após commit;
- ausência de exclusão física após rollback;
- utilização do repository com bloqueio pessimista.

Os testes de visibilidade verificam as regras de domínio associadas aos estados `PUBLIC` e `RESTRICTED`.

`CatalogServiceTests` utiliza um mock de `StorageOperationGuard` e verifica com `InOrder` a aquisição do lock compartilhado antes de `BinaryStorage.store()`, inclusive nos fluxos de substituição com commit ou rollback.

Uploads rejeitados por falta de propriedade não devem adquirir o lock nem armazenar arquivos.

#### Publication

Os testes de `PublicationService` verificam a seleção das consultas conforme os filtros.

Os cenários de busca por título incluem:

- ausência de filtro quando `title` é `null`;
- títulos compostos somente por espaços;
- remoção de espaços das extremidades;
- combinação com gênero;
- escape dos caracteres especiais;
- mapeamento para `PublishedWorkSummary`;
- preservação dos metadados da página;
- retorno de páginas vazias.

Esses testes utilizam mocks e não executam diretamente o operador PostgreSQL `ILIKE`.

A correspondência real é verificada por testes de persistência.

`PublicationServiceTests` verifica também a ordem entre `lockForUpload()`, armazenamento e persistência da página.

Os cenários de upload rejeitado verificam que o lock e a gravação física não são executados.

#### Moderation

Os testes unitários verificam:

- criação de denúncias;
- validação de entradas;
- transições permitidas;
- rejeição de transições inválidas;
- seleção das decisões administrativas;
- chamadas ao módulo `catalog`;
- persistência das ações de auditoria;
- tratamento de operações duplicadas.

As regras das entidades são verificadas independentemente dos controllers HTTP.

Os testes do serviço verificam a orquestração das dependências, sem substituir os testes transacionais com PostgreSQL.

#### Media e Reconciliation

`LocalBinaryStorageTests` utiliza filesystem de teste real para verificar o contrato de armazenamento, sem depender de PostgreSQL.

`OrphanFileReconciliationServiceTests` utiliza mocks das APIs de catálogo, publicação, armazenamento, guard e gerenciador de transações para verificar a seleção dos candidatos e o comportamento diante de falhas.

`OrphanFileReconciliationRunnerTests` verifica a seleção dos modos, os logs e a propagação de exceções.

`OrphanFileReconciliationRunnerConfigurationTests` verifica a ativação do componente conforme o profile e a configuração do modo.

Os testes de configuração não substituem a execução de um processo Java real.

### 3.2. Testes de integração

Os testes de integração verificam o comportamento conjunto de diferentes componentes.

Conforme o cenário, utilizam:

- contexto real do Spring Boot;
- endpoints Spring MVC;
- servidor HTTP embarcado;
- autenticação e sessões HTTP;
- proteção CSRF;
- persistência real no PostgreSQL;
- migrations Flyway;
- transações reais;
- bloqueios pessimistas;
- advisory locks;
- armazenamento binário no filesystem local.

Esses testes são relevantes para funcionalidades cujo comportamento depende da integração entre aplicação, banco, armazenamento físico e infraestrutura HTTP.

#### Consistência de arquivos

Os testes verificam simultaneamente o estado persistido no PostgreSQL e a presença dos arquivos no filesystem.

Nas operações de capas, verificam a exclusão confirmada e a preservação dos dados após rollback.

Nas operações de exclusão de obras, verificam:

- remoção do registro;
- preservação de obras com installments;
- comportamento da capa após commit;
- preservação após rollback;
- integridade referencial;
- coordenação entre transações concorrentes.

#### Descoberta pública

Os testes de integração verificam:

- criação de obras e installments;
- publicação de conteúdo;
- descoberta HTTP;
- exclusão de drafts;
- consultas reais no PostgreSQL;
- busca textual com `ILIKE`;
- paginação;
- contagem;
- ordenação;
- tratamento literal de caracteres especiais;
- exclusão de obras `RESTRICTED`.

#### Moderação

Os testes de integração verificam:

- persistência das denúncias;
- alterações de estado;
- auditoria administrativa;
- autenticação e autorização;
- resolução sem violação;
- resolução com restrição;
- restauração;
- rollback;
- concorrência;
- prevenção de operações duplicadas;
- preservação das decisões históricas.

A integração entre `moderation` e `catalog` é importante porque a resolução pode alterar dados pertencentes aos dois módulos na mesma transação.

Esses cenários não poderiam ser reproduzidos integralmente apenas com mocks.

#### Reconciliação

`StorageOperationGuardIntegrationTests` utiliza PostgreSQL real e transações independentes para verificar a compatibilidade entre locks compartilhados e a exclusividade do lock de reconciliação.

`OrphanFileReconciliationIntegrationTests` combina PostgreSQL, filesystem e serviços reais para verificar:

- inventário;
- preservação de referências;
- exclusão de órfãos;
- idempotência;
- coordenação entre uploads e reconciliação.

O modo destrutivo é exercitado exclusivamente sobre dados e arquivos de teste.

#### Segurança HTTP

`SecurityErrorResponseIntegrationTests` utiliza um contexto completo do Spring Boot com servidor HTTP embarcado em porta aleatória:

```java
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
```

A classe realiza requisições HTTP reais, permitindo observar:

- processamento pela cadeia de filtros;
- comportamento do `CsrfFilter`;
- autenticação;
- manutenção dos cookies de sessão;
- resolução de falhas de acesso;
- códigos HTTP finais;
- `Content-Type`;
- conteúdo das respostas de erro.

Essa abordagem complementa o MockMvc e permite verificar comportamentos dependentes do container servlet.

`SessionCookieIntegrationTests` também utiliza servidor HTTP embarcado em porta aleatória, com bind local em `127.0.0.1`. A classe utiliza o cliente HTTP do Java e inspeciona os headers efetivamente emitidos pelo Tomcat, além de manter sessões independentes.

A presença de `SameSite=Lax` na configuração não é suficiente como asserção: os testes verificam o header `Set-Cookie` real antes e depois da autenticação. A inspeção dos atributos não depende da interpretação ou da aplicação da política SameSite pelo cliente HTTP do Java.

### 3.3. Testes de contratos HTTP

Os testes HTTP verificam o comportamento observado pelo cliente.

Entre os aspectos validados estão:

- rotas e métodos;
- formatos de requisição;
- parâmetros de consulta;
- validações de entrada;
- autenticação;
- autorização;
- proteção CSRF;
- códigos HTTP;
- representações retornadas;
- respostas de erro estruturadas;
- metadados de paginação;
- persistência dos efeitos, quando aplicável.

O Spring MockMvc é utilizado para exercitar a camada HTTP sem exigir um servidor externo iniciado manualmente.

Para comportamentos dependentes do processamento completo do container servlet, também são utilizados testes com servidor HTTP real.

#### Respostas de segurança

A correção das respostas de segurança possui cobertura complementar em:

```text
WebSecurityAuthorizationTests
SecurityErrorResponseIntegrationTests
```

`WebSecurityAuthorizationTests` verifica as regras de autorização e as respostas produzidas pela configuração do Spring Security.

`SecurityErrorResponseIntegrationTests` verifica o comportamento final observado através de uma conexão HTTP real.

Os testes preservam a distinção entre:

- ausência de autenticação;
- falha de autenticação;
- acesso negado;
- falha de validação CSRF.

As respostas de segurança são retornadas com:

```text
Content-Type: application/problem+json
```

A correção não desabilita CSRF, não flexibiliza permissões e não torna `/error` um endpoint público.

#### Cookies de sessão

A classe `SessionCookieIntegrationTests` verifica a política de emissão do cookie de sessão por meio de requisições HTTP reais. A presença de `HttpOnly` e `SameSite=Lax` é validada no próprio `Set-Cookie`, tanto na criação da sessão quanto após a rotação no login.

A política complementa a proteção CSRF existente. Não modifica as regras de autenticação, autorização, os corpos das respostas ou os códigos HTTP da API.

A validação automatizada do header não equivale a um teste de comportamento de cookies em contextos cross-site de um navegador. A validação operacional adicional com o frontend é descrita na seção 4.10.

#### Papéis efetivos do usuário autenticado

`CurrentUserRolesIntegrationTests` utiliza `@SpringBootTest` e `@AutoConfigureMockMvc`. A classe exercita a consulta `GET /api/auth/me` com a configuração de segurança da aplicação, incluindo autenticação de contas persistidas e cenários sintéticos de autoridades.

As asserções verificam HTTP 401 para acesso anônimo e HTTP 200, username e lista exata de papéis para autenticações válidas. As autoridades reconhecidas são exclusivamente `ROLE_USER` e `ROLE_ADMIN`, e os valores públicos são `USER` e `ADMIN`, nessa ordem quando ambos estão presentes.

Os cenários sintéticos isolam a representação das autoridades efetivas. Eles não introduzem papéis persistidos adicionais, alterações nas regras de acesso ou elevação de privilégios pela API.

A execução com MockMvc não é uma conexão HTTP real com o Tomcat. A validação operacional complementar, descrita na seção 4.11, verifica o contrato através do JAR executável e os mecanismos de segurança dependentes da sessão HTTP.

#### Remoção de capas

Endpoint:

```http
DELETE /api/works/{workId}/cover
```

Os testes verificam respostas como:

- `204 No Content`;
- `401 Unauthorized`;
- `403 Forbidden`;
- `404 Not Found`.

#### Exclusão de obras

Endpoint:

```http
DELETE /api/works/{workId}
```

Os testes verificam:

| Situação | Resposta |
|----------|----------|
| Proprietário exclui obra sem installments | `204` |
| Usuário não autenticado, sem rejeição anterior por CSRF | `401` |
| Usuário não autorizado | `403` |
| CSRF ausente ou inválido | `403` |
| Obra inexistente | `404` |
| Obra com installments | `409` |

O conflito utiliza `ProblemDetail`.

Campos relevantes:

```text
Title:  Work cannot be deleted
Detail: A work with installments cannot be deleted.
```

#### Descoberta pública

Endpoint:

```http
GET /api/works
```

Parâmetros:

```text
title
genre
page
size
```

Os testes verificam:

- valores padrão;
- recebimento dos filtros;
- combinação dos parâmetros;
- encaminhamento ao serviço;
- resposta paginada;
- parâmetros inválidos;
- resultados vazios.

Campos da resposta:

```text
content
page
size
totalElements
totalPages
```

Uma consulta válida retorna `200 OK`, inclusive sem resultados.

Parâmetros inválidos retornam `400 Bad Request`.

#### Moderação administrativa

Os testes HTTP verificam os endpoints de listagem, início de análise, resolução e restauração de denúncias.

Os contratos administrativos incluem:

```http
GET /api/admin/moderation/reports
POST /api/admin/moderation/reports/{reportId}/start-review
POST /api/admin/moderation/reports/{reportId}/resolve
POST /api/admin/moderation/reports/{reportId}/restore
```

São verificados:

- autenticação obrigatória;
- autorização `ROLE_ADMIN`;
- proteção CSRF;
- parâmetros de paginação;
- filtro por status;
- validação das justificativas;
- decisões válidas;
- códigos de sucesso;
- tratamento de denúncias inexistentes;
- rejeição de transições inválidas;
- conflitos `409`;
- ausência de alterações após operações rejeitadas.

Os testes isolados dos controllers utilizam dependências simuladas.

A integração real com autenticação, persistência e transações é verificada por testes específicos.

### 3.4. Testes de modularidade

O Spring Modulith é utilizado para verificar os limites arquiteturais da aplicação.

Os módulos são:

```text
identity
catalog
publication
library
reading
media
moderation
reconciliation
```

A verificação é realizada por:

```text
ModularityTests
```

O objetivo é preservar o encapsulamento dos domínios.

A exclusão de obras utiliza `WorkDeletionGuard`, definido por `catalog` e implementado em `publication.internal`.

A moderação utiliza APIs públicas de `catalog` para validar obras e modificar sua visibilidade.

O módulo `reconciliation` declara dependências permitidas de:

```text
media
catalog
publication
```

A reconciliação consulta referências pelas APIs públicas dos módulos, sem acessar diretamente seus repositories internos.

A remoção do `spring-modulith-starter-jpa` de eventos, não utilizado pelo projeto, não elimina a verificação de modularidade nem o Spring Data JPA utilizado pelos domínios.

As entidades e repositories internos não devem ser acessados livremente por outros módulos.

A descoberta pública possui uma integração diferente: `publication` executa consultas SQL nativas que acessam tabelas de `catalog`.

O teste de modularidade verifica dependências entre módulos Java, não todas as referências SQL entre tabelas.

A correção das respostas de segurança permanece dentro do módulo `identity`, sem introduzir novos módulos ou dependências entre domínios.

Esses limites estão documentados em [ARCHITECTURE.md](ARCHITECTURE.md).

## 4. Executando os testes

### 4.1. Pré-requisitos

Para executar a suíte completa, o ambiente deve possuir:

- JDK 25;
- Docker e Docker Compose;
- Bash para o script de testes locais;
- PostgreSQL disponível;
- Maven Wrapper do projeto.

O Maven Wrapper já está incluído no repositório.

Não é necessário instalar o Maven globalmente.

Para a validação operacional através de HTTP, também é recomendado possuir `curl`.

### 4.2. Iniciar o PostgreSQL

Na raiz do projeto:

```bash
docker compose up -d
```

Verifique os containers:

```bash
docker compose ps
```

Os testes de integração que utilizam o banco dependem de uma instância PostgreSQL acessível.

A integração automática com Docker Compose permanece disponível para a aplicação normal, mas está desabilitada nos testes.

O PostgreSQL deve estar iniciado antes de executar o script local.

A configuração de testes não deve utilizar o datasource de desenvolvimento.

O Flyway valida e aplica as migrations necessárias durante a inicialização.

### 4.3. Executar a suíte completa

Com o PostgreSQL iniciado, o procedimento local recomendado é:

```bash
./scripts/test-backend.sh
```

**Atenção:** o script exclui e recria integralmente `metopa_test`.

Esse banco deve conter somente dados descartáveis.

Não execute duas instâncias do script simultaneamente nem utilize o banco de testes em outra aplicação durante a execução.

O script:

1. verifica a disponibilidade do PostgreSQL;
2. verifica se `POSTGRES_DB` corresponde a `metopa`;
3. obtém as credenciais do container;
4. recria somente `metopa_test`;
5. configura o datasource por variáveis de ambiente;
6. desabilita a integração automática com Docker Compose;
7. executa `./mvnw clean verify`.

O Flyway reconstrói o schema com as 18 migrations.

A fase `clean` remove `target/`, incluindo artefatos, relatórios e diretórios de armazenamento de testes anteriores.

| Comando | Finalidade |
|---------|------------|
| `./scripts/test-backend.sh` | Recriar o banco de testes e executar `clean verify` |
| `./scripts/test-backend.sh NomeDaClasse` | Recriar o banco de testes e executar `clean test` para uma classe |
| `./mvnw test` | Executar os testes com datasource previamente configurado |
| `./mvnw clean test` | Limpar o build e executar os testes, sem recriar o banco |
| `./mvnw verify` | Executar as fases até `verify`, sem recriar o banco |
| `./mvnw clean verify` | Validar e empacotar com build limpo, sem recriar o banco |

A execução direta da suíte ou de testes dependentes de PostgreSQL pelo Maven ou pela IDE exige configuração explícita das credenciais e da URL do banco de testes, conforme a seção 12.

As variáveis exportadas internamente por `scripts/test-backend.sh` não permanecem disponíveis no terminal depois que o script termina.

Portanto, executar `./mvnw clean verify` imediatamente após o script não equivale necessariamente a repetir a execução nas mesmas condições.

A execução direta também não oferece a recriação automática do banco realizada pelo script.

Os testes de integração atuais, incluindo testes com `@SpringBootTest` e servidor HTTP embarcado, são executados pelo Maven Surefire durante a fase `test`, conforme as convenções do projeto.

A classificação como integração depende do comportamento exercitado, não necessariamente da fase `integration-test`.

Executar `verify` não significa automaticamente que exista uma suíte separada controlada pelo Maven Failsafe Plugin.

Última validação local:

```text
Tests run: 530, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

### 4.4. Executar uma classe específica

Durante o desenvolvimento, é possível executar somente a classe relacionada à funcionalidade modificada.

Testes unitários sem dependência do banco podem ser executados diretamente pelo Maven.

Para testes de repositório ou integração, prefira o script de ambiente isolado.

#### Catalog

Testes unitários:

```bash
./mvnw -Dtest=CatalogServiceTests test
```

Integração de capas:

```bash
./scripts/test-backend.sh WorkCoverIntegrationTests
```

Exclusão de obras:

```bash
./scripts/test-backend.sh WorkDeletionIntegrationTests
```

Visibilidade:

```bash
./mvnw -Dtest=WorkVisibilityTests test
```

Persistência da visibilidade:

```bash
./scripts/test-backend.sh WorkVisibilityRepositoryTests
```

#### Publication

Repository:

```bash
./scripts/test-backend.sh InstallmentRepositoryTests
```

Service:

```bash
./mvnw -Dtest=PublicationServiceTests test
```

Controller:

```bash
./mvnw -Dtest=PublishedWorkControllerTests test
```

Integração:

```bash
./scripts/test-backend.sh PublishedWorkDiscoveryIntegrationTests
```

#### Identity

Configuração de codificação de senhas (teste unitário, sem banco):

```bash
./mvnw -Dtest=SecurityConfigurationTests test
```

Cadastro e autenticação com servidor HTTP real e PostgreSQL:

```bash
./scripts/test-backend.sh UserRegistrationIntegrationTests
```

Papéis e contas:

```bash
./mvnw -Dtest=UserAccountTests test
```

Carregamento de usuários e autoridades:

```bash
./scripts/test-backend.sh IdentityUserDetailsServiceTests
```

Autenticação:

```bash
./scripts/test-backend.sh AuthenticationIntegrationTests
```

Autorização HTTP:

```bash
./scripts/test-backend.sh WebSecurityAuthorizationTests
```

Respostas de segurança com servidor HTTP real:

```bash
./scripts/test-backend.sh SecurityErrorResponseIntegrationTests
```

Validação registrada durante a correção:

| Classe | Testes aprovados |
|--------|------------------|
| `WebSecurityAuthorizationTests` | 6 |
| `SecurityErrorResponseIntegrationTests` | 9 |

Esses quinze testes integraram a validação da correção das respostas de segurança (504 testes) e permanecem na suíte atual de 530 testes.

A validação direcionada da correção de codificação de senhas confirmou:

| Classe | Testes aprovados |
|--------|------------------:|
| `SecurityConfigurationTests` | 10 |
| `UserRegistrationIntegrationTests` | 8 |
| `AuthenticationIntegrationTests` | 5 |
| `WebSecurityAuthorizationTests` | 6 |
| `SecurityErrorResponseIntegrationTests` | 9 |
| Total direcionado | 38 |

Somente os 18 testes das duas primeiras classes são novos; os demais já pertenciam à baseline de 504 testes.

Política de cookies de sessão com servidor HTTP real:

```bash
./scripts/test-backend.sh SessionCookieIntegrationTests
```

A validação direcionada da correção em 25/12/2026 confirmou:

| Classe | Testes aprovados |
|--------|-----------------:|
| `SessionCookieIntegrationTests` | 2 |
| `SecurityErrorResponseIntegrationTests` | 9 |
| `WebSecurityAuthorizationTests` | 6 |
| Total direcionado | 17 |

Somente os dois testes de `SessionCookieIntegrationTests` eram novos nessa correção. Os demais já pertenciam à baseline de 522 testes.

Papéis efetivos no usuário autenticado:

```bash
./scripts/test-backend.sh CurrentUserRolesIntegrationTests
```

A execução direcionada de 26/12/2026 aprovou os seis testes da nova classe. Também foram concluídas com sucesso as verificações de regressão relacionadas:

| Classe | Testes aprovados na classe, quando registrados |
|--------|-----------------------------------------------|
| `CurrentUserRolesIntegrationTests` | 6 |
| `IdentityUserDetailsServiceTests` | 3 |
| `AuthenticationIntegrationTests` | 5 |
| `WebSecurityAuthorizationTests` | 6 |
| `AdminModerationAuthenticationIntegrationTests` | Execução aprovada |
| `SecurityErrorResponseIntegrationTests` | 9 |
| `SessionCookieIntegrationTests` | 2 |
| `UserRegistrationIntegrationTests` | 8 |

Somente os seis testes de `CurrentUserRolesIntegrationTests` são novos na branch `feature/current-user-roles`. As demais classes pertencem à baseline de 524 testes. O resultado da suíte completa é registrado na seção 5.18.

#### Moderation

Domínio:

```bash
./mvnw -Dtest=ModerationReportTests test
```

Service:

```bash
./mvnw -Dtest=ModerationServiceTests test
```

Registro de denúncias:

```bash
./scripts/test-backend.sh ModerationReportIntegrationTests
```

Início de análise:

```bash
./mvnw -Dtest=ModerationServiceStartReviewTests test
```

Resolução:

```bash
./mvnw -Dtest=ModerationServiceResolveTests test
```

Testes HTTP administrativos:

```bash
./mvnw -Dtest=AdminModerationReportControllerTests test
```

Resolução administrativa com integração:

```bash
./scripts/test-backend.sh AdminModerationResolveIntegrationTests
```

Rollback de resolução:

```bash
./scripts/test-backend.sh ModerationResolveTransactionIntegrationTests
```

Concorrência na análise:

```bash
./scripts/test-backend.sh ModerationStartReviewConcurrencyIntegrationTests
```

#### Media e Reconciliation

Filesystem e regras unitárias:

```bash
./mvnw -Dtest=LocalBinaryStorageTests,OrphanFileReconciliationServiceTests test
```

Runner e configuração:

```bash
./mvnw -Dtest=OrphanFileReconciliationRunnerTests,OrphanFileReconciliationRunnerConfigurationTests test
```

Locks e reconciliação em integração:

```bash
./scripts/test-backend.sh StorageOperationGuardIntegrationTests
```

```bash
./scripts/test-backend.sh OrphanFileReconciliationIntegrationTests
```

#### Modularidade

```bash
./mvnw -Dtest=ModularityTests test
```

#### Executar um método específico

O Maven Surefire permite selecionar um método pelo formato:

```text
-Dtest=NomeDaClasse#nomeDoMetodo
```

O script local aceita apenas um nome de classe opcional, sem `#metodo`, curingas ou listas.

Para selecionar um método de integração, configure o datasource de testes e as credenciais previamente, conforme a seção 12.4.

Os comandos abaixo não recriam o banco.

Execute-os apenas sobre dados descartáveis de teste.

Exemplos existentes:

```bash
./mvnw '-Dtest=WorkCoverIntegrationTests#shouldRemoveNewCoverWhenReplacementRollsBack' test
```

```bash
./mvnw '-Dtest=WorkCoverIntegrationTests#shouldPreserveReplacementWhenCoverRemovalCommitsConcurrently' test
```

```bash
./mvnw '-Dtest=WorkDeletionIntegrationTests#shouldDeleteEmptyWorkForOwner' test
```

```bash
./mvnw '-Dtest=WorkDeletionIntegrationTests#shouldPreventDeletingWorkWithInstallmentsAtDatabaseLevel' test
```

```bash
./mvnw '-Dtest=PublishedWorkDiscoveryIntegrationTests#shouldFindPublishedWorksByPartialTitleIgnoringCase' test
```

Para verificar outros métodos, utilize os nomes efetivamente declarados na classe correspondente.

A execução direcionada permite obter feedback rápido.

Após corrigir ou implementar uma funcionalidade, a suíte completa deve ser executada para identificar regressões.

### 4.5. Relatórios de execução

O Maven Surefire disponibiliza relatórios em:

```text
target/surefire-reports/
```

Esses relatórios permitem identificar:

- testes executados;
- falhas;
- erros;
- testes ignorados;
- detalhes de exceções;
- resultados individuais das classes.

Em caso de falha, a investigação deve começar pelo teste afetado e pelo comportamento esperado.

Preserve os relatórios relevantes antes de repetir o script, pois `clean` remove `target/surefire-reports/`.

Uma falha de inicialização do contexto deve ser investigada pela cadeia `Caused by`, não somente pelo resumo:

```text
Failed to load ApplicationContext
```

É importante distinguir:

- falha de assertion;
- exceção durante o teste;
- falha de configuração;
- indisponibilidade de infraestrutura;
- regressão funcional.

Uma quantidade elevada de erros pode decorrer de uma única falha de inicialização compartilhada por vários testes.

### 4.6. Integração contínua com GitHub Actions

O backend possui um workflow de integração contínua.

O workflow utiliza:

- Java 25;
- PostgreSQL 18.6;
- Maven Wrapper;
- testes automatizados;
- empacotamento da aplicação.

Comando:

```bash
./mvnw -B -ntp clean verify
```

Opções:

| Opção | Finalidade |
|-------|------------|
| `-B` | Executar Maven em modo batch |
| `-ntp` | Desabilitar o progresso de transferências |

A CI utiliza um serviço PostgreSQL próprio com o banco:

```text
metopa_ci
```

As variáveis:

```text
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
SPRING_DOCKER_COMPOSE_ENABLED
```

configuram a conexão e mantêm desabilitada a integração automática com Docker Compose.

A CI não utiliza o script local nem depende da instalação do desenvolvedor.

O serviço de banco é criado para a execução do job.

Os testes de repositório que utilizam PostgreSQL explicitam:

```java
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
```

quando necessário, evitando a substituição automática do datasource por um banco embarcado.

O workflow está configurado para validar:

- Pull Requests direcionados à `main`;
- pushes na branch `main`;
- execuções manuais.

A branch principal utiliza checks obrigatórios como parte do processo de integração.

Fluxo:

```text
Desenvolvimento
    |
    v
Testes específicos
    |
    v
./scripts/test-backend.sh
    |
    v
Revisão de código e documentação
    |
    v
Commit e push
    |
    v
Pull Request para main
    |
    v
GitHub Actions
    |
    v
Verificação dos checks
    |
    v
Merge
    |
    v
CI após merge
```

Os Pull Requests da moderação mínima e da reconciliação de arquivos órfãos foram integrados após a aprovação dos checks.

As execuções posteriores aos respectivos merges também foram aprovadas.

A referência histórica `backend-mvp-v0.1.0` foi estabelecida após a conclusão desse processo.

A correção das respostas de segurança manteve o workflow existente e foi integrada pelo Pull Request #41, com CI pré-merge e pós-merge aprovadas, consolidando `backend-mvp-v0.1.1`.

A correção de codificação de senhas manteve o workflow existente e foi integrada pelo PR #42, com CI pré-merge e pós-merge aprovadas, consolidando `backend-mvp-v0.1.2`.

A correção da política de cookies de sessão manteve o workflow existente e foi integrada pelo PR #43, com CI pré-merge e pós-merge aprovadas, consolidando `backend-mvp-v0.1.3` em 26/12/2026.

A extensão dos papéis efetivos mantém o mesmo workflow. A aprovação dos 530 testes localmente na branch `feature/current-user-roles` não antecipa a aprovação dos checks pré-merge e pós-merge dessa branch.

O sucesso local não substitui a validação na CI.

Da mesma forma, o sucesso da CI não elimina a necessidade de revisão da implementação.

### 4.7. Validação operacional do CLI e do JAR

Os testes do runner verificam a lógica de seleção dos modos, mas não comprovam por si só a inicialização e o encerramento de um processo Java.

Por isso, a reconciliação foi também exercitada manualmente, em um diretório temporário contendo apenas arquivos sintéticos.

O profile `reconciliation` inicia a aplicação sem servidor HTTP.

O modo padrão é `dry-run`.

O modo `delete` exige seleção explícita.

A execução via Maven utiliza `spring-boot:run` com o profile e os argumentos correspondentes.

Consulte o [README](../README.md) para os comandos operacionais.

**Resultados via Maven — 27/11/2026**

| Cenário | Resultado observado | Código de saída |
|---------|---------------------|-----------------|
| `dry-run` com inventário vazio | 0 candidatos | `0` |
| `dry-run` com capa e página órfãs | 2 candidatos; arquivos preservados | `0` |
| `delete` explícito | 2 chaves processadas; órfãos removidos | `0` |
| Nova execução `delete` | 0 chaves processadas | `0` |
| Modo inválido | Erro de inicialização; arquivos preservados | `1` |
| Modo omitido | `dry-run` padrão; 1 candidato preservado | `0` |

O arquivo não gerenciado foi preservado durante os cenários de identificação e exclusão.

Esses cenários utilizaram arquivos sintéticos em storage temporário, com o PostgreSQL de desenvolvimento disponível.

O CLI não inseriu registros de teste nesse banco.

Uma execução anterior havia apresentado erro de tabela `event_publication` inexistente durante o encerramento.

Após remover o starter JPA de eventos não utilizado, o erro deixou de ocorrer nas execuções verificadas.

**Resultado via JAR — 28/11/2026**

Após a aprovação dos 495 testes e o empacotamento, o artefato foi executado diretamente com `java -jar`, utilizando:

- profile `reconciliation`;
- modo `dry-run`;
- datasource `metopa_test`;
- storage temporário sintético.

Resultado:

```text
Dry-run completed. Candidates: 1
```

O log confirmou:

- validação das 18 migrations;
- conexão com `metopa_test`;
- ausência de inicialização do Tomcat;
- encerramento do Hibernate;
- encerramento do HikariCP.

O código de saída foi `0`.

Os dois arquivos permaneceram presentes e o container PostgreSQL continuou em execução.

O modo `delete` foi validado via Maven e testes de integração, não diretamente pelo JAR.

O modo `dry-run` não exclui arquivos, mas a inicialização da aplicação pode aplicar migrations pendentes.

**Segurança operacional:** os cenários manuais utilizaram inventário sintético, sem dados reais de usuários.

Em uma operação efetiva, o banco e o storage devem corresponder ao mesmo ambiente.

Nunca execute `delete` sobre o storage real com um banco de testes ou outro banco incompatível.

Revise o `dry-run` e mantenha backups apropriados.

Não reutilize a lista de candidatos como autorização permanente para exclusão.

### 4.8. Validação operacional das respostas de segurança

A correção das respostas de segurança foi identificada durante a integração real entre backend e frontend.

Uma requisição de login sem CSRF era inicialmente rejeitada com `403 Forbidden`.

Entretanto, o processamento interno de erro podia encaminhar a requisição para `/error`.

Como esse endpoint permanecia protegido, o resultado observado pelo cliente era `401 Unauthorized`.

Esse comportamento foi reproduzido através de requisições HTTP reais antes da implementação da correção.

Após a implementação e a aprovação dos 504 testes, o comportamento foi novamente validado utilizando o JAR executável.

#### Preparação do ambiente

Com o PostgreSQL iniciado e a suíte completa aprovada:

```bash
./scripts/test-backend.sh
```

O JAR deve estar disponível em:

```text
target/metopa-0.0.1-SNAPSHOT.jar
```

A execução operacional deve utilizar o banco `metopa_test` e um diretório temporário de armazenamento.

Exemplo, a partir da raiz do projeto:

```bash
(
    set -e

    export SPRING_DATASOURCE_URL="jdbc:postgresql://localhost:5432/metopa_test"

    export SPRING_DATASOURCE_USERNAME="$(
        docker compose exec -T postgres sh -ec 'printf "%s" "$POSTGRES_USER"'
    )"

    export SPRING_DATASOURCE_PASSWORD="$(
        docker compose exec -T postgres sh -ec 'printf "%s" "$POSTGRES_PASSWORD"'
    )"

    test -n "$SPRING_DATASOURCE_USERNAME"
    test -n "$SPRING_DATASOURCE_PASSWORD"

    export SPRING_DOCKER_COMPOSE_ENABLED=false

    export METOPA_STORAGE_ROOT="$(mktemp -d /tmp/metopa-security.XXXXXX)"

    echo "Temporary storage: $METOPA_STORAGE_ROOT"

    java -jar target/metopa-0.0.1-SNAPSHOT.jar \
        --server.address=127.0.0.1 \
        --server.port=8080 \
        --logging.level.org.springframework.security=DEBUG
)
```

Esse comando mantém as credenciais dentro do subshell, utiliza um banco descartável e evita o uso do armazenamento normal da aplicação.

A aplicação deve permanecer em execução enquanto as requisições são realizadas em outro terminal.

O profile `reconciliation` não deve ser utilizado para essa validação, pois desabilita o servidor HTTP.

#### Consulta anônima do usuário autenticado

```bash
curl -i -sS http://127.0.0.1:8080/api/auth/me
```

Resultado esperado:

```http
HTTP/1.1 401
Content-Type: application/problem+json;charset=UTF-8
```

```json
{
  "title": "Authentication required",
  "status": 401,
  "detail": "Authentication is required to access this resource."
}
```

#### Login sem CSRF

```bash
curl -i -sS \
  -X POST http://127.0.0.1:8080/api/auth/login \
  -H 'Accept: application/json' \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  --data 'username=security-probe&password=invalid-password'
```

Resultado esperado:

```http
HTTP/1.1 403
Content-Type: application/problem+json;charset=UTF-8
```

```json
{
  "title": "Access denied",
  "status": 403,
  "detail": "Access to this resource is denied."
}
```

Nesse cenário, as credenciais não chegam a ser validadas, pois a requisição é rejeitada anteriormente pela proteção CSRF.

#### Acesso direto a `/error`

```bash
curl -i -sS http://127.0.0.1:8080/error
```

Resultado esperado para uma requisição anônima:

```http
HTTP/1.1 401
Content-Type: application/problem+json;charset=UTF-8
```

A resposta deve continuar indicando que autenticação é necessária.

O endpoint não foi liberado para corrigir o problema original.

#### Comparação antes e depois da correção

| Requisição | Antes | Depois |
|------------|-------|--------|
| `GET /api/auth/me` anônimo | `401` | `401` |
| `POST /api/auth/login` sem CSRF | `401` incorreto | `403` |
| `GET /error` anônimo | `401` | `401` |

A validação operacional realizada em 14/12/2026 confirmou os três resultados esperados.

Também confirmou:

- inicialização do Tomcat;
- conexão com `metopa_test`;
- validação das 18 migrations;
- funcionamento da cadeia de filtros;
- respostas estruturadas em `application/problem+json`;
- preservação dos mecanismos existentes de segurança.

A matriz automatizada de nove testes complementa essa validação manual e verifica os fluxos com tokens CSRF e sessões autenticadas.

Ao concluir a validação:

1. encerre a aplicação com `Ctrl+C`;
2. verifique o diretório temporário utilizado;
3. remova apenas os arquivos e diretórios descartáveis correspondentes;
4. mantenha o PostgreSQL disponível, caso novas validações sejam necessárias.

Não execute o script de recriação do banco enquanto o JAR estiver utilizando `metopa_test`.

### 4.9. Validação operacional da codificação de senhas

Em 21/12/2026, após a aprovação dos 522 testes, o JAR executável foi iniciado com Java 25, Tomcat embarcado e PostgreSQL real. Foram utilizados o banco dedicado `metopa_test`, um diretório temporário de storage criado com `mktemp -d` e o endereço `127.0.0.1:8080`, conforme o procedimento de inicialização da seção 4.8.

A validação foi realizada sem o frontend e sem alterar o banco de desenvolvimento. Não se deve executar o script de recriação do banco enquanto o JAR estiver utilizando `metopa_test`.

#### Validação inicial da segurança

| Requisição | Resultado observado |
|------------|-------------------|
| `GET /api/auth/me` sem autenticação | `401 Unauthorized` |
| `GET /api/auth/csrf` | `200 OK` |
| `POST /api/auth/login` sem token CSRF | `403 Forbidden` |

As respostas de segurança preservaram `application/problem+json`. A obtenção do token CSRF e o uso de cookies foram realizados através dos contratos existentes.

#### Cadastro e autenticação com senhas longas

Foram criadas duas contas sintéticas exclusivas, utilizando senhas virtuais geradas para esse teste:

- ASCII: 127 ocorrências de `a` seguidas de `X` (128 caracteres e 128 bytes UTF-8);
- multibyte: 128 ocorrências de `é` (128 caracteres e 256 bytes UTF-8).

Cada tentativa utilizou uma sessão independente. O cliente obteve um token em `GET /api/auth/csrf`, preservou o cookie de sessão, utilizou o header retornado pelo servidor e enviou o cadastro como JSON ou o login como formulário URL-encoded. O login incorreto foi executado com a senha ASCII divergindo apenas no último caractere (`Y` em vez de `X`).

Resultados da primeira execução manual:

| Operação | Status HTTP | Tempo (ms) |
|----------|------------|-----------:|
| Cadastro ASCII | `201` | 720,091 |
| Cadastro multibyte | `201` | 95,283 |
| Login ASCII incorreto | `401` | 254,672 |
| Login ASCII correto | `200` | 87,528 |
| Consulta da sessão ASCII | `200` | 9,947 |
| Login multibyte correto | `200` | 80,535 |
| Consulta da sessão multibyte | `200` | 3,940 |

As respostas de cadastro continham somente o UUID da conta criada. A consulta a `/api/auth/me` confirmou os usernames correspondentes à sessão autenticada.

Os tempos acima incluem o processamento HTTP e eventuais efeitos de inicialização. Não são utilizados como benchmark isolado do algoritmo.

#### Inspeção da persistência

As contas foram consultadas em `metopa_test`, verificando somente metadados dos hashes:

| Propriedade | Resultado |
|-------------|-----------|
| Prefixo | `{argon2}` |
| Algoritmo | `argon2id` |
| Versão | `v=19` |
| Parâmetros | `m=19456,t=2,p=1` |
| Comprimento | 105 caracteres |
| Limite da coluna | 255 caracteres |
| Coluna | `VARCHAR(255) NOT NULL` |
| Papel | `USER` |

A consulta confirmou os dois registros e a compatibilidade da configuração com o schema existente, sem exibir o conteúdo integral dos hashes.

Para a inspeção de uma conta sintética identificada previamente, pode-se utilizar:

```sql
SELECT
    username,
    split_part(password_hash, '$', 1) AS encoder,
    split_part(password_hash, '$', 2) AS algorithm,
    split_part(password_hash, '$', 3) AS version,
    split_part(password_hash, '$', 4) AS parameters,
    length(password_hash) AS hash_length,
    length(password_hash) <= 255 AS fits_column,
    role
FROM user_account
WHERE username = '<username-da-conta-sintetica>';
```

#### Compatibilidade com BCrypt legado

Uma terceira conta sintética foi criada exclusivamente em `metopa_test`, com um hash gerado por `BCryptPasswordEncoder` utilizando as dependências runtime resolvidas pelo Maven e prefixo `{bcrypt}`. O hash tinha 68 caracteres.

| Operação | Resultado |
|----------|-----------|
| Login com senha incorreta | `401 Unauthorized` |
| Login com senha correta | `200 OK` |
| Consulta do usuário autenticado | `200 OK` |
| Comparação do hash persistido antes e depois | Exatamente igual |

Nenhuma conta existente foi alterada. O procedimento confirmou que a mudança de algoritmo padrão não exige redefinição ou migração automática de senhas BCrypt válidas.

#### Avaliação local de latência

A avaliação foi executada no MacBook Air de desenvolvimento, com Intel Core i5 e 8 GB de RAM, utilizando Python 3.12.3 e a biblioteca padrão para requisições HTTP.

Foram utilizadas as três contas sintéticas previamente preparadas, com os seguintes critérios:

- três rodadas de aquecimento, uma autenticação por cenário a cada rodada (nove autenticações descartadas);
- vinte rodadas medidas, uma autenticação por cenário a cada rodada (60 autenticações);
- execução sequencial, sem concorrência;
- sessão independente a cada tentativa;
- obtenção do token CSRF antes da medição;
- envio do formulário de login e leitura da resposta dentro do intervalo medido;
- medição com relógio monotônico (`time.perf_counter()`);
- verificação de HTTP 200 e consulta a `GET /api/auth/me` fora do intervalo medido;
- P95 calculado pelo método nearest-rank (19ª observação ordenada, para 20 amostras).

Resultados em milissegundos:

| Cenário | Amostras | Mínimo | Média | Mediana | P95 | Máximo |
|---------|---------:|-------:|------:|--------:|----:|-------:|
| Argon2id ASCII | 20 | 49,76 | 54,60 | 52,27 | 62,73 | 64,50 |
| Argon2id multibyte | 20 | 47,08 | 54,12 | 50,38 | 77,33 | 87,48 |
| BCrypt legado | 20 | 88,08 | 91,36 | 89,29 | 99,43 | 109,32 |

As 60 autenticações medidas foram bem-sucedidas. A média Argon2id ficou próxima de 54 ms nos dois cenários e todas as observações Argon2id foram inferiores a 100 ms.

A avaliação inclui a latência HTTP, a cadeia de segurança e o acesso ao banco. Não isola o custo criptográfico, não compara resistência dos algoritmos, não estabelece limites de latência para produção e não mede consumo de recursos ou capacidade sob concorrência. O P95 é descritivo da pequena amostra local. Os parâmetros escolhidos para o MVP foram preservados; testes de carga e dimensionamento de memória deverão ser avaliados separadamente.

#### Encerramento e limpeza

Após a validação, o servidor foi encerrado. As três contas sintéticas foram removidas por seus usernames exatos exclusivamente de `metopa_test`, com confirmação de zero contas remanescentes. Os arquivos temporários de cookies, respostas, geração do hash e o diretório isolado de storage foram removidos.

O banco de desenvolvimento e seus arquivos permaneceram fora do procedimento.

### 4.10. Validação operacional da política de cookies de sessão

A correção `fix/session-cookie-samesite` foi identificada durante a integração do frontend de cadastro com `backend-mvp-v0.1.2`. O Chrome DevTools mostrava `HttpOnly` e a rotação do identificador de sessão, mas o header `Set-Cookie` não declarava explicitamente SameSite. Não houve evidência de comprometimento da sessão ou bypass de CSRF.

Em 25/12/2026, após a aprovação dos 524 testes, o JAR executável foi validado com Tomcat embarcado 11.0.24, PostgreSQL 18.6 e Java 25.

#### Verificação do artefato

A configuração deve estar presente no artefato empacotado, e a configuração exclusiva dos testes não deve estar incluída nele:

```bash
unzip -p target/metopa-0.0.1-SNAPSHOT.jar \
    BOOT-INF/classes/application.properties

jar tf target/metopa-0.0.1-SNAPSHOT.jar |
    grep -E '^BOOT-INF/classes/(config/)?application.*\.properties$'
```

O primeiro comando confirmou:

```properties
spring.application.name=metopa

server.servlet.session.cookie.same-site=lax
```

O segundo retornou somente:

```text
BOOT-INF/classes/application-reconciliation.properties
BOOT-INF/classes/application.properties
```

O JAR foi iniciado com o banco descartável `metopa_test`, storage temporário, bind em `127.0.0.1` e porta 8080, utilizando a configuração de datasource explícita descrita na seção 4.8. Não foi passada uma propriedade SameSite adicional pela linha de comando ou pelo ambiente.

#### Inspeção direta do header

Com o JAR em execução:

```bash
curl -sS -D - -o /dev/null \
  http://127.0.0.1:8080/api/auth/csrf |
  grep -Ei '^(HTTP/|Set-Cookie:|Content-Type:)' |
  sed -E 's/(JSESSIONID=)[^;[:space:]]+/\1[REDACTED]/g'
```

Resultado observado, sem expor o identificador de sessão:

```text
HTTP/1.1 200
Set-Cookie: JSESSIONID=[REDACTED]; Path=/; HttpOnly; SameSite=Lax
Content-Type: application/json
```

O teste confirma a declaração explícita do atributo pelo servidor. A ordem e a capitalização dos atributos não são parte do contrato.

#### Fluxo HTTP de autenticação e sessão

Uma validação operacional adicional utilizou Python e sua biblioteca padrão de HTTP, cookies e JSON, uma conta sintética exclusiva em `metopa_test` e clientes independentes. O cliente preservou os cookies dentro de cada sessão, utilizou o nome do header CSRF informado pelo servidor e recuperou o token novamente antes das operações que o exigiam.

| Operação | Resultado observado |
|----------|-------------------|
| Consulta anônima a `GET /api/auth/me` | `401 Unauthorized` |
| Login sem CSRF | `403 Forbidden` |
| Obtenção inicial de CSRF | `200 OK`; cookie com `HttpOnly` e `SameSite=Lax` |
| Cadastro com CSRF | `201 Created` |
| Obtenção de CSRF antes do login | `200 OK` |
| Login válido | `200 OK`; novo identificador de sessão, `HttpOnly` e `SameSite=Lax` |
| Consulta do usuário autenticado | `200 OK`; username correspondente |
| Acesso protegido com identificador anterior ao login | `401 Unauthorized` |
| Logout sem CSRF | `403 Forbidden` |
| Consulta após logout rejeitado | `200 OK`; autenticação preservada |
| Obtenção de CSRF antes do logout | `200 OK` |
| Logout válido | `200 OK` |
| Consulta após logout | `401 Unauthorized` |
| Acesso com identificador da sessão invalidada | `401 Unauthorized` |

Todos os cenários operacionais passaram. Essa validação complementa os testes automatizados, mas não constitui um teste de capacidade, de expiração de sessão ou de aplicação de políticas cross-site por navegadores.

#### Integração real com o frontend

Entre 25 e 26/12/2026, foi utilizado o frontend na branch `main`, merge commit `04a9398` do PR #11, com a referência de 381 testes aprovados em 27 arquivos. O ambiente utilizava Node.js 22.23.5 e npm 10.9.9, servidor Vite em `http://localhost:5173` e proxy de desenvolvimento para o backend em `127.0.0.1:8080`.

A validação foi realizada em janela anônima do Chrome, sem alterações no frontend:

| Cenário | Resultado confirmado |
|---------|---------------------|
| Acesso inicial sem autenticação | Consultas a `/api/auth/me` retornaram 401 |
| Obtenção explícita de CSRF | Cookie visível no header `Set-Cookie` e em Application → Storage → Cookies |
| Cadastro e login pela interface | Cadastro e autenticação bem-sucedidos; identificador de sessão rotacionado com a política preservada |
| Recarregamento autenticado | Sessão reconhecida; usuário permanece autenticado e atributos do cookie preservados |
| Logout e recarregamento | Autenticação encerrada; consulta de usuário retorna 401 |

Na inspeção do Chrome DevTools, foram confirmados `Path=/`, `HttpOnly` e `SameSite=Lax`. A aplicação do proxy permite que as requisições da interface utilizem a mesma origem vista pelo navegador. A duplicação observada na consulta inicial de `/api/auth/me` em desenvolvimento retornou 401 em ambas as requisições e não representou falha de autenticação.

O recebimento de um cookie relacionado a CSRF não significa que exista usuário autenticado. O estado de autenticação continua sendo determinado por `GET /api/auth/me`.

A validação local com proxy não comprova o comportamento de um deployment com domínios distintos, HTTPS ou cookies cross-site. A configuração de `Secure`, TLS e demais requisitos de produção permanece pendente de preparação e validação do deployment.

#### Encerramento e limpeza

O servidor HTTP foi encerrado. As duas contas sintéticas, uma utilizada nas requisições HTTP e outra na interface, foram removidas exclusivamente de `metopa_test`, com confirmação de zero registros remanescentes. O diretório temporário de storage estava vazio e sua remoção foi confirmada.

Não foi necessário alterar o banco de desenvolvimento, o código do frontend ou os dados de contas reais.

### 4.11. Validação operacional dos papéis efetivos do usuário autenticado

Em 26/12/2026, após a aprovação dos 530 testes e a geração do JAR executável, a extensão de `GET /api/auth/me` foi validada através de requisições HTTP reais. A implementação e os testes estão registrados no commit `da2674e`.

#### Preparação do ambiente

Foi utilizado o artefato `target/metopa-0.0.1-SNAPSHOT.jar` (aproximadamente 67 MB), iniciado com Java 25, PostgreSQL `metopa_test`, storage temporário isolado e bind em `127.0.0.1:8080`, conforme o procedimento da seção 4.8.

Antes de preparar as contas sintéticas, foi confirmado o nome do banco por meio de `SELECT current_database();`, cujo resultado foi `metopa_test`.

O teste operacional utilizou clientes HTTP independentes, com armazenamento separado dos cookies. Os fluxos de cadastro, login e logout utilizaram a sessão correspondente, o nome do header CSRF fornecido pela API e tokens válidos obtidos antes das operações protegidas.

Não execute a recriação de `metopa_test` enquanto o JAR estiver em execução utilizando esse banco. Não utilize o banco de desenvolvimento para preparar contas administrativas sintéticas.

#### Preparação das contas e validações iniciais

Foram cadastradas duas contas sintéticas exclusivas através de `POST /api/users`. As duas requisições retornaram HTTP 201 e as duas contas foram inicialmente persistidas como USER.

Uma das contas foi promovida diretamente no banco `metopa_test` antes do login administrativo, exclusivamente para preparar o cenário de teste. Essa operação não constitui um recurso de alteração de papéis na API. Não modifica os privilégios concedidos pelo cadastro público.

| Cenário | Resultado observado |
|---------|---------------------|
| Consulta anônima a `GET /api/auth/me` | `401 Unauthorized` |
| Login sem CSRF | `403 Forbidden` |
| Obtenção de CSRF para cadastro | `200 OK` |
| Cadastro de cada conta sintética | `201 Created` |
| Obtenção de CSRF antes do login | `200 OK`; cookie com Path=/, HttpOnly e SameSite=Lax |
| Login válido de cada conta | `200 OK`; rotação do identificador e preservação dos atributos do cookie |
| Consulta com o identificador anterior à rotação | `401 Unauthorized` |

A inspeção direta do header retornado por `GET /api/auth/csrf` confirmou, sem registrar o identificador:

```http
Set-Cookie: JSESSIONID=[REDACTED]; Path=/; HttpOnly; SameSite=Lax
```

#### Contrato do usuário atual e autorização administrativa

Com a conta regular autenticada, a consulta a `GET /api/auth/me` retornou HTTP 200 com o username correspondente e os papéis efetivos:

```json
{
  "username": "reader",
  "roles": ["USER"]
}
```

Com a conta administrativa autenticada, a consulta retornou HTTP 200 com a estrutura:

```json
{
  "username": "moderator",
  "roles": ["USER", "ADMIN"]
}
```

Os usernames nos exemplos são ilustrativos; os valores efetivamente recebidos corresponderam às contas sintéticas de cada sessão.

O endpoint administrativo utilizado na validação foi `GET /api/admin/moderation/reports`. A comparação confirmou:

| Cenário | USER | ADMIN |
|---------|------|-------|
| Consulta do usuário atual | `200`, roles `["USER"]` | `200`, roles `["USER", "ADMIN"]` |
| Consulta de denúncias administrativas | `403 Forbidden` | `200 OK` |
| Nova consulta do usuário atual | `200`, sessão e papéis preservados | `200`, sessão e papéis preservados |

A resposta 403 do usuário regular confirma que a extensão da representação pública não concede autoridade administrativa. A sessão permanece autenticada mesmo após a rejeição do acesso.

As duas sessões foram consultadas de forma independente. Cada cliente manteve o username e a lista de papéis da sua própria autenticação.

#### Logout e invalidação das sessões

O ciclo de logout foi validado para ambas as contas:

| Cenário | Resultado observado |
|---------|---------------------|
| Logout sem CSRF | `403 Forbidden` |
| Consulta após logout rejeitado | `200 OK`; mesma identidade e mesmos papéis |
| Obtenção de novo token CSRF | `200 OK` |
| Logout com CSRF válido | `200 OK` |
| Consulta depois do logout | `401 Unauthorized` |
| Reutilização do identificador invalidado | `401 Unauthorized` |

O logout do usuário regular não encerrou a sessão administrativa, que continuou retornando HTTP 200 e `["USER", "ADMIN"]` até seu próprio logout.

Todos os cenários da validação operacional passaram. Essa verificação complementa os testes MockMvc e confirma a execução do contrato no artefato empacotado; não representa uma nova validação da interface, de desempenho, de expiração de sessão ou de deployment cross-site.

#### Limpeza e continuidade da integração

As duas contas sintéticas foram removidas de `metopa_test` mediante seleção pelos usernames exatos, confirmando a remoção de dois registros e zero contas remanescentes. O diretório de storage temporário foi verificado vazio. O procedimento não exige alterações no banco de desenvolvimento.

A branch `feature/protected-navigation` do frontend permanece pausada na verificação inicial dos contratos, sem implementação de navegação protegida. A integração real da interface com o contrato estendido será validada após a consolidação da referência `backend-mvp-v0.1.4`.

## 5. Estratégia de desenvolvimento

O desenvolvimento utiliza incrementos pequenos.

Quando adequado, segue o ciclo:

```text
RED
  ↓
GREEN
  ↓
REFACTOR
```

### 5.1. RED

Primeiro, é criado um teste que reproduz o comportamento desejado.

Antes da implementação, o teste deve falhar pela ausência desse comportamento.

Essa falha confirma que o teste consegue identificar o problema.

Para correções identificadas durante integração operacional, a reprodução manual também fornece evidência do comportamento incorreto.

Essa reprodução não substitui os testes automatizados de regressão.

### 5.2. GREEN

Em seguida, é implementada a menor alteração necessária para satisfazer o teste.

A prioridade é corrigir o comportamento preservando os contratos existentes.

Uma correção de segurança não deve ser obtida desabilitando mecanismos necessários à proteção da aplicação.

### 5.3. REFACTOR

Após a aprovação dos testes, a implementação é revisada.

São avaliados:

- clareza;
- responsabilidades;
- duplicação;
- encapsulamento;
- nomes;
- necessidade real de abstrações;
- respeito aos limites modulares;
- preservação dos contratos;
- preservação dos mecanismos de segurança.

O refactor não deve alterar o comportamento validado.

### 5.4. Validação final

Depois da implementação, com PostgreSQL disponível:

```bash
./scripts/test-backend.sh
```

A validação completa ajuda a detectar regressões.

O comando também executa as fases posteriores aos testes, incluindo empacotamento.

Quando a alteração envolve comportamento dependente do servidor HTTP ou da inicialização da aplicação, recomenda-se validar também o JAR executável.

### 5.5. Exemplo: consistência transacional das capas

A `feature/cover-transaction-consistency` foi desenvolvida através de quatro ciclos RED → GREEN.

**Primeiro ciclo — rollback de substituição**

O teste identificou que o arquivo da capa substituta permanecia após o rollback do PostgreSQL.

A implementação passou a utilizar `TransactionSynchronization.afterCompletion()` para remover a nova capa quando a transação termina com `STATUS_ROLLED_BACK`.

**Segundo ciclo — commit de substituição**

O teste identificou que a capa anterior permanecia após uma substituição confirmada.

A implementação passou a utilizar `TransactionSynchronization.afterCommit()` para removê-la.

**Terceiro ciclo — substituições concorrentes**

O teste identificou armazenamento de um novo arquivo enquanto outra transação mantinha a obra bloqueada.

A implementação passou a adquirir `PESSIMISTIC_WRITE` antes de armazenar a nova capa.

**Quarto ciclo — metadados e capa**

O teste identificou uma situação em que a atualização dos metadados sobrescrevia a referência de uma capa substituída por outra transação.

`updateWork()` e `setCover()` passaram a utilizar o mesmo bloqueio pessimista.

Depois desses ciclos, a suíte completa foi executada com 248 testes aprovados.

Esse resultado representa um marco histórico, não a contagem atual.

### 5.6. Exemplo: remoção de capas

A `feature/creator-cover-removal` acrescentou cenários funcionais, transacionais, de segurança e concorrência.

O primeiro cenário verificou o comportamento esperado para a exclusão da capa pelo proprietário.

Durante o RED, o endpoint retornava `405 Method Not Allowed`.

A implementação introduziu:

- `DELETE /api/works/{workId}/cover`;
- `CatalogService.removeCover()`;
- `Work.clearCover()`;
- limpeza física após commit.

Os cenários desenvolvidos foram:

| Teste | Comportamento |
|-------|---------------|
| `shouldRemoveExistingCoverForWorkOwner()` | Remoção válida |
| `shouldPreserveCoverWhenRemovalRollsBack()` | Preservação após rollback |
| `shouldRemoveCoverIdempotentlyWhenWorkHasNoCover()` | Idempotência |
| `shouldRejectCoverRemovalFromAnotherUser()` | Autorização por propriedade |
| `shouldRejectUnauthenticatedCoverRemoval()` | Autenticação |
| `shouldRequireCsrfForCoverRemoval()` | Proteção CSRF |
| `shouldReturnNotFoundWhenRemovingCoverFromNonexistentWork()` | Recurso inexistente |
| `shouldPreserveReplacementWhenCoverRemovalCommitsConcurrently()` | Concorrência |
| `shouldDeleteCoverFileAfterRemovalCommit()` | Callback de commit |
| `shouldPreserveCoverFileAfterRemovalRollback()` | Callback de rollback |

A validação histórica dessa feature concluiu com 258 testes aprovados.

### 5.7. Exemplo: exclusão de obras

A `feature/creator-work-deletion` utilizou testes para orientar regras de domínio, autorização, transações e concorrência.

Classe principal:

```text
WorkDeletionIntegrationTests
```

**Primeiro conjunto — regras funcionais**

Os testes verificaram a exclusão de obras sem installments e a rejeição quando existem installments `DRAFT` ou `PUBLISHED`.

A implementação introduziu:

- `DELETE /api/works/{workId}`;
- `WorkDeletionController`;
- `CatalogService.deleteWork()`;
- `WorkDeletionGuard`;
- `PublicationWorkDeletionGuard`;
- `WorkHasInstallmentsException`;
- tratamento HTTP `409 Conflict`.

**Segundo conjunto — consistência transacional**

Os testes verificaram a remoção da capa após commit e sua preservação após rollback.

**Terceiro conjunto — segurança**

Foram verificados:

- usuário sem propriedade;
- ausência de autenticação;
- ausência de CSRF;
- obra inexistente.

**Quarto conjunto — concorrência**

Foram implementados testes para os dois possíveis ordenamentos entre exclusão de obra e criação de installment.

Ambos utilizam bloqueio pessimista sobre a obra.

**Quinto conjunto — integridade referencial**

A migration V10 introduziu foreign keys para impedir a exclusão de obras com installments e remover referências dependentes.

Os testes verificam:

- biblioteca;
- progresso de leitura;
- integridade direta no PostgreSQL;
- gêneros associados.

A validação histórica concluiu com 273 testes aprovados.

### 5.8. Exemplo: descoberta pública paginada

A descoberta pública foi desenvolvida com testes de repository, service, controller e integração.

Endpoint:

```http
GET /api/works
```

Parâmetros:

```text
page
size
```

Padrões:

```text
page = 0
size = 20
```

O tamanho permitido é de 1 a 50.

Os testes verificam:

- obras com conteúdo publicado;
- exclusão de obras que possuem apenas drafts;
- prevenção de duplicados;
- filtragem por gênero;
- paginação no PostgreSQL;
- contagem de obras distintas;
- ordenação determinística;
- primeira página;
- páginas seguintes;
- páginas fora do intervalo;
- parâmetros inválidos.

O repository retorna `Page<UUID>`.

O serviço recupera os resumos das obras selecionadas.

A resposta HTTP utiliza `PublishedWorksPageResponse`.

Campos:

```text
content
page
size
totalElements
totalPages
```

### 5.9. Exemplo: busca pública por título

A `feature/public-work-title-search` acrescentou a busca parcial por título.

Exemplo:

```http
GET /api/works?title=dragon
```

A busca pode ser combinada com gênero e paginação:

```http
GET /api/works?title=dragon&genre=SCI_FI&page=0&size=10
```

**Persistência**

Os testes verificam:

- busca parcial;
- correspondência case-insensitive;
- exclusão de drafts;
- combinação de filtros;
- contagem;
- paginação;
- caracteres especiais.

A implementação utiliza PostgreSQL `ILIKE` com escape explícito.

**Service**

Os testes verificam:

- normalização;
- `null`;
- textos em branco;
- preservação do gênero;
- seleção da consulta;
- escape de caracteres;
- mapeamento;
- paginação;
- páginas vazias.

**HTTP**

Os testes verificam o recebimento e a validação dos parâmetros.

**Integração**

`PublishedWorkDiscoveryIntegrationTests` exercita o fluxo:

```text
HTTP
  ↓
PublishedWorkController
  ↓
PublicationService
  ↓
InstallmentRepository
  ↓
PostgreSQL
```

A validação histórica dessa etapa concluiu com 304 testes aprovados.

### 5.10. Exemplo: registro de denúncias

A `feature/minimal-moderation` introduziu o domínio de denúncias.

O desenvolvimento passou a verificar:

- validação de motivos;
- descrição da denúncia;
- existência da obra;
- identificação do denunciante;
- criação no estado `OPEN`;
- persistência;
- resposta HTTP;
- autenticação e CSRF.

Classes relacionadas:

```text
ModerationReportTests
ModerationServiceTests
ModerationReportRepositoryTests
WorkReportControllerTests
ModerationReportIntegrationTests
```

Os testes de domínio validam regras da entidade.

Os testes de service verificam a orquestração.

Os testes HTTP verificam o contrato.

Os testes de integração verificam a persistência real.

### 5.11. Exemplo: início de análise administrativa

Uma denúncia começa no estado `OPEN`.

O administrador pode iniciar sua análise, alterando o estado para `UNDER_REVIEW`.

Fluxo:

```text
OPEN
  ↓
UNDER_REVIEW
```

Os testes verificam:

- transição válida;
- rejeição de transição duplicada;
- justificativa administrativa;
- identificação do administrador;
- registro da auditoria;
- autorização `ROLE_ADMIN`;
- rollback;
- concorrência.

Classes relacionadas:

```text
ModerationServiceStartReviewTests
ModerationStartReviewTransactionIntegrationTests
ModerationStartReviewConcurrencyIntegrationTests
AdminModerationStartReviewControllerTests
AdminModerationStartReviewIntegrationTests
```

A transição utiliza bloqueio pessimista.

Duas operações concorrentes não devem registrar validamente o início da mesma análise utilizando o estado `OPEN` anterior.

### 5.12. Exemplo: resolução administrativa

A resolução exige uma denúncia em `UNDER_REVIEW`.

Decisões:

```text
NO_VIOLATION
WORK_RESTRICTED
```

**Sem violação**

A denúncia passa para `RESOLVED`, sem alterar a visibilidade da obra.

**Com restrição**

A denúncia passa para `RESOLVED`, enquanto a obra passa para `RESTRICTED`.

As alterações e a auditoria participam da transação.

Os testes verificam:

- decisões válidas;
- rejeição de decisões inválidas;
- preservação dos dados após falha;
- restrição da obra;
- persistência da auditoria;
- rejeição de resolução duplicada;
- autorização administrativa;
- códigos HTTP.

Classes relacionadas:

```text
ModerationServiceResolveTests
ModerationResolveTransactionIntegrationTests
AdminModerationResolveControllerTests
AdminModerationResolveIntegrationTests
```

### 5.13. Exemplo: restauração administrativa

A moderação também permite restaurar uma obra restringida.

A operação exige uma denúncia:

- `RESOLVED`;
- com decisão `WORK_RESTRICTED`.

A obra precisa estar `RESTRICTED`.

A restauração altera a visibilidade para `PUBLIC`.

A decisão original permanece armazenada.

Uma auditoria `WORK_RESTORED` registra a ação posterior.

Os testes verificam:

- restauração válida;
- preservação da decisão;
- persistência da auditoria;
- rejeição de restauração duplicada;
- rejeição de usuários regulares;
- rollback;
- recuperação do acesso público.

Para um recurso público que possui conteúdo publicado, os cenários verificam:

```text
PUBLIC
  ↓
200 OK

RESTRICTED
  ↓
404 Not Found

PUBLIC novamente
  ↓
200 OK
```

A suíte completa após a implementação da moderação mínima confirmou 441 testes aprovados.

### 5.14. Exemplo: reconciliação de arquivos órfãos

A `feature/orphan-file-reconciliation` acrescentou testes de inventário, consultas de referências, exclusão segura, coordenação concorrente, falhas e execução operacional.

A primeira regressão completa executou 495 testes:

```text
Tests run: 495
Failures: 0
Errors: 5
Skipped: 0
```

Quatro erros ocorreram porque `CatalogServiceTests` e `PublicationServiceTests` ainda não possuíam mocks para a nova dependência `StorageOperationGuard`.

A falha de `ReadingProgressRepositoryTests` ocorreu porque o Spring tentou substituir o datasource por um banco embarcado indisponível.

Os testes de serviços foram atualizados para verificar a ordem de aquisição do lock e armazenamento.

O teste de repositório recebeu:

```java
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
```

A validação direcionada confirmou:

| Classe | Testes aprovados |
|--------|------------------|
| `CatalogServiceTests` | 19 |
| `PublicationServiceTests` | 50 |
| `ReadingProgressRepositoryTests` | 1 |
| Total | 70 |

A segunda regressão completa confirmou 495 testes aprovados, sem falhas, erros ou testes ignorados, e gerou o JAR executável.

A execução de `OrphanFileReconciliationIntegrationTests` também evidenciou acúmulo de registros quando o banco era reutilizado.

Com o script local, duas execuções consecutivas partiram de um schema vazio, aplicaram as 18 migrations e aprovaram os oito cenários, com as mesmas contagens finais de registros verificadas.

Isso demonstra repetibilidade entre essas execuções, não isolamento individual de todos os testes.

A feature foi posteriormente integrada pelo Pull Request #40.

A CI pré-merge e a CI pós-merge foram aprovadas.

O resultado passou a integrar a referência histórica `backend-mvp-v0.1.0`.

### 5.15. Exemplo: correção das respostas de segurança

A `fix/security-error-responses` foi iniciada após a implementação da infraestrutura HTTP compartilhada do frontend.

Durante a integração real, foi identificado que uma requisição de login sem token CSRF retornava incorretamente:

```http
401 Unauthorized
```

O comportamento esperado era:

```http
403 Forbidden
```

#### Reprodução do problema

A investigação identificou a seguinte sequência:

```text
POST /api/auth/login sem CSRF
    |
    v
CsrfFilter rejeita a requisição
    |
    v
AccessDeniedHandler padrão
    |
    v
403 Forbidden
    |
    v
Processamento interno de /error
    |
    v
Verificação de autenticação
    |
    v
401 Unauthorized observado pelo cliente
```

O problema não estava na ausência da proteção CSRF.

A proteção funcionava inicialmente, mas o processamento posterior modificava a resposta observada pelo cliente.

A reprodução foi confirmada através de requisições HTTP reais.

#### Correção

A implementação acrescentou um `AccessDeniedHandler` explícito em:

```text
WebSecurityConfiguration
```

O handler reutiliza o método existente `writeProblem()`.

A resposta é escrita diretamente com:

```text
Status: 403
Content-Type: application/problem+json
```

Sem depender de `sendError()` para o fluxo corrigido.

A alteração preserva:

- `CsrfFilter`;
- autenticação por sessão;
- `AuthenticationProvider`;
- regras de autorização;
- endpoints públicos;
- endpoints privados;
- autorização administrativa;
- tratamento de credenciais inválidas;
- proteção do endpoint `/error`.

Não foram introduzidas novas migrations nem dependências.

#### Testes de regressão

Foi criada a classe:

```text
src/test/java/metopa/identity/web/SecurityErrorResponseIntegrationTests.java
```

A classe utiliza servidor HTTP real e contém nove cenários de integração.

A classe existente:

```text
src/test/java/metopa/identity/web/WebSecurityAuthorizationTests.java
```

também foi atualizada para verificar os contratos de segurança.

Validação direcionada:

```text
SecurityErrorResponseIntegrationTests: 9 testes aprovados
WebSecurityAuthorizationTests: 6 testes aprovados
```

#### Regressão completa

A suíte completa foi executada em ambiente isolado:

```text
Tests run: 504
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

O JAR também foi executado diretamente e os códigos HTTP foram confirmados através de `curl`.

#### Integração com o frontend

A correção estabelece um contrato mais preciso para a futura implementação de autenticação por sessão no frontend.

A normalização de respostas HTTP pode distinguir:

- ausência de autenticação;
- credenciais inválidas;
- acesso negado;
- falhas de CSRF.

Entretanto, nem toda resposta `403` representa uma falha de CSRF, e uma resposta `403` não implica necessariamente que a sessão autenticada foi encerrada.

A correção foi integrada pelo PR #41, com CI pré-merge e pós-merge aprovadas, estabelecendo `backend-mvp-v0.1.1` antes da implementação de `feature/session-authentication` no frontend.

### 5.16. Exemplo: correção da codificação de senhas

A branch `fix/password-encoding` foi criada a partir de `2c9134e`, após a identificação de uma incompatibilidade durante a revisão do contrato de cadastro do frontend.

#### Diagnóstico e RED

`CreateUserCommand` utiliza `@NotBlank` e `@Size(min = 12, max = 128)`. O encoder original retornado por `PasswordEncoderFactories.createDelegatingPasswordEncoder()` utilizava BCrypt para novas senhas.

A reprodução com as dependências resolvidas no projeto revelou:

| Entrada | Bytes UTF-8 | Encoder BCrypt original |
|---------|------------:|-------------------------|
| 12 caracteres ASCII | 12 | Aceita |
| 72 caracteres ASCII | 72 | Aceita |
| 73 caracteres ASCII | 73 | Rejeitada |
| 128 caracteres ASCII | 128 | Rejeitada |
| 36 ocorrências de é | 72 | Aceita |
| 37 ocorrências de é | 74 | Rejeitada |

A falha apresentava:

```text
IllegalArgumentException: password cannot be more than 72 bytes
```

Foi criada a classe `SecurityConfigurationTests`. A primeira execução dos nove cenários de regressão confirmou uma falha de asserção, três erros e cinco testes aprovados.

Antes da correção, a primeira versão de `UserRegistrationIntegrationTests` reproduziu o problema através do servidor HTTP real: o cadastro com 12 caracteres ASCII passou, enquanto os cadastros com 128 caracteres ASCII e 128 ocorrências de é falharam. A exceção não tratada do encoder resultou em HTTP 401 após o processamento interno de erro; isso não representava uma falha de autenticação do cadastro.

#### GREEN e regressão

Foi introduzida a dependência `org.bouncycastle:bcprov-jdk18on:1.87` após confirmar que a versão não estava gerenciada pelo effective POM.

A configuração passou a utilizar `DelegatingPasswordEncoder`, com Argon2id (`argon2`) para novas senhas e BCrypt (`bcrypt`) para verificação de credenciais existentes. Os parâmetros Argon2id são salt de 16 bytes, hash de 32 bytes, paralelismo 1, memória de 19456 KiB e duas iterações.

A política de senha, o modelo de autenticação, a segurança HTTP e a persistência foram preservados. Não há migração de hashes ou atualização automática de credenciais legadas nesta entrega.

Os nove testes do encoder e os três cenários iniciais de integração passaram após a correção. A cobertura foi ampliada para dez testes do encoder, incluindo os parâmetros do hash, e oito testes de integração, incluindo os limites inválidos, a autenticação real, a preservação da entrada original e a conta BCrypt legada.

#### Validação final local

A validação direcionada aprovou os 38 testes das cinco classes de identidade e segurança descritas na seção 4.4. A execução isolada completa confirmou:

```text
Tests run: 522
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

O JAR foi empacotado e validado operacionalmente, incluindo inspeção dos hashes no PostgreSQL, autenticação legada e medições de latência (seção 4.9).

Os commits de implementação e testes são `7e28cf5` e `8fd517f`. A correção foi integrada pelo PR #42, merge commit `61c312a`, com CI pré-merge e pós-merge aprovadas. A tag `backend-mvp-v0.1.2` foi publicada em 22/12/2026.

### 5.17. Exemplo: correção da política de cookies de sessão

A branch `fix/session-cookie-samesite` foi criada a partir de `61c312a`, após a validação da autenticação pelo frontend real.

#### RED

A ausência de SameSite explícito foi reproduzida em dois testes de integração com servidor HTTP real:

- `shouldIssueSessionCookieWithHttpOnlyAndSameSiteLax`;
- `shouldPreserveSessionCookiePolicyAfterLoginRotation`.

A execução inicial de 25/12/2026 observou os atributos `path=/` e `httponly`, mas não encontrou `samesite=lax`.

```text
Tests run: 2, Failures: 2, Errors: 0, Skipped: 0
BUILD FAILURE
```

As duas falhas confirmaram o defeito esperado na declaração do atributo, sem falhas de inicialização ou erros de execução.

#### GREEN

A política foi configurada em `src/main/resources/application.properties`:

```properties
server.servlet.session.cookie.same-site=lax
```

A configuração exclusiva dos testes foi movida de seu antigo local na raiz dos recursos de teste para `src/test/resources/config/application.properties`, preservando integralmente seu conteúdo. O objetivo foi evitar o sombreamento do arquivo principal de configuração no classpath de teste e permitir que as propriedades de teste sobrescrevam as propriedades correspondentes da aplicação sem substituir o arquivo principal inteiro.

A política SameSite é declarada somente na configuração principal. Não há duplicação da propriedade nos testes nem alteração da cadeia de filtros de segurança.

```bash
./scripts/test-backend.sh SessionCookieIntegrationTests
```

```text
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

A validação direcionada posterior confirmou também os nove testes das respostas de segurança e os seis de autorização.

#### Validação consolidada

```bash
./scripts/test-backend.sh
```

```text
Tests run: 524, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

A execução completa confirmou a compatibilidade da nova configuração com os testes existentes. O JAR foi inspecionado e executado, e a validação real de sessão foi aprovada com HTTP direto e com o frontend (seção 4.10).

A correção não introduziu dependências, migrations, alterações na codificação de senhas ou modificações nos contratos de segurança existentes. Foi integrada pelo PR #43 (merge commit `0f14fdf`), com CI pré-merge e pós-merge aprovadas e publicação de `backend-mvp-v0.1.3` em 26/12/2026.

### 5.18. Exemplo: extensão dos papéis efetivos do usuário autenticado

A branch `feature/current-user-roles` foi criada a partir de `0f14fdf` após a verificação do contrato de identidade durante o incremento inicial de `feature/protected-navigation` no frontend. A consulta existente retornava somente `username`, embora o Spring Security já mantivesse as autoridades correspondentes aos papéis USER e ADMIN.

A extensão é aditiva: representa um comportamento novo, não uma falha na autorização administrativa existente.

#### RED

Foi criada a classe `CurrentUserRolesIntegrationTests` no pacote `metopa.identity.web`, com seis cenários de integração. A execução inicial em 26/12/2026 confirmou:

```bash
./scripts/test-backend.sh CurrentUserRolesIntegrationTests
```

```text
Tests run: 6, Failures: 5, Errors: 0, Skipped: 0
BUILD FAILURE
```

As cinco falhas ocorreram na asserção do campo `$.roles`:

```text
No value at JSON path "$.roles"
```

O cenário anônimo já estava aprovado. O resultado confirma a ausência do comportamento esperado, sem indicar falha de inicialização. A execução total durou aproximadamente 50,948 segundos.

#### GREEN

`AuthenticationController` passou a derivar os papéis das autoridades de `Authentication`, reunindo os valores em um conjunto e filtrando a lista explícita `["USER", "ADMIN"]` de acordo com a presença das autoridades correspondentes.

`CurrentUserResponse` foi estendido com `List<String> roles`, preservando `username`. O campo não depende de uma leitura adicional do papel persistido. A representação é determinística, sem duplicatas e sem exposição indiscriminada de autoridades internas.

A configuração de segurança, o mapeamento de autoridades no login, as entidades, as dependências, as migrations e as regras de autorização permanecem inalterados.

```bash
./scripts/test-backend.sh CurrentUserRolesIntegrationTests
```

```text
Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

A execução total GREEN durou aproximadamente 46,536 segundos.

#### Regressão e validação consolidada

As classes relacionadas à identidade, autenticação, autorização administrativa e segurança passaram na validação direcionada descrita na seção 4.4.

```bash
./scripts/test-backend.sh
```

```text
Tests run: 530, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Em 26/12/2026, a execução completa levou aproximadamente 2 minutos e 06 segundos, incluindo o empacotamento do JAR. O commit `da2674e` registra a implementação e seus testes.

A validação operacional confirmou o novo contrato, os acessos USER e ADMIN ao endpoint administrativo, a independência das sessões, CSRF, atributos de cookie e logout, conforme a seção 4.11. A revisão documental e a integração protegida precedem a publicação da nova referência `backend-mvp-v0.1.4`.

## 6. Cobertura funcional

Os testes estão distribuídos entre os domínios e responsabilidades da aplicação.

### 6.1. Identity

Os testes verificam:

- criação de contas;
- campos obrigatórios;
- normalização;
- unicidade de username e e-mail;
- persistência;
- geração de identificadores;
- armazenamento seguro das senhas;
- Argon2id como algoritmo padrão, parâmetros e salts independentes;
- senhas longas ASCII e multibyte, limites de cadastro e preservação da entrada;
- verificação BCrypt legada sem atualização automática do hash;
- autenticação;
- sessões HTTP;
- emissão de `JSESSIONID` com `HttpOnly` e `SameSite=Lax`;
- rotação do identificador no login e rejeição do identificador anterior;
- login e logout;
- consulta do usuário autenticado;
- preservação de username e representação dos papéis efetivos da sessão;
- lista de papéis ordenada, sem duplicatas e limitada aos valores públicos reconhecidos;
- ausência de inferência de papéis não concedidos;
- credenciais inválidas;
- papéis `USER` e `ADMIN`;
- persistência do papel da conta;
- carregamento das autoridades no Spring Security;
- autorização de endpoints administrativos;
- rejeição de login sem CSRF;
- rejeição de login com CSRF inválido;
- rejeição de logout sem CSRF;
- preservação da sessão após logout rejeitado;
- encerramento da sessão após logout válido;
- distinção entre `401` e `403`;
- respostas `application/problem+json`;
- preservação dos endpoints públicos;
- proteção do endpoint `/error`;
- comportamento das respostas através de servidor HTTP real.

Classes relacionadas:

```text
CreateUserCommandTests
IdentityServiceTests
IdentityServiceValidationTests
UserAccountTests
UserAccountRepositoryTests
IdentityUserDetailsServiceTests
UserControllerTests
AuthenticationIntegrationTests
WebSecurityAuthorizationTests
SecurityErrorResponseIntegrationTests
SecurityConfigurationTests
UserRegistrationIntegrationTests
SessionCookieIntegrationTests
CurrentUserRolesIntegrationTests
```

O registro regular não deve conceder privilégios administrativos.

Os testes de integração verificam que a configuração de segurança utiliza os papéis persistidos. `IdentityUserDetailsService` estabelece as autoridades efetivas e o contrato de consulta representa os papéis dessas autoridades. Os testes de representação complementam, sem substituir, os testes de autorização administrativa.

### 6.2. Catalog

Os testes verificam:

- criação de obras;
- associação com proprietário;
- normalização de metadados;
- atualização;
- rejeição de alterações não autorizadas;
- persistência de gêneros;
- substituição de gêneros;
- listagem do criador;
- isolamento entre usuários;
- capas;
- compensação de uploads;
- limpeza após commit;
- rollback;
- concorrência;
- exclusão de obras;
- integridade referencial;
- visibilidade `PUBLIC`;
- visibilidade `RESTRICTED`;
- transições de restrição e restauração;
- persistência do estado de visibilidade.

Classes específicas de visibilidade:

```text
WorkVisibilityTests
WorkVisibilityRepositoryTests
```

A visibilidade é uma propriedade da obra e não deve ser confundida com a publicação dos installments.

Os testes de integração com PostgreSQL verificam a persistência das alterações.

`WorkRepositoryTests` também verifica que o inventário relacional de capas inclui referências de obras públicas e restritas, sem incluir valores nulos.

### 6.3. Publication

Os testes verificam:

- criação de installments;
- unicidade de tipo e número;
- atualização de metadados;
- restrições do estado `DRAFT`;
- restrições de modificação de `PUBLISHED`;
- criação de páginas;
- upload multipart;
- armazenamento e leitura;
- numeração;
- reordenação;
- exclusão de páginas;
- exclusão de installments;
- publicação;
- consultas de gerenciamento;
- propriedade;
- transações;
- rollback;
- concorrência;
- integridade com obras;
- descoberta pública;
- gênero;
- título;
- caracteres especiais;
- combinação de filtros;
- paginação;
- contagem;
- ordenação;
- metadados de paginação;
- exclusão de obras restritas da descoberta;
- bloqueio do conteúdo público;
- restauração da disponibilidade pública.

A cobertura verifica que restringir uma obra não modifica os estados `PUBLISHED` de seus installments.

O bloqueio ocorre na disponibilização pública do conteúdo.

`PageRepositoryTests` verifica a consulta das chaves de armazenamento de páginas, inclusive de installments em draft.

A coleta de referências para reconciliação não depende do estado de publicação.

### 6.4. Library

Os testes verificam:

- inclusão de obras;
- restrição a obras com conteúdo publicado;
- prevenção de duplicidade;
- listagem;
- isolamento por usuário;
- ordenação;
- remoção idempotente;
- integridade referencial;
- exclusão em cascata.

A exclusão em cascata é verificada em `WorkDeletionIntegrationTests`.

A restrição administrativa de visibilidade não representa exclusão física da obra.

### 6.5. Reading

Os testes verificam:

- registro de progresso;
- atualização;
- consulta;
- identificação da obra e do installment pela página;
- restrição a conteúdo publicado;
- páginas inexistentes;
- independência da biblioteca;
- integridade referencial;
- exclusão em cascata;
- bloqueio de criação e atualização de progresso em obras restritas.

A restrição de visibilidade não deve eliminar automaticamente o progresso persistido.

O progresso existente e a possibilidade de novas atualizações são comportamentos distintos.

### 6.6. Media

Os testes verificam:

- armazenamento binário;
- geração de `storageKey`;
- leitura;
- exclusão;
- exclusão idempotente de arquivos inexistentes;
- proteção contra caminhos fora da raiz;
- validação do formato canônico das chaves;
- validação dos namespaces;
- inventário de arquivos gerenciados;
- ordenação do inventário;
- rejeição de links simbólicos;
- rejeição de tipos incompatíveis nos caminhos;
- coordenação por advisory locks transacionais;
- integração com `BinaryStorage`;
- remoção após commit;
- preservação após rollback.

A restrição administrativa de uma obra não remove seus arquivos.

Arquivos ainda referenciados por obras `RESTRICTED` continuam válidos.

### 6.7. Moderation

A implementação de moderação possui testes de domínio, repositories, services, controllers e integração.

#### Registro de denúncias

Verifica:

- criação;
- validação;
- persistência;
- existência da obra;
- identificação do denunciante;
- status inicial.

#### Estados

```text
OPEN
UNDER_REVIEW
RESOLVED
```

Os testes verificam transições válidas e inválidas.

#### Decisões

```text
NO_VIOLATION
WORK_RESTRICTED
```

Os testes verificam os efeitos das decisões.

#### Auditoria

```text
REVIEW_STARTED
REPORT_RESOLVED
WORK_RESTORED
```

Os testes verificam a persistência das ações administrativas.

#### Segurança

Os testes verificam:

- usuário autenticado;
- administrador;
- usuário regular;
- ausência de sessão;
- ausência de CSRF;
- autoridades do Spring Security.

#### Transações

Os testes verificam:

- consistência entre denúncia e obra;
- rollback;
- preservação do estado anterior;
- ausência de auditoria indevida;
- rejeição de operações duplicadas.

#### Concorrência

Os testes verificam o início de análise com transações concorrentes e bloqueios pessimistas.

#### Restauração

Os testes verificam:

- visibilidade `RESTRICTED` antes da operação;
- visibilidade `PUBLIC` depois;
- preservação da decisão `WORK_RESTRICTED`;
- auditoria `WORK_RESTORED`;
- rejeição de restauração duplicada;
- recuperação do acesso público.

### 6.8. Reconciliation

| Classe | Testes | Responsabilidade |
|--------|--------|------------------|
| `OrphanFileReconciliationServiceTests` | 8 | Seleção, falhas de inventário e referências, recuperação após exclusão parcial |
| `OrphanFileReconciliationIntegrationTests` | 8 | Preservação, exclusão, idempotência e coordenação com uploads reais |
| `OrphanFileReconciliationRunnerTests` | 7 | Modos, logs, entrada inválida e propagação de falhas |
| `OrphanFileReconciliationRunnerConfigurationTests` | 4 | Profile e configuração do modo |

Os testes de `LocalBinaryStorageTests` e `StorageOperationGuardIntegrationTests` complementam essa cobertura no módulo `media`.

| Classe complementar | Testes |
|---------------------|--------|
| `LocalBinaryStorageTests` | 26 |
| `StorageOperationGuardIntegrationTests` | 3 |

Os números das classes referem-se à validação dessa implementação.

Esses testes integravam a suíte histórica de 495 testes e permanecem incluídos na suíte atual de 530 testes.

Não representam uma suíte adicional separada.

## 7. Segurança

Os testes verificam os mecanismos de autenticação, autorização, proteção CSRF e tratamento de falhas de segurança utilizados pela aplicação.

### 7.1. Autenticação

Operações privadas exigem sessão autenticada.

Os testes verificam respostas apropriadas para usuários não autenticados.

A descoberta pública dispensa sessão.

As operações administrativas de moderação exigem autenticação e autorização.

O carregamento das autoridades é validado em testes relacionados a `IdentityUserDetailsService`.

A autenticação utiliza sessão HTTP e cookies gerenciados pelo servidor.

O recebimento de um cookie `JSESSIONID` não demonstra, isoladamente, que o usuário está autenticado.

Uma sessão também pode existir para armazenar informações relacionadas à proteção CSRF.

A consulta:

```http
GET /api/auth/me
```

permite determinar se existe um usuário autenticado. O contrato estendido preserva o username e retorna os papéis públicos derivados das autoridades efetivas da autenticação atual.

Os testes verificam o estado da autenticação antes e depois de login e logout, assim como a representação exata dos papéis de usuários regulares e administradores. Requisições anônimas continuam recebendo HTTP 401, e uma autenticação sem autoridades públicas reconhecidas recebe um array vazio.

O cookie de sessão possui política explícita `SameSite=Lax`, declarada na configuração principal da aplicação. Os testes verificam a preservação de `HttpOnly`, a rotação do identificador no login e a impossibilidade de acesso autenticado com o identificador anterior.

SameSite é uma proteção complementar no navegador, não um substituto para a validação CSRF. A política de cookies não é utilizada para inferir o estado de autenticação do usuário.

### 7.2. Autorização

As operações de gerenciamento de obras são restritas aos proprietários.

Os testes verificam que usuários não podem modificar recursos de terceiros.

Na moderação, os endpoints administrativos exigem:

```text
ROLE_ADMIN
```

Os testes verificam que usuários com papel `USER` não podem realizar transições administrativas.

A existência de sessão autenticada não significa autorização administrativa.

A correção da resposta `403 Forbidden` não altera as regras de acesso existentes.

A extensão do campo `roles` também não altera essas regras. A autorização continua sendo aplicada pelo backend, independentemente da navegação ou da representação dos papéis no frontend. A ausência de um papel na representação pública não deve ser confundida com ausência de autenticação. Para a autorização administrativa, a autoridade exigida permanece `ROLE_ADMIN`.

### 7.3. CSRF

Operações protegidas que alteram estado exigem token CSRF válido.

Os testes verificam:

- registro de contas;
- login;
- logout;
- criação e alteração de recursos protegidos;
- exclusão de capas;
- exclusão de obras;
- registro de denúncias;
- início de análise;
- resolução;
- restauração.

Uma requisição sem o token exigido deve ser rejeitada antes de modificar o estado protegido.

O token pode ser obtido através de:

```http
GET /api/auth/csrf
```

O cliente deve:

1. obter o token;
2. preservar os cookies associados;
3. utilizar o nome de header informado pela API;
4. enviar o token na requisição protegida;
5. obter um novo token após alterações do estado de autenticação, quando necessário.

A proteção CSRF pode rejeitar uma requisição antes da autenticação ou da autorização do recurso.

Por isso, uma requisição anônima que utiliza um método protegido e não apresenta CSRF válido pode retornar `403 Forbidden`, mesmo quando o recurso também exige autenticação.

Um `401 Unauthorized` não deve ser esperado automaticamente para todas as requisições anônimas, independentemente do método e dos demais requisitos de segurança.

### 7.4. Respostas HTTP

Os códigos verificados incluem:

```text
200 OK
201 Created
204 No Content
400 Bad Request
401 Unauthorized
403 Forbidden
404 Not Found
409 Conflict
```

#### Autenticação necessária

Quando uma requisição alcança a verificação de autenticação de um recurso protegido sem possuir uma sessão autenticada:

```http
401 Unauthorized
```

```json
{
  "title": "Authentication required",
  "status": 401,
  "detail": "Authentication is required to access this resource."
}
```

#### Credenciais inválidas

Quando a requisição de login apresenta CSRF válido, mas as credenciais são inválidas:

```http
401 Unauthorized
```

```json
{
  "title": "Authentication failed",
  "status": 401,
  "detail": "Invalid username or password."
}
```

#### Acesso negado

Quando uma requisição é rejeitada pelo tratamento de acesso negado do Spring Security:

```http
403 Forbidden
```

```json
{
  "title": "Access denied",
  "status": 403,
  "detail": "Access to this resource is denied."
}
```

As respostas acima utilizam:

```text
application/problem+json
```

Os testes verificam a coerência entre o código HTTP e o campo `status` do corpo.

As exceções de domínio tratadas pelos controllers podem possuir títulos e detalhes específicos.

A existência de uma resposta `403` não significa que todos os erros de autorização possuam necessariamente o mesmo corpo.

#### Remoção de capas

| Situação | Resposta |
|----------|----------|
| Remoção válida | `204` |
| Capa já ausente | `204` |
| Sem autenticação, sem rejeição anterior por CSRF | `401` |
| Sem propriedade | `403` |
| CSRF ausente ou inválido | `403` |
| Obra inexistente | `404` |

#### Exclusão de obras

| Situação | Resposta |
|----------|----------|
| Obra sem installments | `204` |
| Obra com `DRAFT` | `409` |
| Obra com `PUBLISHED` | `409` |
| Sem autenticação, sem rejeição anterior por CSRF | `401` |
| Sem propriedade | `403` |
| CSRF ausente ou inválido | `403` |
| Obra inexistente | `404` |

A idempotência HTTP diz respeito ao efeito pretendido sobre o recurso, não à obrigação de repetir o mesmo código.

#### Descoberta pública

| Situação | Resposta |
|----------|----------|
| Consulta válida | `200` |
| Nenhum resultado | `200` |
| Página fora do intervalo | `200` |
| Gênero inválido | `400` |
| `page` negativo | `400` |
| `size` inválido | `400` |

#### Moderação administrativa

| Situação | Resposta |
|----------|----------|
| Listagem válida | `200` |
| Início de análise válido | `204` |
| Resolução válida | `204` |
| Restauração válida | `204` |
| Dados inválidos | `400` |
| Sem autenticação, sem rejeição anterior por CSRF | `401` |
| Sem `ROLE_ADMIN` | `403` |
| CSRF ausente ou inválido | `403` |
| Denúncia inexistente | `404` |
| Transição inválida | `409` |
| Operação duplicada incompatível | `409` |

Os testes também verificam a preservação dos dados após rejeições.

### 7.5. Visão pública e administrativa

Os testes distinguem:

- conteúdo público;
- conteúdo `DRAFT`;
- gerenciamento do proprietário;
- operações administrativas de moderação;
- conteúdo publicado de obras restritas.

Uma obra precisa possuir conteúdo publicado e visibilidade `PUBLIC` para ser disponibilizada na descoberta.

O proprietário possui endpoints próprios de gerenciamento.

Os administradores possuem endpoints específicos para moderação.

A restrição administrativa não modifica a propriedade da obra.

### 7.6. Visibilidade de obras

A disponibilidade pública depende de:

```text
Installment.status = PUBLISHED
Work.visibility = PUBLIC
```

Os testes verificam:

- exclusão de obras restritas da descoberta;
- indisponibilidade de detalhes públicos;
- indisponibilidade de conteúdo de installments;
- bloqueio de páginas públicas;
- bloqueio de capas públicas;
- proteção do progresso de leitura;
- restauração do acesso após mudança para `PUBLIC`.

A implementação utiliza `404 Not Found` para recursos de leitura pública indisponíveis devido à restrição.

### 7.7. Segurança da moderação

Os testes verificam a diferença entre autenticação e autorização.

Um usuário regular autenticado não pode:

- consultar a listagem administrativa de denúncias;
- iniciar análise;
- resolver denúncias;
- restringir obras administrativamente;
- restaurar obras.

Essas operações dependem de `ROLE_ADMIN`.

A identidade do administrador utilizada na auditoria é obtida pela aplicação.

O cliente não informa um identificador administrativo arbitrário para assumir a autoria da ação.

### 7.8. Matriz de regressão das respostas de segurança

`SecurityErrorResponseIntegrationTests` verifica nove cenários utilizando servidor HTTP real.

| Cenário | Resultado esperado |
|---------|--------------------|
| Login sem CSRF | `403`; usuário permanece não autenticado |
| Login com CSRF inválido | `403`; usuário permanece não autenticado |
| Login com CSRF válido e credenciais inválidas | `401` |
| Login com CSRF válido e credenciais válidas | `200`; sessão autenticada |
| Logout sem CSRF | `403`; autenticação preservada |
| Logout com CSRF válido | `200`; autenticação encerrada |
| Consulta anônima a `/api/auth/me` | `401` |
| Acesso anônimo direto a `/error` | `401` |
| Consulta pública a `/api/works` | `200` |

As verificações consideram, conforme o cenário:

- código HTTP;
- tipo de conteúdo;
- corpo da resposta;
- estado da autenticação;
- preservação dos cookies;
- comportamento posterior da sessão.

Essa matriz complementa os testes existentes em `WebSecurityAuthorizationTests`.

Os testes com servidor HTTP real são particularmente importantes porque o defeito original dependia do processamento interno de erro pelo container servlet.

A utilização exclusiva de MockMvc poderia não reproduzir integralmente esse fluxo.

A correção preserva o significado das respostas:

```text
401 = autenticação necessária ou falha de autenticação

403 = requisição rejeitada por uma regra de acesso ou proteção
```

Uma resposta `403` não deve ser interpretada automaticamente como encerramento da sessão.

### 7.9. Matriz de regressão da codificação de senhas

`SecurityConfigurationTests` contém dez testes unitários, abrangendo:

- encoder padrão Argon2id e prefixo delegado;
- parâmetros de memória, iterações e paralelismo;
- tamanhos do salt e do hash;
- codificação e verificação de senha ASCII de 128 caracteres;
- codificação e verificação de senha multibyte de 128 caracteres;
- diferenciação de entradas após 72 bytes;
- rejeição de senha incorreta;
- geração de hashes diferentes para a mesma senha;
- verificação de hashes BCrypt existentes;
- compatibilidade com o limite de persistência de 255 caracteres.

Essa lista descreve os comportamentos cobertos; um teste pode verificar mais de uma propriedade. A classe não exige servidor HTTP ou banco de dados.

`UserRegistrationIntegrationTests` contém oito testes utilizando servidor HTTP real, persistência PostgreSQL e autenticação por sessão.

| Cenário | Verificações |
|---------|--------------|
| Senha ASCII de 12 caracteres | Cadastro 201, hash Argon2id e autenticação |
| Senha ASCII de 128 caracteres | Cadastro 201, hash Argon2id e autenticação |
| 128 ocorrências de é (256 bytes UTF-8) | Cadastro 201, hash Argon2id e autenticação |
| Senha ASCII de 11 caracteres | Cadastro 400 e ausência de novo registro |
| Senha ASCII de 129 caracteres | Cadastro 400 e ausência de novo registro |
| Senha divergente após os primeiros 72 bytes | Login incorreto rejeitado com 401 e login original aceito |
| Senha com espaços e representação Unicode distinta | Somente a entrada original autentica; sem trim ou normalização |
| Conta legada BCrypt | Login incorreto 401, login correto 200 e hash original inalterado |

Os cenários bem-sucedidos de cadastro verificam também que a resposta não expõe senha ou hash, que o comprimento do hash persistido é compatível com a coluna e que o login permite consultar a identidade correta através de `/api/auth/me`.

A validação do comprimento segue a semântica de `String.length()` em Java (unidades de código UTF-16). Os exemplos multibyte utilizam caracteres BMP. Os testes não alegam que o limite seja de 128 grafemas ou 128 bytes.

Os cenários de autenticação utilizam tokens CSRF e sessões correspondentes. A cobertura é complementada pelas classes de autenticação e autorização existentes, preservando as respostas HTTP de segurança.

### 7.10. Matriz de regressão da política de cookies de sessão

`SessionCookieIntegrationTests` contém dois testes de integração com servidor real, porta aleatória e clientes HTTP independentes.

| Teste | Verificações |
|-------|--------------|
| `shouldIssueSessionCookieWithHttpOnlyAndSameSiteLax` | `GET /api/auth/csrf` retorna 200, emite `JSESSIONID` com identificador não vazio, `HttpOnly` e `SameSite=Lax` |
| `shouldPreserveSessionCookiePolicyAfterLoginRotation` | Sessão inicial, login 200, novo identificador diferente do anterior, preservação de `HttpOnly` e `SameSite=Lax`, consulta autenticada 200 e rejeição do identificador anterior com 401 |

A classe inspeciona atributos reais de `Set-Cookie` sem depender da ordem ou capitalização dos atributos do header. A comparação dos identificadores é realizada no próprio cenário, sem necessidade de registrar valores de sessão em logs.

A validação de rejeição de login e logout sem CSRF, de preservação da sessão após logout rejeitado e de invalidação da sessão após logout válido continua coberta pelos cenários existentes de segurança e pela validação operacional independente.

A inspeção do header comprova a emissão da política pelo servidor embarcado; os testes não simulam as regras de envio cross-site de todos os navegadores. A integração manual através do proxy Vite verifica o ambiente de desenvolvimento real, não certifica a configuração de produção.

### 7.11. Matriz de regressão dos papéis efetivos do usuário autenticado

`CurrentUserRolesIntegrationTests` contém seis testes de integração utilizando MockMvc e a configuração de segurança da aplicação.

| Cenário | Verificações |
|---------|--------------|
| Consulta anônima | HTTP 401, sem campos `username` e `roles` de usuário autenticado |
| Conta USER autenticada | HTTP 200, username correspondente e array `["USER"]` |
| Conta ADMIN autenticada | HTTP 200, username correspondente e array `["USER", "ADMIN"]` |
| Autoridades fora de ordem, duplicadas e desconhecidas | HTTP 200 e array `["USER", "ADMIN"]`, em ordem determinística e sem duplicatas |
| Autenticação contendo apenas `ROLE_ADMIN` | HTTP 200 e array `["ADMIN"]`, sem inferir `USER` |
| Autenticação contendo somente autoridades não reconhecidas | HTTP 200 e array `[]`, não nulo |

Os cenários com contas persistidas validam o mapeamento efetivo utilizado no login. A preparação de uma conta administrativa ocorre exclusivamente no banco de testes, antes da autenticação. Os demais cenários de projeção de autoridades utilizam autenticações sintéticas, sem modificar o modelo de contas.

Os testes utilizam o contrato exato dos papéis públicos, que não incluem o prefixo `ROLE_`. A projeção deve representar somente as autoridades reconhecidas realmente presentes no objeto `Authentication`.

Os testes de integração não introduzem a expectativa de atualização automática das autoridades de uma sessão após alteração externa do papel no banco. O campo `roles` descreve a autenticação atual, não uma leitura atualizada da persistência a cada requisição.

A cobertura do contrato é complementada pelos testes existentes de autorização e pela validação operacional da seção 4.11, que confirmou HTTP 403 para USER e HTTP 200 para ADMIN no endpoint administrativo, com sessões independentes e preservação da autenticação após a rejeição de acesso.

## 8. Testes de persistência

O PostgreSQL é utilizado nos testes que dependem de comportamento relacional real.

Mocks não reproduzem integralmente:

- constraints;
- foreign keys;
- transações;
- rollback;
- bloqueios;
- advisory locks;
- consultas SQL nativas;
- ordenação e paginação;
- isolamento entre transações.

### 8.1. Restrições de unicidade

As validações da aplicação são complementadas pelo banco.

Exemplos:

- combinação única de tipo e número por obra;
- número único de página por installment;
- username e e-mail únicos.

### 8.2. Exclusão em cascata

A exclusão de installments utiliza `ON DELETE CASCADE` para os registros das páginas.

A exclusão física dos arquivos é validada separadamente.

Na exclusão de obras:

| Tabela | Restrição | Comportamento |
|--------|-----------|---------------|
| `installment` | `fk_installment_work` | Impede exclusão da obra |
| `library_entry` | `fk_library_entry_work` | Remove entradas associadas |
| `reading_progress` | `fk_reading_progress_work` | Remove progresso associado |
| `work_genre` | Restrição da V9 | Remove gêneros associados |

Installments não são excluídos em cascata quando uma obra é removida.

### 8.3. Rollback

Os testes verificam que alterações não confirmadas são revertidas.

Quando existem arquivos físicos, verificam também `BinaryStorage`.

Na substituição de capas, a referência anterior e seu arquivo devem ser preservados após rollback.

Na remoção de capas, o rollback deve preservar a referência e o arquivo.

Na exclusão de obras, devem permanecer:

- obra;
- referência da capa;
- arquivo físico.

Na moderação, o rollback deve preservar a consistência entre denúncia, visibilidade e auditoria.

### 8.4. Persistência da remoção de capas

`CatalogService.removeCover()` altera os campos:

```text
cover_storage_key
cover_content_type
```

Depois do commit, ambos devem ficar nulos.

Após rollback, os valores anteriores devem ser preservados.

A remoção não exclui a obra.

### 8.5. Integridade referencial da exclusão de obras

A V10 introduziu:

```sql
ALTER TABLE installment
    ADD CONSTRAINT fk_installment_work
    FOREIGN KEY (work_id)
    REFERENCES work(id)
    ON DELETE RESTRICT;

ALTER TABLE library_entry
    ADD CONSTRAINT fk_library_entry_work
    FOREIGN KEY (work_id)
    REFERENCES work(id)
    ON DELETE CASCADE;

ALTER TABLE reading_progress
    ADD CONSTRAINT fk_reading_progress_work
    FOREIGN KEY (work_id)
    REFERENCES work(id)
    ON DELETE CASCADE;
```

Os testes verificam:

- impedimento de exclusão direta com installments;
- remoção de referências de biblioteca;
- remoção de progresso;
- remoção de gêneros.

O teste de gêneros valida o resultado observado, embora a limpeza também possa ocorrer pelo gerenciamento da coleção JPA.

Por isso, esse teste não demonstra isoladamente qual mecanismo executou a exclusão.

### 8.6. Ajustes nos testes de repositório após a V10

Antes da V10, alguns testes persistiam entidades com `workId` aleatório sem criar a obra correspondente.

Isso passou a violar as foreign keys.

As classes afetadas foram:

```text
InstallmentRepositoryTests
PageRepositoryTests
LibraryEntryRepositoryTests
ReadingProgressRepositoryTests
```

Os testes foram ajustados para criar obras válidas.

A preparação utiliza `JdbcTemplate` quando apropriado.

Essa abordagem mantém o foco nos repositories sem depender de todos os serviços de criação.

### 8.7. Persistência da descoberta pública

As consultas são executadas pelo `InstallmentRepository`.

Os testes verificam:

- status `PUBLISHED`;
- visibilidade `PUBLIC`;
- deduplicação;
- paginação;
- contagem;
- filtros;
- ordenação.

A contagem utiliza:

```sql
COUNT(DISTINCT i.work_id)
```

A ordenação utiliza:

```sql
ORDER BY MAX(i.updated_at) DESC, i.work_id ASC
```

A busca textual utiliza:

```sql
w.title ILIKE :titlePattern ESCAPE '!'
```

Os testes verificam o comportamento real dessas expressões no PostgreSQL.

A associação de gênero é consultada por `EXISTS`.

A visibilidade também precisa participar dos filtros de seleção e contagem.

### 8.8. Persistência da moderação

As migrations V11–V18 introduziram estruturas e constraints relacionadas a:

- denúncias;
- papéis de contas;
- auditoria;
- decisões;
- resolução;
- visibilidade;
- restrição;
- restauração.

Classes de testes relacionadas:

```text
ModerationReportRepositoryTests
ModerationAuditEntryRepositoryTests
UserAccountRepositoryTests
WorkVisibilityRepositoryTests
```

Os testes verificam os comportamentos de persistência associados a cada domínio.

As regras das entidades e as restrições do PostgreSQL são complementares.

### 8.9. Auditoria administrativa

O histórico utiliza os eventos:

```text
REVIEW_STARTED
REPORT_RESOLVED
WORK_RESTORED
```

Os testes verificam a persistência das entradas e sua associação às operações administrativas.

Uma restauração não deve modificar retroativamente a decisão original.

O histórico deve distinguir a resolução da denúncia da alteração posterior da visibilidade.

### 8.10. Visibilidade persistida

A entidade `Work` possui os estados:

```text
PUBLIC
RESTRICTED
```

Os testes verificam as transições e sua persistência.

A alteração da visibilidade não modifica diretamente os registros de installments ou páginas.

Uma obra restrita pode continuar possuindo conteúdo `PUBLISHED`.

A descoberta pública utiliza a visibilidade persistida para determinar a disponibilidade.

### 8.11. Referências de arquivos para reconciliação

`WorkRepositoryTests.shouldFindReferencedCoverStorageKeysIncludingRestrictedWorks()` verifica que as referências de capas existentes são retornadas independentemente da visibilidade, sem incluir valores nulos.

`PageRepositoryTests.shouldFindReferencedPageStorageKeys()` verifica a recuperação de referências de páginas persistidas, inclusive em draft.

As consultas são utilizadas por:

```text
CatalogService.findReferencedCoverStorageKeys()
PublicationService.findReferencedPageStorageKeys()
```

Os testes não pressupõem que o conjunto de referências contenha apenas registros criados pelo cenário, pois outros testes podem ter confirmado transações no mesmo banco.

A reconciliação não exige novas migrations.

A estrutura existente, até a V18, fornece as referências necessárias.

A correção das respostas de segurança também mantém inalterado o schema relacional.

### 8.12. Persistência das credenciais

A coluna `user_account.password_hash`, definida desde a migration V2 como `VARCHAR(255) NOT NULL`, continua suficiente para a configuração atual de Argon2id.

Os testes verificam hashes persistidos com o prefixo `{argon2}` e verificam a correspondência com a senha original. A inspeção operacional confirmou hashes de 105 caracteres, com os parâmetros configurados, e a preservação do papel `USER`.

O teste de compatibilidade prepara uma conta com hash `{bcrypt}`, autentica o usuário e confirma que o hash original permanece inalterado. Os testes de validação de entradas inválidas confirmam que nenhuma conta correspondente é criada.

A alteração não requer novas migrations, e as 18 migrations históricas permanecem preservadas.

## 9. Testes de armazenamento binário

Arquivos de páginas e capas são armazenados fora do PostgreSQL.

Por isso, os testes não verificam apenas os registros do banco.

Quando necessário, verificam a existência, leitura ou remoção dos arquivos físicos.

### 9.1. Upload

Os testes verificam armazenamento de arquivos e persistência dos metadados.

Endpoints multipart são testados em integração com HTTP.

Os uploads também são exercitados em cenários de rollback e coordenação com a reconciliação.

### 9.2. Leitura

Os testes verificam a recuperação do conteúdo binário.

Também validam:

- preservação do `Content-Type`;
- autorização do proprietário;
- indisponibilidade pública de conteúdo em `DRAFT`;
- indisponibilidade pública de conteúdo de obras `RESTRICTED`.

### 9.3. Exclusão

Os testes verificam a remoção de registros e arquivos.

Na substituição de capas:

- a capa anterior é removida após commit;
- a nova capa é removida após rollback.

Na remoção de capas:

- a referência é removida no PostgreSQL;
- o arquivo é excluído após commit;
- rollback preserva referência e arquivo.

Na exclusão de obras:

- o registro é removido;
- a referência da capa é capturada;
- o arquivo é excluído após commit;
- rollback preserva os dados.

A restrição administrativa não utiliza exclusão física.

### 9.4. Segurança dos caminhos

A implementação de filesystem verifica a resolução dos caminhos em relação à raiz configurada.

Os testes incluem proteção contra operações fora dessa raiz.

As chaves devem respeitar os namespaces e o formato canônico definidos pelo armazenamento.

### 9.5. Arquivos de obras restritas

Arquivos de obras `RESTRICTED` continuam associados a registros existentes.

Eles não são automaticamente órfãos.

A indisponibilidade pública é uma regra de autorização e visibilidade, não uma indicação de que o arquivo pode ser excluído.

Essa distinção é verificada pelos testes de repositório e por:

```text
OrphanFileReconciliationIntegrationTests.shouldPreserveFilesBelongingToRestrictedWork()
```

### 9.6. Inventário e segurança do filesystem

`LocalBinaryStorageTests` possui 26 testes.

A implementação reconhece chaves no formato:

```text
covers/<UUID>/<UUID>
installments/<UUID>/<UUID>
```

Os UUIDs devem possuir representação canônica em minúsculas.

Os cenários incluem:

- inventário ordenado de arquivos regulares gerenciados;
- inventário vazio quando a raiz não existe;
- arquivos fora da estrutura gerenciada ignorados;
- UUIDs não canônicos ignorados durante inventário;
- links simbólicos ignorados durante inventário;
- links simbólicos rejeitados nos acessos diretos;
- rejeição de raiz simbólica;
- rejeição de raiz que seja arquivo regular;
- rejeição de caminhos absolutos;
- rejeição de namespaces inválidos;
- rejeição de chaves não canônicas;
- rejeição de diretórios como arquivos de leitura ou exclusão;
- rejeição de diretórios de proprietário substituídos por arquivos regulares;
- exclusão repetida ou de arquivo inexistente sem erro.

Os testes utilizam diretórios isolados e verificam efeitos reais.

Eles não demonstram proteção absoluta contra alterações externas concorrentes entre validação e acesso ao filesystem (TOCTOU).

A raiz e seus ancestrais devem permanecer sob controle confiável.

## 10. Testes de consistência transacional

O PostgreSQL e o filesystem não compartilham uma transação distribuída.

O Metopa utiliza estratégias complementares de compensação, limpeza e reconciliação.

### 10.1. Exclusão de páginas após commit

`deletePage()` registra a limpeza física para depois do commit.

O callback utiliza `TransactionSynchronization.afterCommit()`.

| Resultado | Registro PostgreSQL | Arquivo físico |
|-----------|---------------------|----------------|
| Commit | Removido | Removido após commit |
| Rollback | Preservado | Preservado |

Os testes verificam que o arquivo não é removido antes da confirmação da exclusão.

### 10.2. Exclusão de installments após commit

`deleteInstallment()` utiliza limpeza física pós-commit.

Os registros das páginas são removidos por `ON DELETE CASCADE`.

| Resultado | Installment e páginas | Arquivos físicos |
|-----------|-----------------------|------------------|
| Commit | Removidos | Removidos após commit |
| Rollback | Preservados | Preservados |

### 10.3. Compensação de upload de páginas após rollback

`createPage()` armazena o arquivo antes da confirmação da transação.

A implementação utiliza `afterCompletion()` para remover o arquivo quando ocorre `STATUS_ROLLED_BACK`.

| Resultado | Registro PostgreSQL | Arquivo físico |
|-----------|---------------------|----------------|
| Commit | Persistido | Preservado |
| Rollback | Não persistido | Removido |

### 10.4. Teste de regressão do upload de páginas

O cenário é implementado em:

```text
PageUploadIntegrationTests.shouldRemoveUploadedPageFileWhenTransactionRollsBack()
```

Fluxo:

1. iniciar transação;
2. criar página;
3. verificar armazenamento;
4. solicitar rollback;
5. verificar ausência do registro;
6. verificar remoção física.

Durante RED, o teste encontrou:

```text
Expecting value to be false but was true
```

O arquivo permanecia após rollback.

A implementação da compensação corrigiu o comportamento.

### 10.5. Consistência transacional de capas

`CatalogService.setCover()` coordena:

- referência anterior;
- arquivo novo;
- atualização da entidade.

**Commit**

- nova referência persistida;
- arquivo novo preservado;
- capa anterior removida após commit.

**Rollback**

- referência anterior preservada;
- arquivo anterior preservado;
- arquivo novo removido.

| Resultado | Referência PostgreSQL | Capa anterior | Nova capa |
|-----------|-----------------------|---------------|-----------|
| Commit | Nova capa | Removida | Preservada |
| Rollback | Capa anterior | Preservada | Removida |

Essas garantias se referem aos fluxos de transação e callbacks executados normalmente.

### 10.6. Testes de regressão das capas

Os principais cenários estão em `WorkCoverIntegrationTests`.

**Rollback de substituição**

`shouldRemoveNewCoverWhenReplacementRollsBack()` verifica:

1. criação de obra;
2. armazenamento da capa original;
3. tentativa de substituição;
4. criação do arquivo novo;
5. rollback;
6. preservação da referência original;
7. preservação do arquivo original;
8. exclusão do arquivo novo.

Durante RED, dois arquivos permaneciam após rollback.

A implementação de `afterCompletion()` corrigiu a falha.

**Commit de substituição**

`shouldRemovePreviousCoverAfterSuccessfulReplacement()` verifica:

1. capa original confirmada;
2. substituição em nova transação;
3. nova referência no banco;
4. leitura da nova capa;
5. exclusão do arquivo anterior;
6. permanência apenas do novo arquivo.

Os testes verificam efeitos reais no banco e no filesystem.

### 10.7. Consistência da remoção de capas

`CatalogService.removeCover()` utiliza bloqueio pessimista.

Fluxo:

1. bloquear obra;
2. validar propriedade;
3. capturar `storageKey`;
4. limpar referência e `Content-Type`;
5. registrar callback de exclusão após commit.

| Resultado | Referência PostgreSQL | Arquivo original |
|-----------|-----------------------|------------------|
| Commit | Removida | Removido após commit |
| Rollback | Preservada | Preservado |

Quando a obra existe sem capa, a operação é idempotente.

Quando a obra não existe, retorna `404 Not Found`.

#### Testes de integração da remoção

`WorkCoverIntegrationTests` possui cenários para:

- remoção válida;
- rollback;
- idempotência;
- usuário sem propriedade;
- ausência de autenticação;
- ausência de CSRF;
- obra inexistente;
- concorrência com substituição.

O teste de concorrência utiliza transações independentes e sincronização entre threads.

Após as operações, verifica a referência e o arquivo final.

### 10.8. Testes unitários dos callbacks

Os serviços possuem testes unitários relacionados a callbacks.

Esses testes não possuem automaticamente uma transação Spring real.

Quando necessário, utilizam `TransactionSynchronizationManager` para preparar a sincronização.

No `CatalogServiceTests`, o helper `simulateTransactionCompletion()` permite executar os callbacks simulando commit ou rollback.

Os testes incluem:

```text
shouldSetCoverForWorkOwner
shouldDeleteNewCoverAfterTransactionRollback
shouldDeletePreviousCoverAfterTransactionCommit
shouldRejectCoverFromUserWhoDoesNotOwnWork
shouldDeleteCoverFileAfterRemovalCommit
shouldPreserveCoverFileAfterRemovalRollback
```

Esses testes verificam as interações e a execução dos callbacks.

Não demonstram a reversão real de entidades JPA.

A persistência efetiva é verificada pelos testes de integração.

### 10.9. Consistência da exclusão de obras

`CatalogService.deleteWork()` utiliza bloqueio pessimista.

A exclusão exige ausência de installments.

Fluxo:

1. bloquear a obra;
2. validar propriedade;
3. verificar installments;
4. capturar referência da capa;
5. remover a obra;
6. agendar exclusão da capa após commit.

| Resultado | Registro da obra | Referência da capa | Arquivo |
|-----------|------------------|--------------------|---------|
| Commit | Removido | Removida | Removido após commit |
| Rollback | Preservado | Preservada | Preservado |
| Obra com installments | Preservado | Preservada | Preservado |

Quando a obra não possui capa, nenhuma limpeza física é necessária.

#### Testes de integração da exclusão

`WorkDeletionIntegrationTests` contém 15 cenários:

1. `shouldDeleteEmptyWorkForOwner()`: exclusão válida.
2. `shouldRejectDeletingWorkWithDraftInstallment()`: rejeição com `DRAFT`.
3. `shouldRejectDeletingWorkWithPublishedInstallment()`: rejeição com `PUBLISHED`.
4. `shouldDeleteWorkCoverAfterSuccessfulWorkDeletion()`: limpeza após commit.
5. `shouldPreserveWorkAndCoverWhenDeletionRollsBack()`: preservação após rollback.
6. `shouldRejectWorkDeletionFromNonOwner()`: propriedade.
7. `shouldRejectUnauthenticatedWorkDeletion()`: autenticação.
8. `shouldRejectWorkDeletionWithoutCsrf()`: CSRF.
9. `shouldReturnNotFoundWhenDeletingNonexistentWork()`: recurso inexistente.
10. `shouldRejectInstallmentCreationWhenWorkDeletionCommitsFirst()`: concorrência.
11. `shouldRejectWorkDeletionWhenInstallmentCreationCommitsFirst()`: concorrência.
12. `shouldRemoveLibraryEntriesWhenDeletingWork()`: biblioteca.
13. `shouldRemoveReadingProgressWhenDeletingWork()`: progresso.
14. `shouldPreventDeletingWorkWithInstallmentsAtDatabaseLevel()`: foreign key.
15. `shouldRemoveWorkGenresWhenDeletingWork()`: gêneros.

Os testes utilizam PostgreSQL real.

As operações concorrentes são executadas em transações independentes.

### 10.10. Consistência transacional da moderação

A resolução de denúncias pode modificar dados em dois módulos.

Exemplo:

```text
ModerationService
    |
    +----> ModerationReport
    |      altera status e decisão
    |
    +----> CatalogService
    |      restringe Work
    |
    +----> ModerationAuditEntry
           registra auditoria
```

As alterações utilizam a mesma transação PostgreSQL.

**Commit**

- denúncia resolvida;
- decisão persistida;
- visibilidade atualizada;
- auditoria registrada.

**Rollback**

- estado anterior preservado;
- decisão não confirmada;
- visibilidade anterior preservada;
- auditoria não confirmada.

Os testes verificam que falhas na alteração da visibilidade não deixam uma denúncia resolvida parcialmente.

Classe relacionada:

```text
ModerationResolveTransactionIntegrationTests
```

### 10.11. Restauração administrativa

A restauração exige:

- denúncia `RESOLVED`;
- decisão `WORK_RESTRICTED`;
- obra `RESTRICTED`.

A operação restaura a visibilidade e registra `WORK_RESTORED`.

A decisão original permanece preservada.

| Resultado | Visibilidade | Decisão original | Nova auditoria |
|-----------|--------------|------------------|----------------|
| Commit válido | `PUBLIC` | Preservada | Persistida |
| Rollback | `RESTRICTED` | Preservada | Não confirmada |
| Restauração duplicada | `PUBLIC` | Preservada | Não duplicada |

Os testes de integração verificam a persistência e o comportamento HTTP.

### 10.12. Limitações da cobertura transacional

Os testes atuais validam transações normais e rollbacks controlados.

Não demonstram garantia de limpeza em todas as situações.

Limitações conhecidas:

- encerramento abrupto da JVM;
- falhas durante exclusão física;
- interrupção antes do registro de compensação;
- resultados transacionais incertos;
- ausência de fila persistente;
- ausência de limpeza agendada;
- ausência de retentativas automáticas.

A reconciliação atual é manual.

Uma falha em `afterCommit()` pode deixar um arquivo presente após a alteração relacional confirmada.

Os callbacks não oferecem atomicidade distribuída entre PostgreSQL e filesystem.

A moderação não modifica arquivos físicos ao restringir ou restaurar obras.

Sua consistência transacional é predominantemente relacional.

### 10.13. Reconciliação de arquivos órfãos

A reconciliação compara o inventário de chaves gerenciadas com o conjunto de referências persistidas de capas e páginas.

`OrphanFileReconciliationServiceTests` verifica oito cenários:

1. identificação apenas de arquivos sem referência, sem exclusão no inventário de candidatos;
2. ausência de candidatos quando todos os arquivos são referenciados;
3. todos os arquivos como candidatos quando não existem referências;
4. inventário vazio;
5. falha na consulta de capas sem excluir arquivos;
6. falha na consulta de páginas sem excluir arquivos;
7. falha no inventário sem excluir arquivos;
8. recuperação em nova execução após falha de exclusão parcial.

O último cenário simula a remoção do primeiro arquivo e a falha no segundo.

A execução é interrompida, a transação é revertida e o terceiro arquivo não é processado.

Na nova execução, o inventário é recalculado e os arquivos restantes são processados.

O rollback não restaura o primeiro arquivo já excluído.

`OrphanFileReconciliationIntegrationTests` verifica oito cenários com PostgreSQL e filesystem reais:

| Cenário | Comportamento verificado |
|---------|--------------------------|
| `shouldIdentifyOrphanFileWithoutDeletingStoredContent` | Identifica candidato sem excluir o conteúdo |
| `shouldTemporarilyIdentifyUncommittedCoverAsCandidate` | Admite falso positivo temporário no `dry-run` durante upload aberto |
| `shouldBlockCoverUploadWhileReconciliationHoldsExclusiveLock` | Impede gravação de nova capa enquanto a reconciliação mantém o lock |
| `shouldBlockPageUploadWhileReconciliationHoldsExclusiveLock` | Impede gravação de nova página enquanto a reconciliação mantém o lock |
| `shouldDeleteOnlyOrphanFilesAndPreserveReferencedContent` | Remove apenas órfãos, preserva referências e valida idempotência |
| `shouldPreserveConcurrentCoverUploadDuringReconciliation` | Aguarda upload e preserva referência confirmada |
| `shouldPreserveFilesBelongingToRestrictedWork` | Preserva arquivos referenciados de obra restrita |
| `shouldRejectReconciliationInsideExistingTransaction` | Rejeita execução destrutiva dentro de transação preexistente |

O modo `delete` abre uma transação com isolamento `READ_COMMITTED`, adquire o advisory lock exclusivo e recalcula os candidatos.

Não reutiliza a lista produzida por uma simulação anterior.

A contagem `Processed` indica chaves processadas com sucesso, não necessariamente arquivos fisicamente removidos, pois a ausência de um arquivo durante a exclusão é tratada de forma idempotente.

## 11. Testes de concorrência

O Metopa utiliza bloqueios pessimistas para coordenar operações sobre o mesmo installment, obra ou denúncia.

Também utiliza PostgreSQL advisory locks transacionais para coordenar uploads e reconciliação de arquivos órfãos.

A implementação de bloqueios sobre entidades utiliza `PESSIMISTIC_WRITE`.

Os testes exercitam transações independentes.

### 11.1. Reordenação concorrente com publicação

Uma transação reordena páginas enquanto outra tenta publicar o installment.

O bloqueio coordena as operações.

O teste verifica a preservação da ordem e do estado final.

### 11.2. Exclusão concorrente com publicação

Se a publicação confirma primeiro, a exclusão encontra o installment `PUBLISHED` e é rejeitada.

O conteúdo permanece preservado.

### 11.3. Substituições concorrentes de capas

`CatalogService.setCover()` utiliza:

```text
WorkRepository.findByIdForUpdate()
```

O teste relevante é:

```text
shouldWaitForWorkLockBeforeStoringReplacementCover()
```

O cenário utiliza transações independentes.

Uma transação mantém a obra bloqueada enquanto outra tenta substituir a capa.

O teste utiliza `WatchService` para observar a criação de arquivos.

A nova capa não deve ser armazenada antes da liberação do bloqueio.

### 11.4. Concorrência entre metadados e capa

O teste:

```text
shouldPreserveCoverWhenMetadataUpdateCommitsConcurrently()
```

verifica que atualização de metadados e substituição de capa utilizam coordenação sobre a mesma entidade.

O estado final precisa preservar:

- título atualizado;
- referência da nova capa;
- `Content-Type`;
- conteúdo binário;
- ausência de arquivos antigos indevidos.

O objetivo é evitar *lost updates*.

### 11.5. Concorrência entre remoção e substituição de capas

O teste:

```text
shouldPreserveReplacementWhenCoverRemovalCommitsConcurrently()
```

verifica:

1. remoção iniciada em transação aberta;
2. bloqueio da obra;
3. tentativa concorrente de substituição;
4. espera pela liberação;
5. commit da remoção;
6. persistência da nova capa.

O estado final deve preservar apenas a nova capa.

O teste utiliza transações independentes, `CountDownLatch`, `Future` e verificações no PostgreSQL e filesystem.

### 11.6. Concorrência entre exclusão de obras e criação de installments

A exclusão e a criação de installments compartilham o bloqueio da obra.

**Exclusão confirma primeiro**

O teste `shouldRejectInstallmentCreationWhenWorkDeletionCommitsFirst()` verifica que nenhum installment órfão é persistido.

**Criação confirma primeiro**

O teste `shouldRejectWorkDeletionWhenInstallmentCreationCommitsFirst()` verifica que a exclusão encontra o installment e é rejeitada.

A foreign key `fk_installment_work` fornece proteção adicional.

### 11.7. Concorrência no início da análise de denúncias

O módulo `moderation` utiliza bloqueio pessimista durante as transições administrativas.

Classe:

```text
ModerationStartReviewConcurrencyIntegrationTests
```

Uma denúncia inicialmente `OPEN` pode receber tentativas concorrentes de início de análise.

O teste verifica que a coordenação impede a confirmação válida de duas transições baseadas no mesmo estado anterior.

Após a primeira transação confirmar `UNDER_REVIEW`, a segunda precisa observar o estado atualizado.

A operação incompatível é rejeitada.

A auditoria não deve registrar uma transição adicional indevida.

### 11.8. Concorrência na resolução e restauração

As operações de resolução utilizam bloqueio da denúncia.

Quando a decisão altera a visibilidade, o catálogo também bloqueia a obra.

A restauração valida o estado da denúncia e a visibilidade atual.

Os testes de integração verificam a preservação da consistência diante de operações rejeitadas ou incompatíveis.

Uma restauração duplicada é rejeitada e não deve produzir auditoria adicional.

### 11.9. Por que utilizar PostgreSQL real?

Mocks verificam interações, mas não reproduzem integralmente:

- aquisição de bloqueios;
- espera entre transações;
- isolamento;
- visibilidade após commit;
- comportamento das foreign keys;
- restrições de unicidade;
- persistência concorrente;
- semântica de `ILIKE`;
- agrupamento e paginação;
- advisory locks.

Os testes unitários verificam a utilização dos métodos de repository.

Os testes de integração verificam o comportamento transacional efetivo.

### 11.10. Limites dos testes

Os cenários exercitam situações específicas.

Não representam prova exaustiva de ausência de problemas concorrentes.

Testes com:

```text
CountDownLatch
Future
WatchService
```

e janelas temporais precisam ser interpretados considerando diferenças de escalonamento e desempenho.

As verificações do estado final complementam as observações temporais.

Novos testes devem ser adicionados quando surgirem riscos concretos.

### 11.11. Advisory locks e reconciliação

`StorageOperationGuardIntegrationTests` possui três cenários com transações reais:

- `shouldWaitForActiveUploadBeforeAcquiringReconciliationLock()`;
- `shouldBlockUploadWhileReconciliationHoldsExclusiveLock()`;
- `shouldAllowConcurrentUploadsToHoldSharedLocks()`.

Uploads adquirem:

```sql
SELECT pg_advisory_xact_lock_shared(...);
```

antes da criação física do arquivo.

A reconciliação destrutiva adquire:

```sql
SELECT pg_advisory_xact_lock(...);
```

para a mesma chave de coordenação.

A chave utiliza:

```text
LOCK_NAMESPACE = 0x4D45544F
STORAGE_LOCK_ID = 1
```

O PostgreSQL libera os locks transacionais ao concluir a transação.

Os métodos do guard exigem uma transação existente através de `Propagation.MANDATORY`.

Os testes de integração da reconciliação exercitam também:

- espera por upload ainda não confirmado;
- proteção contra criação física de novas capas;
- proteção contra criação física de novas páginas;
- preservação de referências confirmadas.

O isolamento `READ_COMMITTED` permite consultar as referências confirmadas após adquirir o lock.

A coordenação depende de operações que utilizam o mesmo banco PostgreSQL e respeitam o protocolo de locking.

As verificações temporais e os latches devem ser interpretados considerando o escalonamento das threads.

Os testes não demonstram proteção contra escritores externos que não respeitam o protocolo, perda de conexão durante a operação ou todas as condições possíveis de corrida.

## 12. Isolamento dos testes

Os testes devem evitar dependência de dados deixados por execuções anteriores.

Cada cenário precisa preparar suas condições iniciais.

Arquivos utilizados em testes devem permanecer separados dos arquivos normais da aplicação.

Os testes de integração de capas utilizam:

```properties
metopa.storage.root=target/test-work-cover-storage
```

Os testes de descoberta pública utilizam:

```properties
metopa.storage.root=target/test-work-discovery-storage
```

Os testes de reconciliação utilizam:

```properties
metopa.storage.root=target/test-orphan-reconciliation-storage
```

As verificações devem considerar PostgreSQL e filesystem.

A migration V10 exige referências válidas de obras nos registros dependentes.

As migrations de moderação acrescentam outras regras de integridade que também precisam ser respeitadas.

### 12.1. Isolamento da descoberta pública

`PublishedWorkDiscoveryIntegrationTests` cria os usuários, obras, installments e páginas necessários.

Para os filtros por título, utiliza termos exclusivos, normalmente associados a UUIDs.

Isso permite validar contagens sem exigir banco completamente vazio.

Nos testes de paginação, timestamps são ajustados explicitamente para estabelecer uma ordem conhecida.

Os testes de listagem geral também consideram a quantidade anterior de obras publicadas.

A recriação de `metopa_test` pelo script elimina dados residuais de execuções anteriores.

Dentro de uma mesma execução, testes de integração podem confirmar transações.

Por isso, os cenários continuam preparando dados próprios e não pressupõem um banco vazio antes de cada método.

### 12.2. Isolamento da moderação

Os testes de moderação devem preparar suas próprias denúncias e obras.

Quando um teste exige estado `UNDER_REVIEW`, a transição necessária deve ser preparada explicitamente.

Quando exige uma obra `RESTRICTED`, o cenário deve estabelecer esse estado antes da verificação.

Testes de autenticação administrativa precisam preparar contas e papéis de acesso compatíveis.

As verificações de auditoria devem considerar apenas os registros relacionados ao cenário.

Testes de restauração não devem depender de restrições criadas em execuções anteriores.

### 12.3. Banco e filesystem de testes

| Recurso | Desenvolvimento local | Testes locais | CI |
|---------|----------------------|---------------|----|
| Banco | `metopa` | `metopa_test` | `metopa_ci` |
| Storage padrão | `storage/` | `target/test-storage/` | `target/test-storage/` |
| Ciclo de vida | Persistente | Recriado pelo script antes da execução | Temporário por job |

Os bancos locais compartilham a mesma instância PostgreSQL e podem utilizar o mesmo usuário do container.

A separação é lógica e não constitui isolamento de permissões ou de infraestrutura.

A configuração exclusiva dos testes encontra-se em `src/test/resources/config/application.properties`:

```properties
spring.docker.compose.enabled=false

spring.datasource.url=jdbc:postgresql://localhost:5432/metopa_test

spring.datasource.hikari.maximum-pool-size=2
spring.datasource.hikari.minimum-idle=0

metopa.storage.root=target/test-storage
```

Durante a correção `fix/session-cookie-samesite`, esse arquivo foi movido da raiz dos recursos de teste para o subdiretório `config/`, sem alteração de conteúdo. A colocação anterior permitia que o arquivo de teste com o mesmo nome na raiz do classpath sombreasse o arquivo principal.

A organização atual permite carregar a configuração principal de `src/main/resources/application.properties`, incluindo a política SameSite, e aplicar as propriedades específicas de teste de `classpath:/config/application.properties` com precedência sobre as chaves correspondentes.

Não é necessário duplicar `server.servlet.session.cookie.same-site` no arquivo exclusivo de teste. A CI continua fornecendo a URL de `metopa_ci` e as credenciais por variáveis de ambiente, que prevalecem sobre os valores dos arquivos de configuração padrão.

As credenciais são fornecidas pelo ambiente, sem armazenamento no código-fonte.

As classes de integração podem sobrescrever a raiz padrão.

A reconciliação utiliza `target/test-orphan-reconciliation-storage`, com limpeza do diretório antes de cada cenário da classe correspondente.

Os dados relacionais confirmados por esses cenários podem permanecer até a próxima recriação do banco.

O script `scripts/test-backend.sh` recria somente `metopa_test`, sem remover `metopa` ou o volume Docker.

Ele não deve ser executado simultaneamente com outra instância do script nem com consumidores do banco de testes.

A recriação pode falhar se houver conexões ativas.

Não é utilizado `dropdb --force`.

A primeira execução de uma classe que inicializa a persistência sobre o banco recriado deve aplicar as migrations V1–V18.

A fase `clean` remove os diretórios de storage sob `target/`.

Diretórios temporários fora de `target/` possuem ciclo de vida próprio.

### 12.4. Execução direta pelo Maven ou IDE

O script é a opção recomendada para a suíte completa e para classes de integração.

Quando for necessário selecionar um método específico pelo Maven, utilize explicitamente o datasource de testes.

Exemplo para Bash, a partir da raiz do projeto, com PostgreSQL ativo e `metopa_test` já criado:

```bash
(
    set -e

    DB_USER=$(docker compose exec -T postgres sh -ec 'printf "%s" "$POSTGRES_USER"')
    DB_PASSWORD=$(docker compose exec -T postgres sh -ec 'printf "%s" "$POSTGRES_PASSWORD"')

    test -n "$DB_USER"
    test -n "$DB_PASSWORD"

    export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/metopa_test
    export SPRING_DATASOURCE_USERNAME="$DB_USER"
    export SPRING_DATASOURCE_PASSWORD="$DB_PASSWORD"
    export SPRING_DOCKER_COMPOSE_ENABLED=false

    ./mvnw '-Dtest=WorkCoverIntegrationTests#shouldRemoveNewCoverWhenReplacementRollsBack' test
)
```

Esse comando não recria o banco.

Utilize apenas dados descartáveis e considere a existência de registros deixados por testes anteriores.

O subshell limita as variáveis exportadas ao processo de execução.

Não imprima as credenciais nem as inclua em arquivos versionados.

Na IDE, configure as mesmas variáveis para a execução de testes dependentes de PostgreSQL.

Não aponte a configuração de testes para `metopa`.

Testes puramente unitários podem ser executados sem datasource.

O GitHub Actions configura seu próprio banco `metopa_ci` por variáveis de ambiente e não executa o script local.

### 12.5. Isolamento dos testes HTTP reais

`SecurityErrorResponseIntegrationTests`, `UserRegistrationIntegrationTests` e `SessionCookieIntegrationTests` utilizam servidor HTTP real em porta aleatória.

`CurrentUserRolesIntegrationTests` utiliza MockMvc com o contexto de integração da aplicação. Seus cenários incluem contas persistidas e autenticações sintéticas para validar a representação das autoridades. A validação de conexão HTTP real para a extensão dos papéis foi executada separadamente com o JAR e clientes isolados (seção 4.11).

Isso evita depender de um servidor de desenvolvimento previamente iniciado em `localhost:8080`.

Os cenários devem preparar:

- usuários de teste;
- credenciais válidas ou inválidas conforme o comportamento verificado;
- cookies de sessão;
- tokens CSRF;
- estado inicial de autenticação.

Uma sessão estabelecida por um cenário não deve ser utilizada implicitamente por outro.

Quando a verificação depende da continuidade da sessão, os cookies precisam ser preservados dentro do próprio cenário.

Para validar rotação ou invalidação de um identificador, preserve o valor anterior apenas na memória do teste e utilize um cliente independente para verificar que ele não permite acessar o usuário autenticado. Não exponha tokens CSRF, senhas, hashes completos ou identificadores de sessão nos logs e nas evidências de validação.

Uma validação manual do JAR deve utilizar:

- banco de testes;
- storage temporário;
- endereço local;
- porta disponível;
- credenciais de teste.

Os testes com servidor HTTP embarcado não exigem que o desenvolvedor inicie manualmente outra instância da aplicação.

### Recomendações

- evitar dependência da ordem de execução;
- não reutilizar identificadores de outro teste;
- preparar explicitamente os dados;
- respeitar foreign keys;
- utilizar armazenamento de teste;
- verificar estado final persistido;
- limpar recursos quando apropriado;
- evitar sleeps arbitrários;
- utilizar sincronização controlada;
- utilizar timeouts;
- liberar bloqueios;
- encerrar executores em `finally`;
- utilizar marcadores exclusivos;
- não pressupor banco vazio;
- evitar ordenação baseada em timestamps muito próximos;
- criar denúncias independentes;
- preparar explicitamente os papéis de acesso;
- verificar o histórico de auditoria;
- preservar dados utilizados por outros cenários;
- isolar sessões HTTP;
- obter tokens CSRF conforme o estado da sessão;
- não depender de servidores externos iniciados manualmente;
- não executar o script destrutivo de testes sobre bancos de desenvolvimento.

## 13. Diagnóstico de falhas

Quando um teste falhar, a investigação deve começar pelo comportamento esperado.

### 13.1. Falhas de validação

Verificar:

- dados de entrada;
- normalização;
- comandos;
- regras de domínio;
- enums;
- transições;
- respostas HTTP.

### 13.2. Falhas de persistência

Verificar:

- PostgreSQL;
- datasource;
- Flyway;
- constraints;
- fronteiras transacionais;
- estado persistido;
- integridade referencial;
- SQL nativo;
- consultas de conteúdo e contagem.

Após a V10, verificar se o `workId` utilizado existe.

Após as migrations V11–V18, verificar também as constraints de moderação, papéis e visibilidade.

### 13.3. Falhas de autenticação e autorização

Verificar:

- sessão autenticada;
- cookies;
- credenciais;
- papel do usuário;
- autoridades carregadas;
- `ROLE_ADMIN`;
- propriedade da obra;
- token CSRF;
- nome do header CSRF;
- associação do token à sessão;
- código HTTP esperado;
- conteúdo da resposta de erro.

Um usuário autenticado com papel regular não deve receber autorização administrativa.

Uma requisição rejeitada por CSRF pode não alcançar a validação de credenciais.

Uma resposta `403` não deve ser automaticamente interpretada como ausência de autenticação.

Quando necessário, confirme o estado da sessão através de:

```http
GET /api/auth/me
```

### 13.4. Falhas de armazenamento

Verificar:

- diretório configurado;
- criação do arquivo;
- `storageKey`;
- leitura;
- exclusão;
- callbacks;
- resultado da transação;
- referências persistidas.

Na remoção de capas, confirmar o momento da exclusão física.

Na exclusão de obras, confirmar que a limpeza ocorreu após commit.

### 13.5. Falhas de concorrência

Verificar:

- bloqueio pessimista;
- advisory locks;
- transações independentes;
- ordem dos eventos;
- commit e rollback;
- estado final;
- restrições PostgreSQL;
- referências desatualizadas;
- arquivos órfãos;
- auditorias duplicadas;
- transições inválidas.

Na moderação, verificar o estado da denúncia antes e depois da tentativa concorrente.

### 13.6. Falhas de tratamento HTTP

Verificar:

- rota;
- método;
- controller;
- parâmetros;
- exceção;
- `@RestControllerAdvice`;
- handlers locais;
- `ProblemDetail`;
- cadeia de filtros do Spring Security;
- `AuthenticationEntryPoint`;
- `AuthenticationFailureHandler`;
- `AccessDeniedHandler`;
- status HTTP;
- tipo de conteúdo;
- corpo da resposta.

Na exclusão de obras, `WorkHasInstallmentsException` é tratado por `CatalogExceptionHandler`, retornando `409 Conflict`.

Na moderação, transições inválidas recebem tratamento HTTP de conflito.

Falhas processadas antes de alcançar os controllers podem exigir tratamento na configuração do Spring Security.

#### Respostas de segurança inconsistentes

Se uma requisição sem CSRF retornar `401` quando deveria retornar `403`, verificar:

- rejeição inicial pelo `CsrfFilter`;
- handler responsável pela resposta;
- utilização de `sendError()`;
- processamento interno de erro;
- eventual encaminhamento para `/error`;
- resposta HTTP final observada pelo cliente.

O defeito identificado durante a integração com o frontend envolvia exatamente esse fluxo.

O tratamento explícito de acesso negado escreve a resposta diretamente e preserva o código `403`.

Não se deve corrigir essa situação desabilitando CSRF ou tornando `/error` público.

Quando necessário, reproduza o comportamento com servidor HTTP real e logging de segurança:

```text
--logging.level.org.springframework.security=DEBUG
```

O logging detalhado deve ser utilizado de forma controlada durante o diagnóstico.

### 13.7. Falhas na descoberta pública

Verificar:

- installments publicados;
- obras apenas com drafts;
- visibilidade `PUBLIC`;
- visibilidade `RESTRICTED`;
- agrupamento por `work_id`;
- filtros antes da paginação;
- consulta de contagem;
- obras distintas;
- UUIDs;
- gêneros;
- normalização do título;
- escape de `%`, `_` e `!`;
- ordenação por `MAX(updated_at)`;
- desempate por UUID;
- metadados da resposta.

Para falhas relacionadas à moderação, verificar se a visibilidade foi efetivamente persistida antes da consulta pública.

### 13.8. Falhas de moderação

Quando um teste de moderação falhar, verificar:

- existência da denúncia;
- estado inicial;
- decisão anterior;
- justificativa;
- identificação do administrador;
- papel `ADMIN`;
- auditoria;
- bloqueio pessimista;
- transação;
- visibilidade atual da obra.

#### Falha no início de análise

Confirmar que a denúncia estava `OPEN`.

Uma denúncia `UNDER_REVIEW` não pode iniciar novamente a mesma análise.

#### Falha na resolução

Confirmar que a denúncia estava `UNDER_REVIEW`.

Verificar a decisão informada e a visibilidade da obra.

#### Falha na restauração

Confirmar:

- denúncia `RESOLVED`;
- decisão `WORK_RESTRICTED`;
- obra `RESTRICTED`;
- ausência de restauração anterior incompatível.

#### Falha de auditoria

Verificar se a ação esperada foi persistida somente após uma operação válida.

Uma operação rejeitada não deve criar auditoria indevida.

### 13.9. Falhas na integração contínua

Quando um Pull Request falhar na CI, verificar:

- compilação;
- testes;
- empacotamento;
- inicialização do PostgreSQL;
- datasource;
- migrations;
- diferenças entre ambientes;
- dados residuais;
- arquivos de teste;
- concorrência;
- dependências;
- configuração do Maven;
- inicialização do servidor HTTP embarcado.

O log do GitHub Actions deve indicar a etapa afetada.

Quando necessário, execute a classe individualmente antes da suíte completa.

### 13.10. Falhas na reconciliação e no ambiente de testes

Na investigação de uma falha da reconciliação, verificar:

- correspondência entre banco de dados e raiz de armazenamento;
- formato canônico das chaves;
- arquivos não gerenciados;
- referências de capas e páginas, independentemente de publicação ou visibilidade;
- aquisição do advisory lock antes do armazenamento e da reconciliação destrutiva;
- isolamento `READ_COMMITTED`;
- ausência de transação preexistente no modo `delete`;
- falhas de inventário ou consulta antes de excluir arquivos;
- interrupção do processamento após falha de exclusão;
- recálculo em nova execução.

Não execute o modo `delete` sobre arquivos reais para investigar uma falha de testes.

Na primeira regressão da reconciliação, quatro `NullPointerException` decorreram de `StorageOperationGuard` ausente nos mocks de `CatalogServiceTests` e `PublicationServiceTests`.

O teste de leitura falhou com:

```text
Failed to replace DataSource with an embedded database for tests
```

A correção utilizou:

```java
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
```

em `ReadingProgressRepositoryTests`.

A validação direcionada e a regressão completa foram aprovadas depois das correções.

Se o script falhar, preserve os relatórios antes de executar novamente e verifique:

- disponibilidade do container;
- configuração de `POSTGRES_DB`;
- credenciais;
- existência de conexões ativas em `metopa_test`;
- código de saída.

Não utilize o banco de desenvolvimento como alternativa.

Os avisos de carregamento dinâmico do agente Mockito/Byte Buddy no Java 25 não impediram as execuções validadas.

A configuração explícita do agente poderá ser avaliada em manutenção separada.

Os avisos não foram simplesmente suprimidos.

### 13.11. Falhas de datasource durante execução direta

Durante a validação da correção de segurança, a execução através do script local foi aprovada com 504 testes.

Uma execução posterior utilizando diretamente `./mvnw clean verify`, sem reproduzir a configuração de ambiente do script, apresentou:

```text
Tests run: 504
Failures: 0
Errors: 243
Skipped: 0

BUILD FAILURE
```

A execução posterior através de:

```bash
./scripts/test-backend.sh
```

confirmou novamente:

```text
Tests run: 504
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

As credenciais configuradas internamente pelo script não são exportadas de volta para o terminal que o iniciou.

Portanto, a execução direta do Maven exige configuração própria do datasource.

Uma falha de inicialização compartilhada pode provocar erros em várias classes sem representar regressões funcionais independentes.

A investigação deve considerar os relatórios e a causa original do erro.

### 13.12. Falhas na inicialização do JAR

A execução direta do JAR pode apresentar:

```text
Failed to configure a DataSource:
'url' attribute is not specified
```

quando a aplicação não possui uma configuração disponível de conexão com PostgreSQL.

Verificar:

- URL JDBC;
- usuário;
- senha;
- disponibilidade do PostgreSQL;
- profile ativo;
- integração com Docker Compose;
- presença das variáveis de ambiente necessárias.

Para validação operacional sobre dados descartáveis, configure explicitamente:

```text
SPRING_DATASOURCE_URL
SPRING_DATASOURCE_USERNAME
SPRING_DATASOURCE_PASSWORD
SPRING_DOCKER_COMPOSE_ENABLED
METOPA_STORAGE_ROOT
```

A configuração de `src/test/resources/config/application.properties` é exclusiva do classpath de testes e não deve ser presumida como disponível no JAR executável.

Também é necessário verificar se:

- o profile escolhido corresponde ao tipo de execução;
- a porta HTTP está disponível;
- o banco corresponde ao ambiente de teste;
- a raiz de armazenamento está isolada.

A inicialização operacional da correção de segurança foi aprovada após a configuração explícita do datasource e do storage temporário.

### 13.13. Falha de codificação de senhas longas

O encoder BCrypt anterior rejeitava senhas superiores a 72 bytes em UTF-8, ainda que a entrada respeitasse os limites de comprimento do contrato de cadastro. O erro observado foi `IllegalArgumentException: password cannot be more than 72 bytes`.

O processamento secundário de uma exceção não tratada pode mascarar sua causa no status HTTP observado. A investigação deve consultar a causa original e os logs, em vez de interpretar automaticamente o status como falha de credenciais ou CSRF.

A validação direcionada da correção consiste em:

```bash
./mvnw -Dtest=SecurityConfigurationTests test
./scripts/test-backend.sh UserRegistrationIntegrationTests
```

Verifique a dependência Bouncy Castle, o encoder padrão, a compatibilidade legada, os limites do contrato e o datasource de testes. Não trunque ou normalize a senha para contornar a limitação antiga. Não altere hashes existentes nem reduza a política de senha como forma de mascarar uma falha de configuração.

### 13.14. Cookie de sessão sem SameSite explícito

A ausência de SameSite no header `Set-Cookie` pode ser reproduzida através de uma conexão HTTP real. O diagnóstico original identificou `Path=/` e `HttpOnly`, mas não a declaração `SameSite=Lax`.

A validação direcionada é:

```bash
./scripts/test-backend.sh SessionCookieIntegrationTests
```

Verifique:

- presença de `server.servlet.session.cookie.same-site=lax` no arquivo principal;
- localização das propriedades exclusivas dos testes em `src/test/resources/config/application.properties`;
- possíveis sobrescritas de configuração por profiles, ambiente ou argumentos de execução;
- presença da propriedade no JAR utilizado;
- emissão de `Set-Cookie` na criação de uma nova sessão e após login;
- atributos do cookie no Chrome DevTools;
- continuidade da autenticação e da proteção CSRF.

Uma requisição que reutiliza uma sessão existente não precisa emitir novamente `Set-Cookie`. Para inspecionar a emissão inicial, utilize um cliente sem cookie prévio e consulte `GET /api/auth/csrf`.

O header pode ser inspecionado com o comando da seção 4.10, que oculta o valor do identificador. Não utilize valores reais de `JSESSIONID` como evidência de documentação.

Não desabilite CSRF nem modifique permissões para corrigir a ausência de SameSite. A ausência de um cookie `Secure` no ambiente HTTP local não deve ser confundida com a ausência de SameSite; a política de produção depende da preparação para deployment com HTTPS.

### 13.15. Papéis ausentes ou inesperados na resposta do usuário atual

A primeira execução dos novos testes identificou a ausência do campo `roles` com a mensagem `No value at JSON path "$.roles"`. Após a extensão do contrato, a validação direcionada é:

```bash
./scripts/test-backend.sh CurrentUserRolesIntegrationTests
```

Verifique:

- a versão do backend e o artefato efetivamente executado;
- a presença dos campos `username` e `roles` no DTO `CurrentUserResponse`;
- o objeto `Authentication` recebido pelo controller e as autoridades efetivas;
- o carregamento das autoridades por `IdentityUserDetailsService`;
- a lista explícita de papéis públicos, a correspondência com `ROLE_USER` e `ROLE_ADMIN`, a ordem e a ausência de duplicatas;
- a diferença entre uma resposta HTTP 401 sem usuário autenticado e HTTP 200 com array vazio;
- a configuração de autorização administrativa e o estado da sessão atual.

Se o papel persistido for alterado externamente durante uma investigação em ambiente de teste, a sessão já autenticada não recebe necessariamente novas autoridades. Prepare a conta antes do login e utilize um novo contexto autenticado para testar o papel esperado.

Não acrescente papéis fictícios à resposta, não infira `USER` a partir de uma autoridade administrativa isolada e não flexibilize as regras de autorização para resolver divergências na representação. Uma resposta HTTP 403 de um endpoint administrativo deve ser investigada separadamente do estado da sessão.

## 14. Critérios de conclusão de uma alteração

Antes de concluir uma feature ou correção no backend, recomenda-se verificar:

- [ ] Regras de negócio implementadas.
- [ ] Comportamento incorreto reproduzido, quando aplicável.
- [ ] Testes relevantes criados ou atualizados.
- [ ] Testes de regressão aprovados.
- [ ] Testes relacionados aprovados.
- [ ] Cenários de erro considerados.
- [ ] Autenticação e autorização verificadas.
- [ ] Representação dos papéis efetivos e preservação das regras de autorização verificadas quando aplicável.
- [ ] Política de senha e compatibilidade de credenciais legadas verificadas quando aplicável.
- [ ] CSRF considerado nas operações de escrita.
- [ ] Atributos dos cookies, rotação e invalidação de sessão verificados quando aplicável.
- [ ] Distinção entre `401` e `403` preservada.
- [ ] Contratos de erro verificados.
- [ ] Endpoints públicos preservados.
- [ ] Efeitos persistidos verificados.
- [ ] Rollback analisado quando necessário.
- [ ] Integridade referencial verificada.
- [ ] Concorrência considerada quando relevante.
- [ ] Consultas e paginação verificadas.
- [ ] Transições de estado validadas.
- [ ] Auditoria verificada quando aplicável.
- [ ] Visibilidade pública validada.
- [ ] Limites modulares preservados.
- [ ] Suíte completa executada localmente com `./scripts/test-backend.sh`.
- [ ] JAR executável gerado.
- [ ] Armazenamento de testes isolado.
- [ ] Reconciliação validada quando aplicável.
- [ ] Execução operacional do CLI verificada quando aplicável.
- [ ] Comportamento através de servidor HTTP real verificado quando aplicável.
- [ ] Compatibilidade com o frontend considerada.
- [ ] Documentação atualizada.
- [ ] `git diff --check` sem problemas.
- [ ] Commit realizado.
- [ ] Push realizado.
- [ ] Pull Request preparada.
- [ ] Checks obrigatórios aprovados.
- [ ] CI após merge verificada.
- [ ] Referências históricas preservadas.
- [ ] Nova referência de integração estabelecida quando necessária.

Para alterações exclusivamente documentais, a execução completa da suíte Java não é obrigatória quando nenhum código, teste, dependência ou arquivo de configuração de execução foi modificado.

Os checks obrigatórios da integração continuam aplicáveis conforme as regras do repositório.

## 15. Evolução da estratégia

A estratégia de testes deve acompanhar o desenvolvimento do projeto.

Novas funcionalidades podem exigir:

- novos testes de integração;
- testes de concorrência;
- contratos HTTP;
- cenários de segurança;
- integridade referencial;
- falhas de armazenamento;
- cenários adicionais de falha e reconciliação de arquivos;
- testes de modularidade;
- desempenho de consultas;
- planos de execução PostgreSQL;
- estratégias de indexação;
- maior isolamento de banco por cenário ou classe;
- novas verificações na CI.

### Reconciliação de arquivos órfãos — implementada

A reconciliação integra a suíte atual e possui testes de armazenamento, referências, serviços, concorrência, integração e configuração do CLI.

A validação local completa de 28/11/2026 confirmou 495 testes aprovados.

A implementação foi integrada à `main` pelo Pull Request #40, com CI pré-merge e pós-merge aprovadas.

A implementação é manual e não oferece fila persistente, agendamento ou recuperação de arquivos ausentes.

O modo `dry-run` pode apresentar candidatos temporários.

O modo `delete` recalcula as referências e o inventário sob o lock exclusivo.

Arquivos de obras restritas e installments em draft continuam protegidos quando possuem referências válidas.

A cobertura existente não comprova ausência de todas as condições de corrida, falhas de infraestrutura, manipulações externas de arquivos ou inconsistências legadas.

Os testes não substituem backups e verificação do ambiente antes de operações destrutivas.

A conclusão dessa implementação estabeleceu a referência histórica:

```text
backend-mvp-v0.1.0
```

### Correção das respostas de segurança — integrada

A branch:

```text
fix/security-error-responses
```

corrige a substituição indevida da resposta `403 Forbidden` por `401 Unauthorized` durante o processamento interno de falhas de acesso.

A implementação preserva os mecanismos existentes de segurança e introduz tratamento explícito de acesso negado.

A validação inclui:

- nove novos testes de integração;
- atualização dos seis testes existentes de autorização;
- servidor HTTP embarcado;
- preservação da proteção CSRF;
- preservação da autenticação por sessão;
- preservação das regras de autorização;
- respostas `application/problem+json`;
- suíte completa de 504 testes aprovados;
- empacotamento do JAR;
- validação operacional através de requisições HTTP reais.

A correção foi integrada à `main` em 15/12/2026 pelo PR #41, merge commit `2c9134e`, com CI pré-merge e pós-merge aprovadas. Foi publicada a tag `backend-mvp-v0.1.1`. A tag `backend-mvp-v0.1.0` permanece inalterada.

### Correção da codificação de senhas — integrada

A branch `fix/password-encoding` adota Argon2id para novas senhas e mantém a verificação de hashes BCrypt existentes. A validação inclui:

- reprodução do defeito no encoder e no endpoint de cadastro;
- dez testes unitários de configuração e oito testes de integração;
- regressão das verificações de segurança existentes;
- suíte completa de 522 testes aprovados;
- validação operacional do JAR, persistência, autenticação legada e latência;
- limpeza das contas sintéticas e dos recursos temporários.

A correção foi integrada pelo PR #42, merge commit `61c312a`, com CI pré-merge e pós-merge aprovadas. A tag `backend-mvp-v0.1.2` foi publicada em 22/12/2026 e os marcos anteriores permanecem preservados.

### Correção da política de cookies de sessão — integrada

A branch `fix/session-cookie-samesite` explicita `SameSite=Lax` para `JSESSIONID` através da configuração nativa do Spring Boot, sem modificar o fluxo de autenticação.

A validação inclui:

- dois novos testes de integração com servidor HTTP real, com reprodução RED e confirmação GREEN;
- centralização da política SameSite no arquivo principal e reorganização da configuração de testes;
- regressão direcionada das respostas de segurança e autorização;
- suíte completa de 524 testes aprovados;
- inspeção do JAR e dos headers HTTP efetivamente emitidos pelo Tomcat;
- rotação da sessão, rejeição do identificador anterior, CSRF e invalidação após logout;
- integração operacional do frontend em janela anônima do Chrome;
- remoção das contas sintéticas e dos recursos temporários.

A correção foi integrada em 26/12/2026 pelo PR #43, merge commit `0f14fdf`, com CI pré-merge e pós-merge aprovadas. A tag `backend-mvp-v0.1.3` foi publicada na mesma data.

### Extensão dos papéis efetivos do usuário autenticado — validada localmente

A branch `feature/current-user-roles` estende o contrato de `GET /api/auth/me`, preservando username e retornando os papéis efetivos da autenticação atual. A validação inclui:

- seis novos testes de integração com MockMvc, com reprodução RED e confirmação GREEN;
- preservação de HTTP 401 para consultas anônimas;
- representação de papéis USER e ADMIN, ordem determinística, ausência de duplicatas e filtragem de autoridades desconhecidas;
- regressão de autenticação, autorização administrativa, CSRF, cookies, cadastro e respostas de segurança;
- suíte completa de 530 testes aprovados;
- empacotamento e validação operacional do JAR através de requisições HTTP reais;
- confirmação de HTTP 403 para USER e HTTP 200 para ADMIN no endpoint administrativo;
- independência das sessões, preservação após logout rejeitado e invalidação após logout válido;
- remoção das contas sintéticas e verificação do storage temporário vazio.

O commit `da2674e` registra a implementação e os testes. Não foram introduzidas dependências, migrations ou mudanças nas regras existentes de segurança.

As referências históricas `backend-mvp-v0.1.0`, `backend-mvp-v0.1.1`, `backend-mvp-v0.1.2` e `backend-mvp-v0.1.3` permanecem preservadas. A publicação de `backend-mvp-v0.1.4` depende da revisão documental, integração protegida e validação pós-merge.

### Integração com o frontend

O frontend do Metopa é desenvolvido em um repositório independente:

[WardAndre/metopa-frontend](https://github.com/WardAndre/metopa-frontend)

A branch `feature/http-client` foi integrada em 12/12/2026 pelo Pull Request #9.

| Informação | Resultado |
|------------|-----------|
| Merge commit | `28a8fba` |
| Testes aprovados | 146 |
| CI pré-merge | Aprovado |
| CI pós-merge | Aprovado |

Durante a integração real, a infraestrutura HTTP do frontend evidenciou a inconsistência corrigida no backend.

A branch `feature/session-authentication` foi posteriormente integrada pelo PR #10, merge commit `492103f`, com 267 testes aprovados, utilizando a referência `backend-mvp-v0.1.1`.

A branch `feature/user-registration` foi integrada em 24/12/2026 pelo PR #11, utilizando `backend-mvp-v0.1.2`:

| Informação | Resultado |
|------------|-----------|
| Merge commit | `04a9398` |
| Testes aprovados | 381 em 27 arquivos |
| CI pré-merge | Aprovado |
| CI pós-merge | Aprovado |

Durante a integração real foi identificada a falta de SameSite explícito no cookie de sessão. A correção foi validada com a mesma versão do frontend, sem alterações na interface, conforme a seção 4.10.

A branch `feature/protected-navigation`, quarta branch do M03 — HTTP and Authentication, foi iniciada em 26/12/2026 a partir de `04a9398`, utilizando inicialmente `backend-mvp-v0.1.3`. Durante a verificação dos contratos, foi identificada a necessidade da extensão independente `feature/current-user-roles` para disponibilizar os papéis efetivos da sessão.

A branch do frontend permanece pausada no incremento inicial, sem alterações de implementação. A retomada utilizará `backend-mvp-v0.1.4` após sua publicação para implementar e validar proteção de rotas autenticadas, navegação administrativa, destinos internos seguros após login e feedback de acesso negado. Não houve nova validação operacional da interface com o campo `roles` nesta etapa do backend.

Os testes de autenticação do frontend consideram os contratos estabelecidos pelo backend, especialmente:

- obtenção de tokens CSRF;
- manutenção de cookies;
- autenticação por sessão;
- login;
- logout;
- consulta do usuário autenticado;
- tratamento de `401`;
- tratamento de `403`;
- respostas estruturadas de erro;
- preservação do estado autenticado diante de determinadas requisições rejeitadas.

O contrato validado para cadastro considera a política de 12 a 128 unidades de código UTF-16, a preservação integral da senha, o envio de JSON e CSRF válido, a resposta 201 com o identificador da conta e os erros de validação, segurança e unicidade. O limite legado de 72 bytes não deve ser introduzido no frontend.

As suítes de backend e frontend possuem responsabilidades complementares.

Os futuros testes de navegação protegida deverão consumir a representação de papéis retornada pelo backend sem considerar a interface como mecanismo de autorização efetiva. Devem considerar o estado anônimo, usuários regulares, administradores e respostas de acesso negado; essa cobertura do frontend ainda não faz parte da validação concluída.

Os testes de frontend não substituem os testes da cadeia de segurança do backend.

Da mesma forma, os testes de backend não substituem a validação dos fluxos reais da interface.

A evolução da integração poderá incluir testes de ponta a ponta envolvendo os dois componentes.

### Evoluções futuras

Também poderão ser avaliados:

- otimizações de consulta;
- índices PostgreSQL;
- novos filtros de descoberta;
- novos fluxos administrativos;
- testes de desempenho e capacidade sob autenticação concorrente, incluindo uso de memória;
- avaliação de atualização gradual dos hashes BCrypt legados, caso essa estratégia seja implementada;
- infraestrutura de armazenamento diferente;
- estratégias de limpeza durável;
- maior isolamento dos testes;
- verificações adicionais de observabilidade;
- testes de ponta a ponta entre frontend e backend;
- cenários adicionais de expiração de sessão;
- políticas de cookies, HTTPS, `Secure` e comportamento do navegador no ambiente de deployment;
- recuperação de falhas de autenticação;
- novas verificações dos contratos HTTP.

A prioridade é testar comportamentos importantes e riscos identificados, evitando adicionar testes apenas para aumentar a contagem total.

## Documentação relacionada

- [README — Visão geral do projeto](../README.md)
- [API HTTP](API.md)
- [Arquitetura](ARCHITECTURE.md)
- [Repositório do frontend](https://github.com/WardAndre/metopa-frontend)
