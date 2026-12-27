# Metopa

Metopa é uma plataforma para publicação, descoberta e leitura de quadrinhos, mangás, graphic novels, webtoons e outros formatos de narrativa visual.

O projeto busca oferecer um ambiente onde criadores possam publicar e gerenciar suas obras, enquanto leitores podem descobrir conteúdos, acompanhar suas leituras e organizar uma biblioteca pessoal.

## Status

**Em desenvolvimento — backend MVP concluído e frontend MVP em implementação**

A primeira fase do Metopa utiliza infraestrutura local, sem dependência de serviços cloud pagos.

O escopo funcional planejado para o backend MVP foi concluído e integrado à branch `main` em 28 de novembro de 2026, após a aprovação das verificações automatizadas do GitHub Actions.

A conclusão dessa etapa foi registrada pela tag anotada:

```text
backend-mvp-v0.1.0
```

Essa tag referencia o commit `4bfc47e`, correspondente ao merge do Pull Request #40, que introduziu a reconciliação de arquivos órfãos.

O marco original do backend MVP possui 495 testes automatizados aprovados.

Durante a integração com o frontend, foi identificada uma inconsistência nas respostas HTTP de segurança relacionadas à proteção CSRF. A correção foi integrada à branch `main` em 15 de dezembro de 2026 pelo Pull Request #41, com merge commit `2c9134e`, após aprovação das verificações pré-merge e pós-merge. Esse marco, identificado pela tag anotada `backend-mvp-v0.1.1`, possui 504 testes automatizados aprovados.

Durante a revisão do contrato de cadastro no frontend, foi identificada uma incompatibilidade entre a política de senhas de 12 a 128 caracteres e o limite de 72 bytes do BCrypt. A correção adota Argon2id para novas senhas, preservando a verificação das credenciais BCrypt existentes, sem redefinição de senhas ou alteração do schema. Foi integrada à `main` em 22 de dezembro de 2026 pelo PR #42 (merge commit `61c312a`), com sucesso nas verificações pré-merge e pós-merge. A tag anotada `backend-mvp-v0.1.2` registra esse marco, com 522 testes automatizados aprovados.

A correção de codificação de senhas também foi validada através de testes de integração com servidor HTTP real, da execução direta do JAR, da inspeção dos hashes no PostgreSQL e de medições locais de latência de autenticação.

Durante a validação operacional do cadastro e da autenticação por sessão pelo frontend, foi identificada a ausência do atributo SameSite explícito no header `Set-Cookie` de `JSESSIONID`, sem evidência de comprometimento da sessão ou bypass de CSRF. A correção `fix/session-cookie-samesite` estabeleceu explicitamente `SameSite=Lax` por meio da configuração nativa do Spring Boot. Foi integrada à `main` em 26 de dezembro de 2026 pelo PR #43 (merge commit `0f14fdf`), com CI pré-merge e pós-merge aprovadas, 524 testes automatizados aprovados e validação operacional do JAR e do frontend no Chrome DevTools. A tag `backend-mvp-v0.1.3` registra esse marco.

Durante a verificação do contrato de navegação protegida do frontend, identificou-se a necessidade de representar também os papéis efetivos da autenticação em `GET /api/auth/me`. A branch `feature/current-user-roles` introduz o campo aditivo `roles`, um array de strings com os papéis reconhecidos `USER` e `ADMIN`. O endpoint preserva `username` e deriva os papéis das autoridades já presentes na autenticação, sem novas consultas ao banco, alterações nas regras de autorização ou funcionalidades de gerenciamento de papéis.

O backend possui **530 testes automatizados aprovados na última validação local**, realizada em 26 de dezembro de 2026 com `./scripts/test-backend.sh`, que executa `./mvnw clean verify` em um ambiente de testes isolado. A extensão foi confirmada também através do JAR executável, com sessões USER e ADMIN independentes e acesso a um endpoint administrativo real. A implementação e os testes estão registrados no commit `da2674e`.

As tags `backend-mvp-v0.1.0`, `backend-mvp-v0.1.1`, `backend-mvp-v0.1.2` e `backend-mvp-v0.1.3` permanecem preservadas. A última referência publicada é `backend-mvp-v0.1.3`. A tag `backend-mvp-v0.1.4` está planejada para consolidar a extensão de papéis, condicionada à revisão documental, ao Pull Request, à aprovação dos checks obrigatórios, ao merge protegido e à validação pós-merge.

O frontend é desenvolvido em um repositório independente:

- [Metopa Frontend](https://github.com/WardAndre/metopa-frontend)

A fundação técnica, a infraestrutura compartilhada de comunicação HTTP, a autenticação baseada em sessão e o cadastro de usuários estão implementados. A branch `feature/session-authentication` foi integrada pelo PR #10 (merge commit `492103f`), com 267 testes aprovados. A branch `feature/user-registration` foi integrada em 24 de dezembro de 2026 pelo PR #11 (merge commit `04a9398`), com 381 testes aprovados em 27 arquivos e sucesso nas verificações pré-merge e pós-merge, utilizando `backend-mvp-v0.1.2`. Essa mesma revisão do frontend foi utilizada na validação da política SameSite, sem necessidade de alterações no frontend. A quarta branch do M03 — HTTP and Authentication, `feature/protected-navigation`, foi criada em 26 de dezembro de 2026 a partir de `04a9398`. Sua implementação permanece pausada na verificação do contrato de acesso, sem alterações de código, até a integração protegida de `feature/current-user-roles` e publicação da nova referência `backend-mvp-v0.1.4`.

A suíte de testes do backend cobre regras de domínio, persistência, autenticação, autorização, APIs HTTP, armazenamento de arquivos, transações, concorrência, descoberta pública, moderação administrativa e reconciliação de arquivos órfãos.

O projeto possui integração contínua com GitHub Actions para validar Pull Requests e alterações integradas à branch `main`.

## Tecnologias

### Backend

- Java 25 LTS
- Spring Boot 4.1.1
- Spring Modulith 2.1.1
- Spring Web MVC
- Spring Data JPA / Hibernate
- Spring Security (Spring Security Crypto 7.1.1)
- Bouncy Castle (`bcprov-jdk18on` 1.87), utilizado pelo encoder Argon2id
- Bean Validation

### Persistência e infraestrutura

- PostgreSQL 18.6
- Flyway
- Docker Compose
- Armazenamento de arquivos em filesystem local

### Desenvolvimento e testes

- Maven Wrapper
- Script Bash para preparação e execução dos testes locais
- JUnit
- Mockito
- Spring Test
- Testes unitários e de integração
- Testes de integração com servidor HTTP real
- GitHub Actions (CI)

## Arquitetura

O Metopa utiliza uma arquitetura de **monólito modular**, implementada com Spring Modulith.

Essa abordagem permite desenvolver o backend como uma única aplicação, mantendo responsabilidades, dependências e limites explícitos entre os módulos.

Os módulos atuais são:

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

| Módulo | Responsabilidade |
|--------|------------------|
| `identity` | Contas de usuário, autenticação, sessões e papéis de acesso |
| `catalog` | Obras, metadados, gêneros, capas e controle de visibilidade |
| `publication` | Installments, páginas, publicação, leitura de conteúdo e descoberta pública |
| `library` | Biblioteca pessoal dos leitores |
| `reading` | Registro e consulta do progresso de leitura |
| `media` | Abstração para armazenamento de arquivos binários |
| `moderation` | Denúncias, análise administrativa, decisões, restrições, restaurações e auditoria |
| `reconciliation` | Inventário e reconciliação manual de arquivos órfãos, com proteção contra uploads concorrentes |

O Spring Modulith é utilizado para verificar os limites e as dependências entre os módulos.

O projeto utiliza o starter core, o suporte de runtime e o starter de testes. O starter JPA de eventos do Spring Modulith não é utilizado, pois o MVP não depende de um registro persistente de publicação de eventos.

A persistência de domínio continua utilizando Spring Data JPA / Hibernate.

Os dados estruturados são persistidos no PostgreSQL. Arquivos binários, como páginas e capas, são armazenados separadamente através da abstração `BinaryStorage`.

O identificador interno de armazenamento (`storageKey`) não é exposto pelos endpoints públicos.

O módulo `reconciliation` depende das interfaces públicas de `media`, `catalog` e `publication` para identificar arquivos sem referência no banco.

A execução ocorre por CLI, com o profile `reconciliation`, sem inicializar o servidor HTTP. A exclusão é coordenada com os uploads através de PostgreSQL Advisory Locks transacionais.

A descoberta pública utiliza consultas paginadas no PostgreSQL, com filtros aplicados antes da paginação. Os resultados são ordenados pela atualização mais recente de um installment publicado.

O controle de visibilidade das obras é responsabilidade do módulo `catalog`. Os módulos que disponibilizam conteúdo público consultam essa informação para impedir a exposição de obras restritas.

A moderação coordena operações administrativas entre os módulos, preservando suas responsabilidades e utilizando transações para manter a consistência dos dados.

### Arquitetura de segurança HTTP

A configuração de segurança HTTP pertence ao módulo `identity`.

O Spring Security é responsável pela autenticação, autorização, gerenciamento de sessões HTTP e proteção CSRF.

A configuração utiliza:

- `AuthenticationProvider` para autenticação de usuários.
- `SecurityFilterChain` para configuração dos filtros e regras de acesso.
- `AuthenticationEntryPoint` para respostas de autenticação obrigatória.
- `AccessDeniedHandler` para respostas de acesso negado.
- Handlers de sucesso e falha para autenticação.
- Handler de sucesso para encerramento de sessão.

As falhas de segurança tratadas por esses handlers retornam respostas estruturadas no formato `application/problem+json`.

O tratamento direto das respostas de acesso negado preserva o status HTTP original, evitando que um processamento secundário de erro transforme uma rejeição `403 Forbidden` em uma resposta `401 Unauthorized`.

A correção não modifica os limites entre módulos, as regras de autorização existentes ou o modelo de autenticação baseado em sessão.

### Representação dos papéis do usuário autenticado

O módulo `identity` já estabelece as autoridades efetivas no `IdentityUserDetailsService`: contas regulares recebem `ROLE_USER` e contas administrativas recebem `ROLE_USER` e `ROLE_ADMIN`.

A extensão de `GET /api/auth/me` está localizada na camada web do módulo. O `AuthenticationController` utiliza o nome e as autoridades da autenticação atual; o DTO `CurrentUserResponse` representa `username` e `roles` (`List<String>`).

O mapeamento utiliza somente as autoridades reconhecidas pelo contrato, elimina duplicidades e fixa a ordem pública em `USER`, seguido de `ADMIN` quando ambos estão presentes. Não há exposição do prefixo interno `ROLE_` nem inferência de autoridades que não estejam presentes na autenticação.

Os papéis descrevem a autenticação atual, não uma nova consulta ao papel persistido da conta. A extensão não implementa atualização de autoridades em sessões existentes, nem operações de criação ou alteração de papéis.

A autorização administrativa continua sob responsabilidade de `WebSecurityConfiguration`, incluindo `hasRole("ADMIN")` para `/api/admin/**`. O frontend utilizará o contrato para decisões de navegação e apresentação, sem substituir a autorização do backend.

### Política de cookies de sessão

A política de cookies de sessão é definida em `src/main/resources/application.properties`:

```properties
server.servlet.session.cookie.same-site=lax
```

A propriedade nativa do Spring Boot 4.1.1 configura explicitamente SameSite no cookie de sessão emitido pelo Tomcat embarcado (11.0.24). A configuração mantém o gerenciamento de sessão do Spring Security e não requer filtros adicionais, dependências, mudanças em `WebSecurityConfiguration.java` ou migrations.

Os headers HTTP verificados antes e após o login incluem `HttpOnly`, `Path=/` e `SameSite=Lax`. A rotação da sessão no login e a invalidação no logout foram preservadas. A política complementa, mas não substitui, o mecanismo de proteção CSRF.

A configuração permanece única no recurso principal da aplicação. A configuração específica de testes passou para `src/test/resources/config/application.properties`, de modo que a configuração principal também seja carregada durante os testes sem duplicar a política SameSite.

HTTPS, o atributo Secure e outros requisitos de produção permanecem no escopo da futura preparação para deployment.

### Codificação de senhas

A configuração do `PasswordEncoder` pertence ao módulo `identity`, na classe `SecurityConfiguration`. A aplicação utiliza `DelegatingPasswordEncoder` com Argon2id como algoritmo padrão para novas credenciais (identificador `argon2`) e BCrypt para a verificação dos hashes legados (identificador `bcrypt`).

O serviço de identidade permanece dependente da interface `PasswordEncoder`, sem acoplamento direto aos algoritmos. A autenticação recupera o hash persistido e delega sua verificação ao encoder correspondente ao prefixo.

A política de senha, a autenticação baseada em sessão, a proteção CSRF e as regras de autorização permanecem inalteradas. Não há atualização automática de hashes legados após o login nesta entrega.

### Integração com o frontend

O Metopa adota uma organização baseada em repositórios independentes:

- Backend: [metopa](https://github.com/WardAndre/metopa)
- Frontend: [metopa-frontend](https://github.com/WardAndre/metopa-frontend)

O backend permanece responsável pelas regras de negócio, persistência, autenticação, autorização e exposição da API HTTP.

O frontend utiliza React, TypeScript e Vite, com uma arquitetura SPA baseada em renderização no cliente.

A API constitui a fronteira de integração entre as aplicações. Cada repositório possui seu próprio ciclo de desenvolvimento, documentação, testes, integração contínua e versionamento.

Para informações detalhadas, consulte [Arquitetura](docs/ARCHITECTURE.md).

## Funcionalidades implementadas

### Contas e autenticação

- Criação de contas com validação e normalização dos dados.
- Codificação de novas senhas com Argon2id e verificação das credenciais BCrypt legadas.
- Suporte à política existente de senhas entre 12 e 128 caracteres, incluindo entradas multibyte.
- Preservação integral da senha, sem trim, normalização ou truncamento.
- Autenticação baseada em sessão HTTP.
- Cookie `JSESSIONID` com HttpOnly e política explícita `SameSite=Lax`, preservando a rotação e a invalidação da sessão.
- Proteção CSRF para operações que alteram estado.
- Disponibilização do token CSRF por endpoint dedicado.
- Login, logout e consulta do usuário autenticado.
- Papéis de acesso `USER` e `ADMIN`.
- Representação pública dos papéis efetivos da autenticação atual em `GET /api/auth/me`, sem consultas adicionais ao banco.
- Autorização administrativa baseada em `ROLE_ADMIN`.
- Respostas estruturadas para falhas de autenticação e autorização.
- Preservação das respostas `403 Forbidden` para requisições rejeitadas pela proteção CSRF.
- Diferenciação entre credenciais inválidas, ausência de autenticação e acesso negado.

### Catálogo de obras

- Criação e atualização de obras pelo proprietário.
- Diferentes formatos de publicação.
- Configuração da direção de leitura e modo de apresentação.
- Associação de múltiplos gêneros.
- Upload, substituição, remoção e leitura de capas.
- Consulta e gerenciamento das obras do criador.
- Exclusão de obras sem installments.
- Descoberta pública de obras com conteúdo publicado.
- Filtragem da descoberta pública por gênero.
- Busca parcial de obras por título, sem diferenciar maiúsculas e minúsculas.
- Combinação dos filtros de título e gênero.
- Paginação da descoberta pública com tamanho configurável.
- Ordenação por atualização mais recente de installment publicado.
- Exclusão de obras sem conteúdo publicado e prevenção de resultados duplicados.
- Controle de visibilidade com os estados `PUBLIC` e `RESTRICTED`.
- Restrição e restauração de visibilidade através de operações administrativas.
- Exclusão de obras restritas dos resultados de descoberta pública.

### Publicação de conteúdo

- Criação e gerenciamento de installments.
- Tipos: `CHAPTER`, `ISSUE`, `EPISODE` e `STRIP`.
- Estados `DRAFT` e `PUBLISHED`.
- Atualização e exclusão de installments em `DRAFT`.
- Upload e gerenciamento de páginas.
- Reordenação de páginas em installments não publicados.
- Exclusão de páginas em installments `DRAFT`.
- Publicação de installments que possuam pelo menos uma página.
- Leitura pública de installments publicados.
- Acesso de gerenciamento a drafts pelo proprietário.
- Bloqueio de alterações em installments publicados.
- Bloqueio de acesso público a obras, capas, installments e páginas de obras `RESTRICTED`.
- Restauração do acesso público quando a visibilidade da obra retorna para `PUBLIC`.

### Biblioteca e leitura

- Adição e remoção de obras da biblioteca pessoal.
- Prevenção de entradas duplicadas.
- Listagem da biblioteca do usuário autenticado.
- Registro e atualização do progresso de leitura.
- Consulta da última posição registrada por obra.
- Restrição do progresso a páginas publicadas.
- Bloqueio de criação e atualização do progresso de leitura para obras `RESTRICTED`.
- Preservação do progresso de leitura existente quando uma obra é restringida.

### Moderação administrativa

- Registro de denúncias relacionadas a obras.
- Consulta administrativa de denúncias com paginação e filtragem por status.
- Fluxo de análise: `OPEN` → `UNDER_REVIEW` → `RESOLVED`.
- Resolução de denúncias com as decisões `NO_VIOLATION` e `WORK_RESTRICTED`.
- Restrição administrativa de obras com violações confirmadas.
- Bloqueio da descoberta e leitura pública de obras restritas.
- Restauração administrativa da visibilidade de obras restritas.
- Preservação da decisão original após a restauração.
- Registro de auditoria com identificação do administrador, justificativa e data da operação.
- Eventos de auditoria `REVIEW_STARTED`, `REPORT_RESOLVED` e `WORK_RESTORED`.
- Autorização exclusiva de administradores para análise, resolução e restauração.
- Validação das transições de estado e rejeição de operações inválidas.
- Bloqueio pessimista e transações para coordenar alterações concorrentes.
- Rollback de operações que não possam ser concluídas integralmente.

A restauração administrativa não elimina o histórico da denúncia.

Uma denúncia resolvida com `WORK_RESTRICTED` permanece com essa decisão, enquanto a restauração é registrada como uma nova ação de auditoria.

### Persistência e consistência

- Migrations versionadas com Flyway.
- Restrições de integridade no PostgreSQL.
- Bloqueio pessimista para coordenar operações concorrentes.
- Exclusão física de arquivos somente após commit nas operações convencionais de remoção.
- Compensação de uploads de capas e páginas em caso de rollback.
- Preservação de registros e arquivos em transações revertidas, conforme as regras de compensação implementadas.
- Consultas SQL paginadas para descoberta pública, com filtros e contagem de resultados no banco de dados.
- Persistência transacional das decisões de moderação e alterações de visibilidade.
- Auditoria persistente das ações administrativas.
- Rejeição de transições inválidas sem persistir alterações parciais.

### Reconciliação de arquivos órfãos

- Inventário determinístico de arquivos regulares gerenciados pelo `BinaryStorage`.
- Identificação de arquivos sem referência persistida como capa ou página, inclusive em obras restritas e installments em `DRAFT`.
- Preservação de arquivos referenciados e exclusão de arquivos não gerenciados do inventário de candidatos.
- Execução manual pelo profile `reconciliation`, sem endpoint HTTP ou agendamento automático.
- Modo `dry-run` como padrão, sem exclusão de arquivos.
- Modo `delete` explícito, com novo inventário e consulta das referências sob lock exclusivo.
- Coordenação com uploads concorrentes através de locks compartilhados e exclusivos no PostgreSQL.
- Possibilidade de repetir a reconciliação após falhas, com reavaliação dos candidatos.

A reconciliação trata arquivos físicos sem referência no banco, incluindo resíduos de falhas de compensação.

Não restaura arquivos ausentes nem modifica referências persistidas.

## Requisitos

Para executar o projeto localmente:

- JDK 25
- Docker
- Docker Compose
- Bash (para o script de testes locais em macOS ou Linux)

O Maven Wrapper está incluído no repositório, portanto não é necessário instalar o Maven globalmente.

## Executando localmente

### 1. Iniciar o PostgreSQL

A configuração do Docker Compose utiliza as variáveis de ambiente:

```dotenv
POSTGRES_DB=metopa
POSTGRES_USER=metopa
POSTGRES_PASSWORD=<local-password>
```

As credenciais devem ser configuradas localmente, por exemplo, através de um arquivo `.env`, sem serem versionadas no repositório.

Na raiz do projeto:

```bash
docker compose up -d
```

Verifique se o container está em execução:

```bash
docker compose ps
```

Os dados do PostgreSQL são mantidos em um volume Docker.

### 2. Iniciar a aplicação

Com o PostgreSQL disponível e a configuração local da aplicação ajustada:

```bash
./mvnw spring-boot:run
```

Por padrão, a aplicação fica disponível em:

```text
http://localhost:8080
```

As migrations pendentes são aplicadas automaticamente pelo Flyway durante a inicialização.

### 3. Executar a aplicação pelo JAR

Após a validação completa descrita na seção [Testes](#testes), o JAR executável estará disponível em:

```text
target/metopa-0.0.1-SNAPSHOT.jar
```

Ao executar diretamente o JAR, a conexão com o PostgreSQL pode ser configurada explicitamente através de variáveis de ambiente.

O exemplo abaixo utiliza o banco de desenvolvimento, recuperando as credenciais do container sem exibi-las:

```bash
(
    set -e

    DB_USER=$(docker compose exec -T postgres sh -c \
      'printf %s "$POSTGRES_USER"')

    DB_PASSWORD=$(docker compose exec -T postgres sh -c \
      'printf %s "$POSTGRES_PASSWORD"')

    test -n "$DB_USER"
    test -n "$DB_PASSWORD"

    export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/metopa
    export SPRING_DATASOURCE_USERNAME="$DB_USER"
    export SPRING_DATASOURCE_PASSWORD="$DB_PASSWORD"

    export SPRING_DOCKER_COMPOSE_ENABLED=false
    export METOPA_STORAGE_ROOT=storage

    java -jar target/metopa-0.0.1-SNAPSHOT.jar \
      --server.address=127.0.0.1 \
      --server.port=8080
)
```

O exemplo restringe o servidor à interface de loopback, sendo destinado ao desenvolvimento local.

A configuração do datasource precisa corresponder ao ambiente utilizado. O JAR não deve depender das propriedades exclusivas dos testes ou de variáveis exportadas internamente pelo script `test-backend.sh`.

As variáveis do exemplo permanecem restritas ao subshell.

Para encerrar a aplicação em execução no terminal, utilize `Ctrl+C`.

### 4. Encerrar a infraestrutura

```bash
docker compose down
```

Esse comando encerra os containers sem remover o volume persistente do PostgreSQL.

### 5. Executar a reconciliação de arquivos órfãos

A reconciliação utiliza a mesma configuração de banco e armazenamento do ambiente que será reconciliado.

Por padrão, o armazenamento local utiliza `storage/`, relativo ao diretório de execução. O caminho pode ser configurado com `metopa.storage.root`.

**Atenção:** o banco de dados e o diretório de armazenamento devem pertencer ao mesmo ambiente.

Nunca utilize o banco `metopa_test` ou `metopa_ci` para reconciliar o armazenamento de desenvolvimento ou de produção.

Uma combinação incorreta pode classificar arquivos válidos como órfãos e causar perda de dados no modo `delete`.

Com o PostgreSQL local em execução, na raiz do projeto e com a configuração de desenvolvimento correspondente ao diretório `storage/`, execute a simulação:

```bash
./mvnw spring-boot:run \
  -Dspring-boot.run.profiles=reconciliation \
  -Dspring-boot.run.arguments="--metopa.storage.root=storage --metopa.reconciliation.mode=dry-run"
```

O modo `dry-run` é o padrão quando `metopa.reconciliation.mode` não é definido.

Ele lista os candidatos sem excluir arquivos.

Como não adquire o lock exclusivo, pode identificar temporariamente arquivos de uploads ainda não confirmados pelo banco. O resultado não é uma autorização permanente para excluir os caminhos listados.

Exemplo de saída:

```text
Dry-run completed. Candidates: 1
Candidate: covers/<workId>/<fileId>
```

Somente após verificar a correspondência entre banco e armazenamento, revisar o resultado da simulação e garantir um backup adequado, execute a exclusão intencional:

```bash
./mvnw spring-boot:run \
  -Dspring-boot.run.profiles=reconciliation \
  -Dspring-boot.run.arguments="--metopa.storage.root=storage --metopa.reconciliation.mode=delete"
```

O modo `delete` adquire um lock exclusivo transacional, refaz a identificação dos candidatos e processa apenas os arquivos sem referência.

Uploads que utilizam o guard compartilhado aguardam a liberação do lock.

Uma falha interrompe o processamento. Exclusões físicas já realizadas não são revertidas pelo rollback do banco.

#### Execução da reconciliação pelo JAR

O exemplo abaixo executa apenas o `dry-run` no ambiente local de desenvolvimento.

Execute na raiz do projeto, com o PostgreSQL ativo e somente se `storage/` corresponder ao banco `metopa`:

```bash
(
    set -e

    DB_USER=$(docker compose exec -T postgres sh -c \
      'printf %s "$POSTGRES_USER"')

    DB_PASSWORD=$(docker compose exec -T postgres sh -c \
      'printf %s "$POSTGRES_PASSWORD"')

    test -n "$DB_USER"
    test -n "$DB_PASSWORD"

    export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/metopa
    export SPRING_DATASOURCE_USERNAME="$DB_USER"
    export SPRING_DATASOURCE_PASSWORD="$DB_PASSWORD"
    export SPRING_DOCKER_COMPOSE_ENABLED=false

    java -jar target/metopa-0.0.1-SNAPSHOT.jar \
      --spring.profiles.active=reconciliation \
      --metopa.storage.root=storage \
      --metopa.reconciliation.mode=dry-run
)
```

Para uma exclusão intencional pelo JAR, o modo correspondente é `--metopa.reconciliation.mode=delete`, sujeito às mesmas verificações e precauções descritas acima.

A execução encerra o contexto Spring após a conclusão, sem iniciar o servidor HTTP e sem encerrar o container PostgreSQL.

Uma execução bem-sucedida retorna código de saída `0`. Modos inválidos ou falhas de processamento resultam em erro.

A inicialização pode aplicar migrations pendentes, inclusive no modo `dry-run`.

A implementação, as condições de segurança e as limitações da reconciliação estão descritas em [Arquitetura](docs/ARCHITECTURE.md).

## API HTTP

O Metopa expõe uma API REST para gerenciamento de contas, autenticação, obras, publicações, bibliotecas, progresso de leitura e moderação administrativa.

### Cadastro de usuários

`POST /api/users` aceita os campos `username`, `email`, `displayName` e `password` em JSON. O endpoint é público, mas a proteção CSRF continua obrigatória.

A senha é validada pelo backend com `@NotBlank` e `@Size(min = 12, max = 128)`. O comprimento é avaliado segundo a semântica de `String.length()` em Java (unidades de código UTF-16), não por bytes UTF-8 nem por grafemas. A senha não sofre trim ou normalização; as regras de normalização dos demais campos permanecem inalteradas.

A correção do encoder mantém o contrato de cadastro: senhas válidas de 128 caracteres ASCII e de 128 caracteres multibyte foram aceitas nos testes, sem limitar a entrada a 72 bytes. O cadastro bem-sucedido retorna `201 Created` com o identificador da conta; entradas que violam a política de comprimento retornam `400 Bad Request` com resposta estruturada, quando as demais condições da requisição são válidas. O hash nunca integra a resposta de cadastro.

Consulte [API](docs/API.md) para o contrato completo.

### Endpoints de autenticação

```http
GET  /api/auth/csrf
POST /api/auth/login
GET  /api/auth/me
POST /api/auth/logout
```

| Método e endpoint | Responsabilidade |
|-------------------|------------------|
| `GET /api/auth/csrf` | Obtenção do token CSRF |
| `POST /api/auth/login` | Autenticação do usuário |
| `GET /api/auth/me` | Consulta do username e dos papéis efetivos da autenticação atual |
| `POST /api/auth/logout` | Encerramento da sessão autenticada |

A autenticação utiliza sessões HTTP gerenciadas pelo Spring Security.

O login recebe as credenciais no formato:

```text
application/x-www-form-urlencoded
```

O cliente precisa preservar os cookies de sessão e enviar um token CSRF válido nas requisições que exigem essa proteção.

O fluxo esperado de autenticação consiste em:

1. Obter o token através de `GET /api/auth/csrf`.
2. Preservar o cookie de sessão recebido.
3. Enviar as credenciais e o token CSRF para `POST /api/auth/login`.
4. Consultar o usuário autenticado através de `GET /api/auth/me`.
5. Obter um novo token CSRF após a autenticação, antes da próxima operação protegida.
6. Preservar a sessão nas requisições subsequentes.
7. Executar `POST /api/auth/logout` com um token CSRF válido para encerrar a sessão.
8. Obter um novo token CSRF quando necessário após o logout.

Quando uma sessão é criada ou seu identificador é rotacionado, o cookie `JSESSIONID` emitido no ambiente HTTP local possui os seguintes atributos (ordem ilustrativa):

```http
Set-Cookie: JSESSIONID=[REDACTED]; Path=/; HttpOnly; SameSite=Lax
```

A obtenção de um token CSRF pode criar uma sessão anônima. O login válido rotaciona seu identificador, preservando os atributos do cookie. O logout válido invalida a sessão no servidor. A presença de um cookie `JSESSIONID`, inclusive após o logout, não implica que o usuário esteja autenticado.

A verificação do estado de autenticação deve utilizar o endpoint `GET /api/auth/me`. Os atributos do cookie não alteram os requisitos de envio de CSRF nem os contratos HTTP de autenticação e autorização.

#### Representação do usuário autenticado

O endpoint `GET /api/auth/me` retorna `200 OK` com `Content-Type: application/json` quando existe uma sessão autenticada. O novo campo `roles` é aditivo e preserva o campo `username`.

Exemplo para uma conta regular:

```json
{
  "username": "reader",
  "roles": ["USER"]
}
```

Exemplo para uma conta administrativa:

```json
{
  "username": "moderator",
  "roles": ["USER", "ADMIN"]
}
```

O array representa exclusivamente as autoridades reconhecidas presentes na autenticação atual. Os valores são strings em maiúsculas, sem o prefixo interno `ROLE_`, sem duplicidades e em ordem determinística (`USER` antes de `ADMIN` quando ambos existem). Uma autenticação sintética que possua apenas `ROLE_ADMIN` é representada por `["ADMIN"]`; se não possuir autoridades reconhecidas, a lista é vazia. Esses casos de mapeamento não representam novos tipos de conta do Metopa.

Uma consulta não autenticada continua retornando `401 Unauthorized` com `application/problem+json`, sem os campos de identidade autenticada. O status de acesso negado para um usuário autenticado sem a autoridade necessária permanece `403 Forbidden`.

O frontend deve utilizar `roles` como informação de apresentação e navegação. A autorização efetiva continua sendo verificada pelo backend em cada requisição protegida. O contrato detalhado está em [API](docs/API.md).

### Respostas HTTP de segurança

As falhas de autenticação e autorização tratadas pelo Spring Security utilizam respostas estruturadas no formato:

```text
application/problem+json
```

O contrato distingue ausência de autenticação, falha de autenticação e acesso negado.

| Cenário | Status HTTP | Título da resposta |
|---------|-------------|--------------------|
| Acesso anônimo a recurso protegido | `401 Unauthorized` | `Authentication required` |
| Credenciais inválidas com CSRF válido | `401 Unauthorized` | `Authentication failed` |
| Login sem token CSRF | `403 Forbidden` | `Access denied` |
| Login com token CSRF inválido | `403 Forbidden` | `Access denied` |
| Logout sem token CSRF | `403 Forbidden` | `Access denied` |
| Usuário autenticado sem autorização suficiente | `403 Forbidden` | `Access denied` |
| Login bem-sucedido | `200 OK` | — |
| Logout bem-sucedido | `200 OK` | — |

#### Autenticação obrigatória

Exemplo de resposta para uma consulta anônima a um recurso protegido:

```http
HTTP/1.1 401 Unauthorized
Content-Type: application/problem+json
```

```json
{
  "title": "Authentication required",
  "status": 401,
  "detail": "Authentication is required to access this resource."
}
```

#### Credenciais inválidas

Exemplo de resposta para uma tentativa de login com credenciais inválidas e token CSRF válido:

```http
HTTP/1.1 401 Unauthorized
Content-Type: application/problem+json
```

```json
{
  "title": "Authentication failed",
  "status": 401,
  "detail": "Invalid username or password."
}
```

#### Acesso negado

Exemplo de resposta para uma requisição rejeitada pela proteção CSRF:

```http
HTTP/1.1 403 Forbidden
Content-Type: application/problem+json
```

```json
{
  "title": "Access denied",
  "status": 403,
  "detail": "Access to this resource is denied."
}
```

A proteção CSRF pode rejeitar uma requisição antes que as credenciais sejam avaliadas ou que a autorização baseada em sessão seja processada.

Por esse motivo, uma requisição contendo simultaneamente credenciais inválidas e ausência de token CSRF pode retornar `403 Forbidden`, pois a validação CSRF ocorre antes da autenticação.

O frontend não deve interpretar toda resposta `403 Forbidden` como ausência de sessão autenticada.

Uma rejeição de logout por ausência de token CSRF não encerra, por si só, a sessão autenticada existente.

Os contratos detalhados de autenticação e tratamento de erros estão documentados em [API](docs/API.md).

### Endpoints públicos

```http
POST /api/users
GET  /api/works
GET  /api/works/{workId}
GET  /api/works/{workId}/cover
GET  /api/installments/{installmentId}
GET  /api/pages/{pageId}/content
```

Os endpoints públicos não exigem autenticação, mas continuam sujeitos às demais regras de segurança aplicáveis, incluindo a proteção CSRF nas operações que alteram estado.

O acesso público ao conteúdo depende do estado de publicação e da visibilidade da obra.

Obras `RESTRICTED` não são disponibilizadas pelos endpoints públicos de leitura.

### Descoberta pública de obras

O endpoint `GET /api/works` permite descobrir obras públicas com pelo menos um installment publicado.

A descoberta oferece busca por título, filtragem por gênero e paginação. Todos os parâmetros são opcionais e podem ser combinados.

| Parâmetro | Descrição | Padrão |
|-----------|-----------|--------|
| `title` | Busca parcial pelo título, sem diferenciar maiúsculas e minúsculas | Sem filtro |
| `genre` | Filtra obras pelo gênero informado | Sem filtro |
| `page` | Índice da página, começando em zero | `0` |
| `size` | Quantidade de obras por página, entre 1 e 50 | `20` |

Exemplos:

```http
GET /api/works
GET /api/works?page=0&size=10
GET /api/works?genre=SCI_FI
GET /api/works?title=dragon
GET /api/works?title=dragon&genre=SCI_FI
GET /api/works?title=dragon&genre=SCI_FI&page=0&size=10
```

Regras da descoberta pública:

- Somente obras com pelo menos um installment `PUBLISHED` são retornadas.
- Somente obras com visibilidade `PUBLIC` são incluídas.
- Uma obra aparece apenas uma vez, mesmo que possua vários installments publicados.
- A busca por título corresponde a qualquer trecho do texto informado.
- Espaços no início e no final do título pesquisado são ignorados.
- Títulos de busca ausentes ou em branco não aplicam filtro textual.
- Os caracteres `%` e `_` são tratados literalmente, não como curingas SQL.
- Os filtros são aplicados no PostgreSQL antes da paginação.
- Os resultados são ordenados pela data de atualização mais recente de um installment publicado, em ordem decrescente, com desempate pelo identificador da obra.
- Parâmetros de paginação inválidos retornam HTTP `400 Bad Request`.

A resposta mantém os seguintes campos de paginação:

| Campo | Descrição |
|-------|-----------|
| `content` | Lista de obras da página solicitada |
| `page` | Índice da página retornada |
| `size` | Tamanho configurado da página |
| `totalElements` | Quantidade total de obras que correspondem aos filtros |
| `totalPages` | Quantidade total de páginas |

A consulta utiliza PostgreSQL `ILIKE` para busca textual, sem dependência de mecanismos externos de busca.

### Endpoints autenticados

Exemplos de endpoints disponíveis para usuários autenticados:

```http
GET    /api/me/works
POST   /api/works
PUT    /api/works/{workId}
POST   /api/works/{workId}/installments
DELETE /api/installments/{installmentId}
POST   /api/installments/{installmentId}/pages
PUT    /api/installments/{installmentId}/pages/order
POST   /api/installments/{installmentId}/publish
GET    /api/library
PUT    /api/reading/progress/pages/{pageId}
```

As operações protegidas exigem sessão autenticada e, quando alteram estado, token CSRF válido.

A autorização também considera a propriedade dos recursos quando aplicável.

O módulo de moderação disponibiliza o registro de denúncias de obras por usuários autenticados.

### Endpoints administrativos de moderação

As operações administrativas de moderação são disponibilizadas em:

```http
GET  /api/admin/moderation/reports
POST /api/admin/moderation/reports/{reportId}/start-review
POST /api/admin/moderation/reports/{reportId}/resolve
POST /api/admin/moderation/reports/{reportId}/restore
```

Esses endpoints exigem autenticação com `ROLE_ADMIN`.

A listagem administrativa permite filtrar denúncias por status e configurar a paginação.

As operações de alteração de estado recebem uma justificativa administrativa.

Exemplo de resolução sem violação:

```json
{
  "decision": "NO_VIOLATION",
  "note": "No violation was found."
}
```

Exemplo de resolução com restrição:

```json
{
  "decision": "WORK_RESTRICTED",
  "note": "Confirmed content policy violation."
}
```

Exemplo de restauração:

```json
{
  "note": "Restriction reversed after administrative review."
}
```

As operações administrativas bem-sucedidas de início de análise, resolução e restauração retornam HTTP `204 No Content`.

Transições inválidas, como uma resolução duplicada ou a tentativa de restaurar uma obra já pública, retornam HTTP `409 Conflict`.

A restauração preserva o estado `RESOLVED` e a decisão original da denúncia, registrando um novo evento `WORK_RESTORED`.

Contratos completos, payloads, autenticação e respostas HTTP estão documentados em [API](docs/API.md).

## Testes

O Metopa utiliza testes unitários e de integração para validar regras de negócio, persistência, contratos HTTP e comportamento da aplicação.

### Executando os testes

Os testes de integração utilizam PostgreSQL real.

O ambiente local de testes utiliza um banco exclusivo (`metopa_test`) na mesma instância PostgreSQL do desenvolvimento, sem necessidade de um segundo container.

| Recurso | Desenvolvimento local | Testes locais | CI |
|---------|-----------------------|---------------|----|
| Banco | `metopa` | `metopa_test` | `metopa_ci` |
| Storage padrão | `storage/` | `target/test-storage/` | `target/test-storage/` |
| Ciclo de vida do banco | Persistente | Recriado antes de cada execução do script | Temporário |

Os testes que precisam de um diretório específico podem sobrescrever `metopa.storage.root`.

Os diretórios de testes ficam em `target/` ou em diretórios temporários isolados, conforme o cenário.

Com o PostgreSQL em execução, utilize o script versionado para executar a validação completa antes de abrir um Pull Request:

```bash
./scripts/test-backend.sh
```

**Atenção:** o script exclui e recria integralmente o banco `metopa_test` a cada execução.

Esse banco deve conter somente dados descartáveis de testes.

Não execute duas instâncias do script simultaneamente e não utilize o banco de testes em outra aplicação durante sua execução.

O script:

1. Verifica a disponibilidade do PostgreSQL.
2. Valida o nome do banco de desenvolvimento.
3. Recupera as credenciais do container.
4. Recria exclusivamente o banco de testes.
5. Configura o datasource de testes.
6. Desabilita a integração automática com Docker Compose.
7. Executa `./mvnw clean verify`.
8. Propaga o código de saída do Maven.

O Flyway reconstrói o schema e o Maven remove os artefatos anteriores de `target/`, executa os testes e empacota a aplicação.

Para executar uma classe específica, também com recriação do banco de testes:

```bash
./scripts/test-backend.sh OrphanFileReconciliationIntegrationTests
```

Para executar os testes de regressão das respostas HTTP de segurança:

```bash
./scripts/test-backend.sh SecurityErrorResponseIntegrationTests
```

Para executar os testes unitários da configuração de codificação de senhas:

```bash
./mvnw -Dtest=SecurityConfigurationTests test
```

Para executar os testes de integração do cadastro e da compatibilidade de autenticação:

```bash
./scripts/test-backend.sh UserRegistrationIntegrationTests
```

Para executar os testes de regressão da política de cookies de sessão:

```bash
./scripts/test-backend.sh SessionCookieIntegrationTests
```

Para executar os testes de regressão da representação do usuário autenticado:

```bash
./scripts/test-backend.sh CurrentUserRolesIntegrationTests
```

Para executar os testes de autorização HTTP:

```bash
./scripts/test-backend.sh WebSecurityAuthorizationTests
```

Nesses casos, o script executa `./mvnw clean test` com o filtro `-Dtest` da classe informada.

O script aceita apenas um nome de classe opcional.

Testes unitários que não dependem do banco podem ser executados diretamente pelo Maven, sem recriar o PostgreSQL:

```bash
./mvnw -Dtest=PublicationServiceTests test
```

Para executar apenas um método de teste unitário:

```bash
./mvnw '-Dtest=PublicationServiceTests#shouldCreatePageForWorkOwner' test
```

A execução direta de testes de integração pelo Maven ou pela IDE exige configuração explícita do datasource de testes e suas credenciais.

A integração automática com Docker Compose está desabilitada em `src/test/resources/config/application.properties` para evitar que a conexão do container substitua o datasource de testes.

A configuração de testes foi movida da raiz dos recursos de testes para o diretório `config/`, mantendo seu conteúdo. Assim, o Spring Boot carrega `src/main/resources/application.properties` e aplica as substituições específicas de testes do diretório `config/` (com maior precedência), evitando o sombreamento da configuração principal por um arquivo de mesmo nome na raiz do classpath de testes.

A propriedade `server.servlet.session.cookie.same-site=lax` permanece definida exclusivamente no arquivo principal. O JAR executável contém os arquivos de configuração da aplicação, mas não inclui o arquivo de configuração de testes.

O script local fornece as credenciais sem armazená-las no código-fonte.

As variáveis de ambiente exportadas pelo script não permanecem disponíveis no terminal após sua execução. Portanto, executar posteriormente `./mvnw clean verify` sem configurar novamente o datasource não é equivalente a executar `./scripts/test-backend.sh`.

A recriação do banco elimina o acúmulo de dados entre execuções do script, mas não garante isolamento individual de todos os testes dentro da mesma suíte.

O GitHub Actions utiliza seu próprio banco temporário e não executa o script local.

### Última validação local

Resultado de `./scripts/test-backend.sh` (`./mvnw clean verify`) em **26 de dezembro de 2026**, na branch `feature/current-user-roles`:

```text
Tests run: 530
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

A execução confirmou:

- Compilação do projeto.
- Aprovação dos testes automatizados.
- Ausência de falhas e erros.
- Geração do JAR executável do Spring Boot.
- Duração total de aproximadamente 2 min 06 s.

O artefato gerado está disponível em:

```text
target/metopa-0.0.1-SNAPSHOT.jar
```

#### Histórico das principais validações

| Data | Marco | Testes aprovados |
|------|-------|------------------|
| 21/11/2026 | Backend com moderação mínima | 441 |
| 28/11/2026 | Conclusão do escopo funcional do backend MVP | 495 |
| 14/12/2026 | Correção das respostas HTTP de segurança | 504 |
| 21/12/2026 | Correção da codificação de senhas com Argon2id | 522 |
| 25/12/2026 | Política explícita SameSite=Lax para cookies de sessão | 524 |
| 26/12/2026 | Representação dos papéis efetivos da autenticação atual | 530 |

A implementação da reconciliação introduziu 54 testes adicionais em relação à validação de 21 de novembro de 2026.

A correção das respostas HTTP de segurança introduziu nove novos testes de integração e ampliou as verificações de testes de autorização existentes.

A correção da codificação de senhas introduziu dez testes unitários de configuração do encoder e oito testes de integração de cadastro e autenticação.

A correção da política de cookies de sessão introduziu dois testes de integração com servidor HTTP real.

A extensão do contrato do usuário autenticado introduziu seis testes de integração com MockMvc e preservou as classes existentes de autenticação e autorização.

A suíte possui 89 testes adicionais em relação à validação de 21 de novembro de 2026.

### Validação das respostas HTTP de segurança

A correção foi desenvolvida após a reprodução de uma inconsistência observada durante a integração real entre frontend e backend.

Uma tentativa de login sem token CSRF era inicialmente rejeitada com HTTP `403 Forbidden`.

O processamento interno subsequente de `/error`, sujeito às regras existentes de autenticação, resultava em uma resposta HTTP `401 Unauthorized`.

A classe `SecurityErrorResponseIntegrationTests` utiliza um servidor HTTP real inicializado pelo Spring Boot em uma porta aleatória.

Essa abordagem permite validar o comportamento completo da aplicação, incluindo os filtros do Spring Security e o processamento HTTP realizado pelo servidor servlet.

Os nove cenários de regressão cobrem:

- Login sem token CSRF.
- Login com token CSRF inválido.
- Tentativa de login com credenciais inválidas e CSRF válido.
- Login bem-sucedido.
- Logout sem token CSRF, preservando a sessão autenticada.
- Logout bem-sucedido com token CSRF válido.
- Consulta anônima a recurso protegido.
- Acesso anônimo direto a `/error`.
- Acesso anônimo à descoberta pública de obras.

Os testes verificam os status HTTP, as respostas estruturadas de segurança e, quando aplicável, o estado da autenticação.

A classe `WebSecurityAuthorizationTests` também foi revisada para ampliar a validação das respostas de autorização, preservando seus seis testes existentes.

#### Resultados das validações específicas

| Classe | Testes aprovados |
|--------|------------------|
| `SecurityErrorResponseIntegrationTests` | 9 |
| `WebSecurityAuthorizationTests` | 6 |
| Suíte completa do backend na validação de 14/12/2026 | 504 |

### Validação operacional das respostas de segurança

Além dos testes automatizados, a correção foi validada manualmente através da execução do JAR empacotado e de requisições HTTP reais realizadas com `curl`.

O ambiente utilizou:

- JAR executável do Spring Boot.
- Tomcat embarcado.
- PostgreSQL real.
- Banco isolado `metopa_test`.
- Diretório temporário de armazenamento.
- Servidor HTTP vinculado a `127.0.0.1`.
- Porta `8080`.
- Logs de segurança habilitados em nível `DEBUG` durante a investigação.

As migrations existentes foram validadas durante a inicialização.

#### Consulta anônima ao usuário autenticado

```bash
curl -i -sS http://127.0.0.1:8080/api/auth/me
```

Resultado:

```http
HTTP/1.1 401 Unauthorized
Content-Type: application/problem+json
```

Resposta:

```json
{
  "title": "Authentication required",
  "status": 401,
  "detail": "Authentication is required to access this resource."
}
```

#### Tentativa de login sem CSRF

```bash
curl -i -sS \
  -X POST http://127.0.0.1:8080/api/auth/login \
  -H 'Accept: application/json' \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  --data 'username=security-probe&password=invalid-password'
```

Resultado:

```http
HTTP/1.1 403 Forbidden
Content-Type: application/problem+json
```

Resposta:

```json
{
  "title": "Access denied",
  "status": 403,
  "detail": "Access to this resource is denied."
}
```

As credenciais apresentadas são sintéticas e utilizadas exclusivamente para validação.

#### Acesso anônimo direto a `/error`

```bash
curl -i -sS http://127.0.0.1:8080/error
```

Resultado:

```http
HTTP/1.1 401 Unauthorized
Content-Type: application/problem+json
```

#### Comparação antes e depois da correção

| Cenário | Antes | Depois |
|---------|-------|--------|
| `GET /api/auth/me` sem autenticação | `401` | `401` |
| `POST /api/auth/login` sem CSRF | `401` incorreto | `403` |
| `GET /error` sem autenticação | `401` | `401` |

A validação confirmou que a correção preserva a resposta original da proteção CSRF sem tornar `/error` publicamente acessível.

O resultado também confirmou que a aplicação empacotada apresenta o comportamento esperado fora do ambiente de testes automatizados.

### Validação da codificação de senhas

O limite de 72 bytes do encoder BCrypt original foi reproduzido antes da implementação da correção. Senhas ASCII de 128 caracteres e entradas multibyte dentro da política declarada eram rejeitadas pela infraestrutura de codificação. Os testes HTTP reproduziram a falha de cadastro para essas entradas antes da alteração.

A implementação foi validada nas seguintes classes:

| Classe | Testes aprovados |
|--------|------------------|
| `SecurityConfigurationTests` | 10 |
| `UserRegistrationIntegrationTests` | 8 |
| `AuthenticationIntegrationTests` | 5 |
| `WebSecurityAuthorizationTests` | 6 |
| `SecurityErrorResponseIntegrationTests` | 9 |

Os dez testes unitários verificam, entre outros cenários, o algoritmo padrão, os parâmetros configurados, os tamanhos do salt e do hash, a codificação e verificação de senhas longas ASCII e multibyte, a distinção de entradas após os primeiros 72 bytes, senhas incorretas, salts independentes, compatibilidade BCrypt e o limite da coluna de persistência.

Os oito testes de integração utilizam um servidor HTTP real e verificam cadastro nos limites da política, rejeição de senhas de 11 e 129 caracteres, autenticação das contas criadas, preservação de espaços e da representação Unicode, persistência dos hashes e autenticação de conta BCrypt sem alteração do hash legado.

A validação completa totalizou 522 testes aprovados, incluindo os 504 da baseline `backend-mvp-v0.1.1` e os 18 novos testes.

### Validação operacional da codificação de senhas

Em 21 de dezembro de 2026, o JAR executável foi iniciado em `127.0.0.1:8080`, com PostgreSQL real, banco isolado `metopa_test` e diretório temporário de armazenamento.

Foram verificadas as seguintes respostas HTTP através de requisições reais:

| Cenário | Resultado |
|---------|-----------|
| Consulta anônima ao usuário autenticado | `401 Unauthorized` |
| Obtenção do token CSRF | `200 OK` |
| Login sem token CSRF | `403 Forbidden` |
| Cadastro com senha ASCII de 128 caracteres (128 bytes UTF-8) | `201 Created` |
| Cadastro com 128 caracteres é (256 bytes UTF-8) | `201 Created` |
| Login com senha diferente após os primeiros 72 bytes | `401 Unauthorized` |
| Login com as senhas ASCII e multibyte corretas | `200 OK` |
| Consulta da sessão autenticada das novas contas | `200 OK` |
| Login com senha incorreta de conta legada BCrypt | `401 Unauthorized` |
| Login com senha correta de conta legada BCrypt | `200 OK` |
| Consulta da sessão autenticada da conta legada | `200 OK` |

A consulta ao PostgreSQL confirmou que os dois hashes novos possuem prefixo `{argon2}`, algoritmo `argon2id`, versão `19`, parâmetros `m=19456,t=2,p=1` e comprimento de 105 caracteres. A coluna `password_hash` permanece `VARCHAR(255) NOT NULL`. O hash legado `{bcrypt}`, de 68 caracteres, permaneceu exatamente igual após a autenticação.

As três contas sintéticas foram removidas exclusivamente de `metopa_test`, e o diretório temporário de armazenamento foi removido após a validação.

#### Medições de latência de autenticação

A latência HTTP de login foi medida localmente em um MacBook Air com Intel Core i5 e 8 GB de RAM, com Java 25 e PostgreSQL. Foram executadas três rodadas de aquecimento (nove autenticações descartadas das estatísticas) e vinte rodadas medidas, uma autenticação por cenário a cada rodada, totalizando 60 autenticações medidas sem erros.

Utilizaram-se sessões independentes e execução sequencial. A obtenção do token CSRF e a consulta ao usuário autenticado ficaram fora do intervalo medido. Os valores abaixo estão em milissegundos:

| Cenário | Amostras | Mínimo | Média | Mediana | P95 | Máximo |
|---------|---------:|-------:|------:|--------:|----:|-------:|
| Argon2id ASCII | 20 | 49,76 | 54,60 | 52,27 | 62,73 | 64,50 |
| Argon2id multibyte | 20 | 47,08 | 54,12 | 50,38 | 77,33 | 87,48 |
| BCrypt legado | 20 | 88,08 | 91,36 | 89,29 | 99,43 | 109,32 |

Os resultados referem-se à latência HTTP completa do login, incluindo processamento de segurança e acesso ao banco. O P95 é descritivo da pequena amostra local (método nearest-rank). Não se trata de benchmark isolado dos algoritmos, comparação de resistência criptográfica, teste de carga ou garantia de capacidade de produção. Os parâmetros de Argon2id foram mantidos para o escopo atual do MVP; o dimensionamento sob concorrência deverá ser avaliado antes de uma implantação de produção.

### Validação da política de cookies de sessão

A classe `SessionCookieIntegrationTests` utiliza `@SpringBootTest` com servidor HTTP real, em porta aleatória, e verifica diretamente os headers `Set-Cookie`.

Os dois testes verificam a emissão inicial de `JSESSIONID` ao obter CSRF e a preservação de HttpOnly e SameSite=Lax após a rotação do identificador no login. O teste de rotação também confirma a autenticação com a nova sessão e a rejeição do identificador anterior.

Antes da correção, ambos os testes falharam especificamente pela ausência do atributo SameSite (RED). Após a configuração principal e a relocação do arquivo específico de testes, ambos foram aprovados (GREEN).

| Classe | Testes aprovados |
|--------|------------------|
| `SessionCookieIntegrationTests` | 2 |
| `SecurityErrorResponseIntegrationTests` | 9 |
| `WebSecurityAuthorizationTests` | 6 |
| Validação completa do backend — 25/12/2026 | 524 |

#### Validação operacional do JAR

O JAR executável foi iniciado em `127.0.0.1:8080`, com banco dedicado `metopa_test` e storage temporário, sem sobrescrever a política SameSite. A inspeção do artefato confirmou a propriedade na configuração principal e a ausência da configuração exclusiva de testes.

A validação HTTP real confirmou:

| Cenário | Resultado |
|---------|-----------|
| Consulta anônima ao usuário autenticado | `401 Unauthorized` |
| Login sem CSRF | `403 Forbidden` |
| Obtenção de CSRF | `200 OK`, cookie com HttpOnly e SameSite=Lax |
| Cadastro de usuário | `201 Created` |
| Login válido com CSRF | `200 OK`, novo identificador, HttpOnly e SameSite=Lax |
| Consulta com a sessão autenticada | `200 OK` |
| Consulta com o identificador anterior à rotação | `401 Unauthorized` |
| Logout sem CSRF | `403 Forbidden`, autenticação preservada |
| Logout válido | `200 OK` |
| Consulta após logout ou reutilização do identificador invalidado | `401 Unauthorized` |

#### Validação da integração com o frontend

O frontend foi executado a partir da `main`, no merge commit `04a9398` (PR #11), sem alterações de código, através do proxy de desenvolvimento do Vite em `localhost:5173`. Os cinco cenários foram validados no Chrome em janela anônima, utilizando o mesmo JAR:

1. Sessão anônima: `GET /api/auth/me` retornou 401; a obtenção de CSRF emitiu o cookie com HttpOnly, Path=/ e SameSite=Lax, armazenado pelo navegador.
2. Cadastro: `POST /api/users` retornou 201, mantendo os atributos do cookie.
3. Login: autenticação bem-sucedida, rotação do identificador e preservação de HttpOnly e SameSite=Lax.
4. Recarregamento: autenticação e identificador da sessão preservados.
5. Logout: sessão invalidada e estado anônimo preservado após recarregar a página.

As duas contas sintéticas utilizadas nas validações HTTP e no navegador foram removidas exclusivamente de `metopa_test`, e o diretório temporário de storage foi removido após a execução.

A validação demonstra a compatibilidade com a integração local atual por proxy do Vite. Não constitui validação de todos os cenários cross-site nem certificação da configuração de produção.

### Validação da representação dos papéis do usuário autenticado

A classe `CurrentUserRolesIntegrationTests` utiliza `@SpringBootTest` e MockMvc, exercitando a configuração de segurança e o controller. Os cenários regulares e administrativos utilizam contas persistidas no PostgreSQL e login pela cadeia de segurança.

A validação cobre seis cenários:

| Cenário | Resultado esperado |
|---------|-------------------|
| Consulta anônima | 401, sem `username` ou `roles` |
| Conta regular autenticada | 200, `username`, `roles: ["USER"]` |
| Conta administrativa autenticada | 200, `username`, `roles: ["USER", "ADMIN"]` |
| Autoridades desordenadas, duplicadas e desconhecidas | Apenas os papéis públicos reconhecidos, na ordem definida |
| Autenticação sintética com apenas `ROLE_ADMIN` | `["ADMIN"]`, sem inferir USER |
| Autenticação sintética sem autoridades reconhecidas | `[]` |

Em 26/12/2026, antes da extensão do DTO e do controller, cinco testes falharam pela ausência de `$.roles` e o teste de acesso anônimo passou (RED). Após a implementação, os seis testes foram aprovados (GREEN), sem erros ou testes ignorados.

Também foram aprovadas as verificações direcionadas de `IdentityUserDetailsServiceTests`, `AuthenticationIntegrationTests`, `WebSecurityAuthorizationTests`, `AdminModerationAuthenticationIntegrationTests`, `SecurityErrorResponseIntegrationTests`, `SessionCookieIntegrationTests` e `UserRegistrationIntegrationTests`. A suíte completa confirmou 530 testes aprovados.

#### Validação operacional do JAR

O JAR foi executado em `127.0.0.1:8080`, com `metopa_test` e armazenamento temporário. Um script Python utilizou requisições HTTP reais e sessões independentes para duas contas sintéticas. Ambas foram registradas pela API como USER; uma delas foi preparada como ADMIN exclusivamente no banco de testes, antes do login.

| Cenário | Resultado observado |
|---------|--------------------|
| Consulta anônima e login sem CSRF | 401 e 403, respectivamente |
| Cadastro de ambas as contas | 201 |
| Login de ambas as contas | 200; rotação de sessão e atributos do cookie preservados |
| Consulta USER | 200, `username`, `["USER"]` |
| Consulta ADMIN | 200, `username`, `["USER", "ADMIN"]` |
| USER em `GET /api/admin/moderation/reports?page=0&size=10` | 403 |
| ADMIN no mesmo endpoint | 200 |
| Uso do identificador anterior à rotação | 401 |
| Logout sem CSRF | 403; autenticação e papéis preservados |
| Logout válido e consulta posterior | 200 e 401, respectivamente |
| Reutilização do identificador invalidado | 401 |
| Logout USER com sessão ADMIN independente | Sessão ADMIN permaneceu autenticada |

A validação também confirmou `Path=/`, HttpOnly e SameSite=Lax na emissão inicial e após a rotação do cookie. Não foram introduzidas alterações na configuração de segurança, dependências ou migrations.

As duas contas temporárias foram removidas exclusivamente de `metopa_test`, com confirmação de zero contas de validação remanescentes; o storage temporário estava vazio ao final.

A integração do novo contrato com os componentes de navegação do frontend será validada na retomada de `feature/protected-navigation`. Os resultados operacionais desta extensão referem-se ao JAR e às requisições HTTP reais, não a uma nova implementação no frontend.

### Validação operacional da reconciliação

A reconciliação foi validada operacionalmente através de seis cenários executados via Maven:

- Simulação com inventário vazio.
- Simulação com candidatos.
- Exclusão de arquivos órfãos.
- Repetição da exclusão.
- Rejeição de modo inválido.
- Utilização do modo padrão.

A execução direta pelo JAR também foi validada em `dry-run`, utilizando o banco de testes e um diretório temporário com arquivos sintéticos.

O resultado confirmou:

- Um candidato identificado.
- Nenhum arquivo removido.
- Encerramento do contexto Spring.
- Código de saída `0`.
- Preservação do serviço PostgreSQL.

O modo `delete` foi validado via Maven e por testes de integração, não diretamente pelo JAR.

### Cobertura funcional

A suíte de testes cobre:

- Regras de domínio e validações.
- Persistência real no PostgreSQL.
- Endpoints HTTP e integração com Spring MVC.
- Autenticação, autorização, sessão e CSRF.
- Emissão de cookies com HttpOnly e SameSite=Lax, rotação da sessão no login e rejeição do identificador anterior.
- Codificação Argon2id, parâmetros, salts e verificação de senhas.
- Cadastro e autenticação com senhas longas ASCII e multibyte, preservação da entrada e dos limites da política.
- Compatibilidade com hashes BCrypt legados e preservação do hash após o login.
- Respostas estruturadas para falhas de segurança.
- Preservação dos status HTTP de autenticação e acesso negado.
- Testes de segurança com servidor HTTP real.
- Autorização baseada em propriedade e papéis `USER` e `ADMIN`.
- Representação ordenada e sem duplicidades dos papéis efetivos do usuário autenticado, preservação do username e filtragem de autoridades desconhecidas.
- Armazenamento e leitura de arquivos binários.
- Operações de upload, exclusão e reordenação.
- Rollback e compensação de operações com arquivos.
- Concorrência utilizando transações independentes e bloqueios pessimistas.
- Descoberta pública de obras, filtros combinados, busca textual e paginação.
- Moderação administrativa, registro de denúncias e transições de estado.
- Resolução de denúncias e restrição de obras.
- Restauração administrativa e preservação do histórico de moderação.
- Auditoria de ações administrativas.
- Rejeição de operações duplicadas e transições inválidas.
- Rollback de operações administrativas.
- Bloqueio e restauração do acesso público a obras publicadas.
- Inventário determinístico de arquivos gerenciados e rejeição de caminhos e links simbólicos inválidos.
- Identificação e exclusão de arquivos órfãos, preservação de referências persistidas e repetição após falhas.
- Coordenação entre uploads e reconciliação através de PostgreSQL Advisory Locks.
- Execução do runner de reconciliação e configuração do profile e dos modos de operação.
- Verificação da modularidade com Spring Modulith.

Os testes de integração que dependem do banco exigem o PostgreSQL disponível.

O número de testes é utilizado como referência de validação, mas não substitui a análise dos cenários cobertos e das regras de negócio verificadas.

### Integração contínua

O backend possui um workflow de CI configurado no GitHub Actions.

A validação automática é executada em Pull Requests direcionados à `main` e em alterações enviadas à branch principal, além de permitir execução manual.

O workflow utiliza:

- Java 25.
- PostgreSQL 18.6 como serviço de teste.
- Maven Wrapper.
- Execução de `./mvnw -B -ntp clean verify`.

O workflow valida os testes automatizados e o empacotamento do backend em um ambiente de integração contínua.

O datasource utiliza o banco temporário `metopa_ci`, configurado por variáveis de ambiente, com a integração automática do Docker Compose desabilitada.

Essa configuração substitui a URL de testes locais.

A branch `main` possui proteção por regras do GitHub, exigindo Pull Request e aprovação da verificação automatizada do backend antes da integração das alterações.

As verificações pré-merge e pós-merge do Pull Request #40 foram concluídas com sucesso, consolidando o marco `backend-mvp-v0.1.0`.

As verificações pré-merge e pós-merge do Pull Request #41 foram concluídas com sucesso, consolidando `backend-mvp-v0.1.1`.

As verificações pré-merge e pós-merge do Pull Request #42 foram concluídas com sucesso, consolidando `backend-mvp-v0.1.2` (522 testes).

As verificações pré-merge e pós-merge do Pull Request #43 foram concluídas com sucesso, consolidando `backend-mvp-v0.1.3` (524 testes).

A extensão da representação dos papéis do usuário autenticado possui validação local completa (530 testes) e validação operacional do JAR. A publicação de `backend-mvp-v0.1.4` depende da aprovação do Pull Request, dos checks obrigatórios e da validação pós-merge.

Para informações detalhadas, consulte [Testes](docs/TESTING.md).

## Banco de dados

O schema do PostgreSQL é gerenciado pelo Flyway.

As migrations estão localizadas em:

```text
src/main/resources/db/migration/
```

O projeto utiliza migrations versionadas.

Arquivos de migrations já executadas não devem ser modificados. Alterações posteriores são introduzidas por novas versões.

### Evolução do schema

A implementação da moderação mínima introduziu as migrations V11–V18:

| Migration | Responsabilidade |
|-----------|------------------|
| V11 | Criação da tabela de denúncias |
| V12 | Inclusão de papéis nas contas de usuários |
| V13 | Criação da auditoria de moderação |
| V14 | Inclusão das decisões de moderação |
| V15 | Validação das decisões e ações de auditoria |
| V16 | Inclusão da visibilidade das obras |
| V17 | Suporte à decisão `WORK_RESTRICTED` |
| V18 | Suporte à auditoria `WORK_RESTORED` |

As constraints do PostgreSQL complementam as validações realizadas pelas entidades e serviços da aplicação.

A reconciliação de arquivos órfãos não introduz migrations: utiliza as referências existentes de capas e páginas e locks transacionais disponibilizados pelo PostgreSQL.

A correção das respostas HTTP de segurança também não introduz migrations ou alterações no modelo de persistência.

A correção da codificação de senhas também não requer migrations. A coluna `user_account.password_hash`, introduzida na V2 como `VARCHAR(255) NOT NULL`, comporta os hashes BCrypt existentes e os hashes Argon2id gerados com a configuração atual (105 caracteres, incluindo o prefixo). Não há migração em massa ou alteração das credenciais armazenadas.

A configuração da política de cookies de sessão e a extensão do contrato do usuário autenticado não exigem novas migrations nem alterações no modelo de persistência.

O schema permanece na versão V18, com 18 migrations versionadas.

As decisões de persistência e integridade estão descritas em [Arquitetura](docs/ARCHITECTURE.md).

## Segurança

A autenticação do MVP utiliza sessões HTTP gerenciadas pelo Spring Security.

As principais medidas implementadas incluem:

- Hash de novas senhas com Argon2id, com suporte à verificação dos hashes BCrypt legados através de `DelegatingPasswordEncoder`.
- Proteção CSRF habilitada.
- Cookie de sessão com HttpOnly e política explícita SameSite=Lax.
- Rotação do identificador no login e invalidação da sessão no logout.
- Validação de autenticação para operações privadas.
- Autorização baseada na propriedade das obras.
- Separação entre conteúdo público e conteúdo administrativo.
- Papéis de acesso `USER` e `ADMIN`.
- Restrição de endpoints administrativos de moderação a `ROLE_ADMIN`.
- Bloqueio de alterações em installments publicados.
- Bloqueio de leitura pública de obras `RESTRICTED`.
- Proteção contra criação e atualização de progresso de leitura em obras restritas.
- Validação de transições administrativas de estado.
- Registro persistente de auditoria das ações de moderação.
- Respostas HTTP apropriadas para falhas de autenticação, autorização e regras de negócio.
- Respostas estruturadas de segurança no formato `application/problem+json`.
- Preservação dos status `401 Unauthorized` e `403 Forbidden` conforme o contexto da rejeição.
- Validação de chaves de armazenamento canônicas e rejeição de links simbólicos nos componentes de caminhos gerenciados.
- Restrição do inventário de reconciliação a arquivos regulares com chaves no formato gerenciado.
- Reconciliação manual, sem endpoint HTTP, com `dry-run` como padrão e exclusão somente mediante modo explícito `delete`.
- Coordenação transacional da exclusão de arquivos órfãos com os uploads que utilizam `StorageOperationGuard`.

### Papéis efetivos e autorização da sessão

O papel persistido da conta é a origem das autoridades estabelecidas durante a autenticação. A API expõe somente a representação pública dos papéis reconhecidos a partir dessas autoridades, sem conceder novos privilégios nem expor o prefixo técnico `ROLE_`.

A informação retornada por `GET /api/auth/me` não constitui uma regra de autorização do frontend capaz de substituir as verificações do backend. O acesso a operações administrativas continua sendo validado independentemente, de acordo com as autoridades da autenticação atual. A autorização de propriedade também permanece inalterada.

A extensão não oferece endpoints de gerenciamento de papéis nem implementa atualização automática das autoridades de uma sessão quando o papel persistido é modificado.

### Segurança de credenciais

A configuração de codificação de senhas em `src/main/java/metopa/identity/internal/SecurityConfiguration.java` utiliza `DelegatingPasswordEncoder`. O identificador padrão é `argon2`, e o identificador `bcrypt` continua registrado para hashes existentes.

O Argon2id utiliza a implementação de `Argon2PasswordEncoder` do Spring Security Crypto, com suporte da dependência `org.bouncycastle:bcprov-jdk18on:1.87`. A versão da dependência está declarada explicitamente no `pom.xml`.

| Parâmetro | Valor |
|-----------|-------|
| Algoritmo | Argon2id |
| Identificador do encoder | `argon2` |
| Salt | 16 bytes |
| Hash | 32 bytes |
| Paralelismo | 1 |
| Memória | 19 MiB (19456 KiB) |
| Iterações | 2 |

O formato persistido das novas credenciais começa com `{argon2}$argon2id$v=19$m=19456,t=2,p=1$`. Os hashes legados mantêm o prefixo `{bcrypt}`. Os salts são gerados de forma independente para cada codificação.

Essa configuração resolve a incompatibilidade entre o limite de 72 bytes do BCrypt original e o contrato de senha do cadastro. A senha permanece inalterada quanto a espaços, representação Unicode e comprimento; somente o hash é persistido. A autenticação por sessão, o CSRF, as regras de autorização e os contratos HTTP não foram modificados.

Não há rehash automático, redefinição obrigatória de senha ou migração destrutiva de hashes nesta entrega. Uma eventual atualização gradual das credenciais legadas deverá ser avaliada separadamente. Os parâmetros de custo também deverão ser reavaliados de acordo com o ambiente de implantação e a concorrência esperada.

### Consistência das respostas de segurança

A configuração de segurança HTTP utiliza a classe:

```text
src/main/java/metopa/identity/web/WebSecurityConfiguration.java
```

Durante a integração com o frontend, foi identificado que uma rejeição inicial da proteção CSRF poderia ter seu status HTTP alterado durante o processamento interno de erro.

O comportamento anterior observado era:

```text
POST /api/auth/login without CSRF
    |
    v
CsrfFilter rejects the request
    |
    v
403 Forbidden
    |
    v
Internal error dispatch to /error
    |
    v
Authentication required
    |
    v
401 Unauthorized
```

A resposta final não representava corretamente a causa original da rejeição.

A correção configura explicitamente um `AccessDeniedHandler` que utiliza o mecanismo existente de escrita de respostas estruturadas.

O comportamento após a correção é:

```text
POST /api/auth/login without CSRF
    |
    v
CsrfFilter rejects the request
    |
    v
AccessDeniedHandler
    |
    v
403 Forbidden
application/problem+json
```

O `AccessDeniedHandler` define diretamente o status HTTP, o tipo de conteúdo e o corpo da resposta, evitando a utilização de `sendError` nesse fluxo e o processamento secundário que alterava o status original.

O `AuthenticationEntryPoint` continua responsável pelas respostas `401 Unauthorized` relacionadas às situações em que a autenticação é obrigatória.

O handler de falha de autenticação continua responsável pelas respostas de credenciais inválidas.

As respostas compartilham o mecanismo existente `writeProblem`, preservando o formato estruturado utilizado pela aplicação.

A correção mantém:

- Proteção CSRF habilitada.
- Autenticação baseada em sessão HTTP.
- Configuração existente de login.
- Configuração existente de logout.
- Regras de acesso aos endpoints públicos.
- Regras de autenticação dos endpoints protegidos.
- Regras administrativas baseadas em `ROLE_ADMIN`.
- Autorização baseada em propriedade dos recursos.
- Proteção existente do endpoint `/error`.

Não foi introduzida uma regra global de acesso público ao endpoint `/error` ou aos dispatches de erro.

Na correção das respostas HTTP de segurança não foram introduzidas novas dependências, migrations ou alterações no modelo de autenticação.

A alteração está restrita ao tratamento das respostas de segurança e às respectivas verificações de regressão.

### Segurança dos cookies de sessão

O cookie `JSESSIONID` possui HttpOnly e a política explícita `SameSite=Lax`, definida na configuração principal do Spring Boot. Os atributos foram confirmados no header HTTP e no armazenamento de cookies do Chrome, tanto na sessão inicial quanto após a autenticação.

A correção preserva a autenticação por sessão, a rotação do identificador no login, a invalidação no logout e todas as exigências de CSRF e autorização. O acesso com o identificador anterior à rotação ou invalidado pelo logout foi rejeitado na validação HTTP real.

A ausência anterior de SameSite explícito foi tratada como uma pendência de configuração, sem evidência de comprometimento da sessão ou bypass de CSRF. A validação não substitui a análise de ameaças e requisitos de segurança de um ambiente de produção.

No ambiente HTTP local, o atributo Secure permanece inalterado. A configuração de HTTPS, Secure e outras políticas de cookies de produção será avaliada na preparação para deployment.

### Segurança da visibilidade das obras

A restrição de visibilidade não exclui a obra ou seu conteúdo armazenado.

Quando uma obra é restaurada, seu conteúdo publicado pode voltar a ser disponibilizado pelos endpoints públicos, preservando o histórico de moderação.

O acesso administrativo e o gerenciamento pelo proprietário continuam sujeitos às respectivas regras de autorização.

### Segurança do armazenamento e da reconciliação

A execução da reconciliação deve ser restrita a operadores com acesso confiável ao ambiente.

Os caminhos de armazenamento são validados, mas o filesystem e seus diretórios ancestrais precisam permanecer sob controle de processos confiáveis.

A validação não elimina todos os riscos de alterações concorrentes externas no filesystem.

O lock de armazenamento coordena os participantes que utilizam o mesmo banco e respeitam o protocolo de locking.

Antes de qualquer exclusão, confirme a correspondência entre banco e storage.

### Considerações sobre o ambiente de desenvolvimento

A infraestrutura atual é destinada ao desenvolvimento e à validação do MVP.

A conclusão do escopo funcional do backend não representa uma certificação de segurança nem uma configuração definitiva de produção.

Configurações de transporte seguro, cookies, exposição de rede, gerenciamento de segredos, observabilidade, backups e implantação deverão ser avaliadas de acordo com os requisitos de um futuro ambiente de produção.

## Roadmap do MVP

O desenvolvimento do Metopa ocorre incrementalmente, com evolução independente do backend e do frontend.

### Backend

- [x] Criação de contas de usuários.
- [x] Autenticação baseada em sessão HTTP.
- [x] Autorização e proteção CSRF.
- [x] Catálogo e gerenciamento de obras.
- [x] Gerenciamento de capas.
- [x] Criação e gerenciamento de installments.
- [x] Upload, reordenação e exclusão de páginas.
- [x] Publicação e leitura de conteúdo.
- [x] Biblioteca pessoal.
- [x] Registro e consulta do progresso de leitura.
- [x] Paginação da descoberta pública de obras.
- [x] Busca parcial de obras por título.
- [x] Combinação dos filtros de título e gênero.
- [x] Moderação mínima.
- [x] Restrição e restauração administrativa de obras.
- [x] Reconciliação de arquivos órfãos após falhas de compensação.
- [x] Isolamento do ambiente local de testes.
- [x] Integração contínua e proteção da branch principal.
- [x] Consolidação do marco `backend-mvp-v0.1.0`.

O escopo funcional planejado para o backend MVP está implementado, validado e integrado à branch `main`.

### Ajustes decorrentes da integração com o frontend

#### Respostas HTTP de segurança — backend-mvp-v0.1.1

- [x] Reprodução da inconsistência nas respostas HTTP de segurança.
- [x] Identificação da alteração indevida de `403 Forbidden` para `401 Unauthorized`.
- [x] Implementação do tratamento direto de acesso negado.
- [x] Preservação das regras existentes de autenticação e autorização.
- [x] Implementação de testes de regressão com servidor HTTP real.
- [x] Validação completa dos 504 testes automatizados.
- [x] Validação operacional através do JAR executável.
- [x] Consolidação da documentação técnica.
- [x] Integração da correção à branch `main` pelo PR #41.
- [x] Validação pré-merge e pós-merge.
- [x] Publicação da tag `backend-mvp-v0.1.1`.

#### Codificação de senhas — backend-mvp-v0.1.2

- [x] Diagnóstico da incompatibilidade do limite BCrypt de 72 bytes com o contrato de cadastro.
- [x] Testes de regressão do encoder original e do endpoint de cadastro.
- [x] Introdução da dependência Bouncy Castle.
- [x] Implementação do Argon2id com compatibilidade legada BCrypt.
- [x] Preservação da política de senha, da sessão, do CSRF e da autorização.
- [x] Testes de cadastro, autenticação e persistência.
- [x] Validação completa dos 522 testes automatizados.
- [x] Validação operacional do JAR e medição local da latência de autenticação.
- [x] Limpeza dos recursos temporários.
- [x] Consolidação da documentação técnica.
- [x] Pull Request #42, CI e integração protegida à branch `main`.
- [x] Validação pós-merge.
- [x] Publicação da tag `backend-mvp-v0.1.2`.

#### Política de cookies de sessão — backend-mvp-v0.1.3

- [x] Diagnóstico da ausência do atributo SameSite explícito.
- [x] Testes de regressão com servidor HTTP real (RED).
- [x] Configuração nativa `server.servlet.session.cookie.same-site=lax` (GREEN).
- [x] Relocação da configuração específica de testes, sem duplicar a propriedade.
- [x] Preservação de HttpOnly, rotação e invalidação da sessão, CSRF e autorização.
- [x] Validação completa dos 524 testes automatizados.
- [x] Validação operacional do JAR e requisições HTTP reais.
- [x] Validação integrada com o frontend pelo Chrome DevTools.
- [x] Limpeza dos recursos temporários.
- [x] Revisão final consolidada da documentação técnica.
- [x] Pull Request #43, CI e integração protegida à branch `main`.
- [x] Validação pós-merge.
- [x] Publicação da tag `backend-mvp-v0.1.3`.

#### Papéis do usuário autenticado — backend-mvp-v0.1.4 (planejada)

- [x] Verificação do contrato de acesso e das autoridades efetivas.
- [x] Seis testes de integração do novo contrato (RED e GREEN).
- [x] Extensão do DTO `CurrentUserResponse` e do `AuthenticationController`.
- [x] Preservação do endpoint e do campo `username`.
- [x] Mapeamento determinístico dos papéis reconhecidos, sem novas consultas ao banco.
- [x] Regressão de autenticação, autorização, CSRF, cookies e cadastro.
- [x] Validação completa dos 530 testes automatizados.
- [x] Validação operacional do JAR com contas USER e ADMIN e endpoint administrativo real.
- [x] Remoção das contas temporárias de validação.
- [ ] Revisão final consolidada da documentação técnica.
- [ ] Pull Request, CI e integração protegida à branch `main`.
- [ ] Validação pós-merge.
- [ ] Publicação da tag `backend-mvp-v0.1.4`.

Esses ajustes preservam os marcos históricos `backend-mvp-v0.1.0`, `backend-mvp-v0.1.1`, `backend-mvp-v0.1.2` e `backend-mvp-v0.1.3`.

### Frontend

- [x] Definição da arquitetura da interface.
- [x] Criação do repositório independente.
- [x] Configuração da stack React, TypeScript e Vite.
- [x] Configuração das ferramentas de desenvolvimento.
- [x] Configuração dos testes automatizados e do CI.
- [x] Implementação da estrutura principal da aplicação.
- [x] Implementação dos design tokens.
- [x] Implementação dos componentes compartilhados de interface.
- [x] Implementação da infraestrutura compartilhada de comunicação HTTP.
- [x] Implementação da autenticação baseada em sessão.
- [x] Integração do gerenciamento de tokens CSRF.
- [x] Implementação dos fluxos de login, logout e recuperação do estado de autenticação.
- [x] Implementação do cadastro de usuários.
- [ ] Navegação protegida (`feature/protected-navigation`, iniciada na verificação do contrato e pausada até a consolidação de `backend-mvp-v0.1.4`).
- [ ] Interface de descoberta de obras.
- [ ] Interface de detalhes e leitura.
- [ ] Biblioteca pessoal e acompanhamento de leitura.
- [ ] Interface de publicação e gerenciamento de obras.
- [ ] Interface de moderação administrativa.
- [ ] Validação integrada dos fluxos do MVP.

A branch `feature/http-client` do frontend foi integrada através do Pull Request #9 em 12 de dezembro de 2026, com 146 testes automatizados aprovados e sucesso nas verificações pré-merge e pós-merge.

O merge correspondente está identificado pelo commit `28a8fba` no repositório do frontend.

A branch `feature/session-authentication` foi integrada pelo Pull Request #10, com merge commit `492103f` e 267 testes automatizados aprovados.

A branch `feature/user-registration` foi integrada pelo PR #11 em 24 de dezembro de 2026, com merge commit `04a9398`, 381 testes automatizados aprovados em 27 arquivos e CI pré-merge e pós-merge bem-sucedidas. A referência de integração utilizada foi `backend-mvp-v0.1.2`.

A quarta branch do M03 — HTTP and Authentication, `feature/protected-navigation`, foi criada em 26/12/2026 utilizando inicialmente `backend-mvp-v0.1.3`. Na verificação do contrato identificou-se a necessidade da extensão de papéis efetivos. A implementação do frontend permanece pausada até a publicação de `backend-mvp-v0.1.4`, quando serão retomados os fluxos de navegação protegida, acesso administrativo, destinos internos seguros após login e feedback de acesso negado.

O planejamento detalhado do frontend está disponível em seu [repositório independente](https://github.com/WardAndre/metopa-frontend).

As etapas futuras serão desenvolvidas incrementalmente, priorizando consistência, testes automatizados e a manutenção dos limites entre módulos.

## Documentação

A documentação técnica detalhada do backend é organizada nos seguintes arquivos:

| Documento | Conteúdo |
|-----------|----------|
| [API](docs/API.md) | Endpoints, payloads, autenticação, filtros, paginação, respostas HTTP, tratamento de erros e regras de acesso |
| [Arquitetura](docs/ARCHITECTURE.md) | Módulos, decisões arquiteturais, persistência, segurança, armazenamento, transações, consistência e reconciliação |
| [Testes](docs/TESTING.md) | Estratégia de testes, cobertura funcional, integração, rollback, concorrência, moderação, reconciliação, testes HTTP reais, ambiente isolado e CI |

O README apresenta a visão geral do projeto.

Os documentos técnicos detalham os contratos, as decisões arquiteturais e os cenários de validação.

As alterações que modificam comportamentos observáveis da API devem ser acompanhadas pela atualização da documentação correspondente.

A documentação específica do frontend permanece em seu próprio repositório.

## Desenvolvimento

O desenvolvimento é organizado em branches de funcionalidades, correções, refatorações e documentação.

Fluxo habitual:

```text
main
  ↓
feature/*, fix/*, refactor/* ou docs/*
  ↓
commit
  ↓
push
  ↓
pull request
  ↓
CI
  ↓
merge
  ↓
post-merge CI
```

As alterações são integradas à `main` por meio de Pull Requests, após a validação dos checks obrigatórios no GitHub Actions.

Após a integração, a branch principal é validada novamente pelo workflow de CI.

O desenvolvimento prioriza:

- Incrementos pequenos e coerentes.
- Commits e pushes regulares.
- Testes automatizados.
- Testes de regressão para correções.
- Validação operacional quando aplicável.
- Clareza das responsabilidades.
- Preservação dos limites entre módulos.
- Atualização da documentação técnica.
- Integração protegida à branch principal.
- Preservação dos marcos históricos do projeto.

### Marcos e referências de integração

Os marcos relevantes do backend são registrados através de tags Git anotadas.

Os marcos consolidados são:

| Tag | Commit | Descrição |
|-----|--------|-----------|
| `backend-mvp-v0.1.0` | `4bfc47e` | Conclusão do escopo funcional do backend MVP (495 testes) |
| `backend-mvp-v0.1.1` | `2c9134e` | Correção das respostas HTTP de segurança e referência de integração (504 testes) |
| `backend-mvp-v0.1.2` | `61c312a` | Codificação de senhas com Argon2id e compatibilidade BCrypt legada (522 testes) |
| `backend-mvp-v0.1.3` | `0f14fdf` | Política explícita SameSite=Lax para cookies de sessão (524 testes) |

A tag `backend-mvp-v0.1.0` foi criada em 29 de novembro de 2026, após a integração e validação do Pull Request #40.

Ela representa o backend com:

- Oito módulos funcionais.
- Dezoito migrations versionadas.
- 495 testes automatizados aprovados.
- Reconciliação de arquivos órfãos.
- Ambiente local de testes isolado.
- Integração contínua operacional.
- Branch principal protegida.

A tag `backend-mvp-v0.1.1` foi criada em 15 de dezembro de 2026, após integração e validação do Pull Request #41. A tag `backend-mvp-v0.1.2` foi criada e publicada em 22 de dezembro de 2026, após a integração e validação do Pull Request #42, com 522 testes aprovados.

A tag `backend-mvp-v0.1.3` foi criada e publicada em 26 de dezembro de 2026, após integração e validação do Pull Request #43, no merge commit `0f14fdf`. As branches da correção foram removidas após a integração.

A extensão dos papéis efetivos está sendo concluída na branch `feature/current-user-roles`, a partir de `0f14fdf`, com 530 testes aprovados localmente e validação operacional do JAR concluída. O commit de implementação e testes é `da2674e`. A tag `backend-mvp-v0.1.4` será criada somente após aprovação do Pull Request, integração à `main` e validação pós-merge; ainda não constitui referência publicada.

As alterações posteriores devem preservar as quatro referências históricas já publicadas.

Novos marcos de integração serão estabelecidos após a conclusão das respectivas alterações, aprovação do CI, integração à branch `main` e validação pós-merge.

O versionamento do backend e do frontend permanece independente.
