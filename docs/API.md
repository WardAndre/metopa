# Metopa — API HTTP

Documentação dos endpoints HTTP disponíveis no MVP do Metopa.

A API permite gerenciar contas, autenticação, obras, installments, páginas, biblioteca pessoal, progresso de leitura e moderação administrativa.

Este documento descreve os contratos implementados no backend. Os exemplos utilizam identificadores UUID e dados ilustrativos.

A API constitui a fronteira de integração entre o backend e o [Metopa Frontend](https://github.com/WardAndre/metopa-frontend), desenvolvido em um repositório independente.

A referência de integração `backend-mvp-v0.1.2` (commit `61c312a`, PR #42), consolidada em 22 de dezembro de 2026 com 522 testes aprovados, corrige a incompatibilidade entre a política de senhas do cadastro e o encoder original, mantendo os endpoints e os contratos HTTP então existentes.

A última referência de integração publicada é `backend-mvp-v0.1.3` (commit `0f14fdf`, PR #43), consolidada em 26 de dezembro de 2026 após a aprovação da CI pré-merge e pós-merge, com 524 testes aprovados. Essa versão estabelece explicitamente `SameSite=Lax` para `JSESSIONID`, sem alterar endpoints, payloads, status HTTP, exigências de CSRF ou regras de autorização. O comportamento foi confirmado no JAR executável e na integração com o frontend (commit `04a9398`, PR #11).

A branch `feature/current-user-roles`, criada a partir dessa referência, estende de forma aditiva o contrato de `GET /api/auth/me`: a resposta autenticada mantém `username` e acrescenta o campo `roles`, representando os papéis efetivos da autenticação atual. Em 26 de dezembro de 2026, a validação local confirmou 530 testes aprovados e a validação operacional do JAR confirmou o contrato com contas USER e ADMIN e a autorização de um endpoint administrativo real. O commit de implementação e testes é `da2674e`.

Este documento já descreve o contrato estendido implementado nessa branch. A publicação de `backend-mvp-v0.1.4` permanece planejada para após a integração protegida e validação pós-merge. As referências históricas `backend-mvp-v0.1.0`, `backend-mvp-v0.1.1`, `backend-mvp-v0.1.2` e `backend-mvp-v0.1.3` permanecem preservadas.

A reconciliação de arquivos órfãos é uma operação de manutenção executada por linha de comando (CLI), com o profile `reconciliation`. Não há endpoint HTTP para essa operação. As instruções de execução estão no [README](../README.md).

## Visão geral

URL base da aplicação local:

```text
http://localhost:8080
```

Os endpoints utilizam o prefixo `/api`.

A API distingue:

- operações públicas de leitura;
- operações públicas de criação de conta e autenticação;
- operações pessoais e de criação que exigem autenticação;
- operações sobre recursos que exigem a propriedade da obra;
- operações administrativas de moderação que exigem `ROLE_ADMIN`.

### Autenticação

O Metopa utiliza Spring Security com autenticação baseada em sessão HTTP.

A sessão é identificada pelo cookie `JSESSIONID`.

Endpoints protegidos exigem uma sessão autenticada.

O cliente deve preservar os cookies de sessão recebidos do servidor e enviá-los nas requisições subsequentes, conforme as regras de gerenciamento de cookies do cliente HTTP.

A existência de um cookie `JSESSIONID` não significa necessariamente que o usuário esteja autenticado. Sessões também podem ser estabelecidas durante operações anteriores ao login, como a obtenção do token CSRF.

O estado da autenticação deve ser consultado através de:

```http
GET /api/auth/me
```

As contas possuem os papéis:

| Papel persistido | Autoridades efetivas estabelecidas na autenticação |
|-----------------|---------------------------------------------------|
| `USER` | `ROLE_USER` |
| `ADMIN` | `ROLE_USER` e `ROLE_ADMIN` |

As operações de moderação administrativa exigem a autoridade `ROLE_ADMIN`. O registro público de usuários não concede privilégios administrativos.

O campo `roles` retornado em `GET /api/auth/me` representa os papéis públicos derivados das autoridades efetivas da autenticação atual. Os valores públicos são `USER` e `ADMIN`, sem o prefixo interno `ROLE_`. Uma conta administrativa autenticada normalmente apresenta ambos os papéis.

Para a representação completa da resposta, consulte [Consultar usuário autenticado](#14-consultar-usuário-autenticado). O backend permanece responsável por aplicar as regras de autorização, independentemente das decisões de navegação da interface.

### Cookie de sessão

A política do cookie `JSESSIONID` é declarada explicitamente na configuração principal do backend:

```properties
server.servlet.session.cookie.same-site=lax
```

Na emissão de uma nova sessão e na rotação do identificador durante a autenticação, o header HTTP observado no ambiente local possui os seguintes atributos:

```http
Set-Cookie: JSESSIONID=[REDACTED]; Path=/; HttpOnly; SameSite=Lax
```

| Atributo | Contrato observado no ambiente local |
|----------|-------------------------------------|
| `JSESSIONID` | Identificador opaco da sessão HTTP |
| `Path=/` | Caminho do cookie |
| `HttpOnly` | Cookie gerenciado pelo cliente HTTP, não acessível via JavaScript do frontend |
| `SameSite=Lax` | Política de envio de cookies entre sites declarada explicitamente |
| `Secure` | Não habilitado na configuração HTTP local validada; será avaliado com HTTPS na preparação para deployment |

O valor ilustrativo não representa um identificador de sessão real. O cliente não deve interpretar, expor ou armazenar manualmente o identificador em localStorage, sessionStorage ou outro mecanismo de persistência da aplicação.

A sessão anônima pode ser iniciada ao obter o token CSRF. Não é necessário que toda resposta, incluindo uma consulta anônima a `GET /api/auth/me`, emita um novo cookie. O cliente deve aceitar as atualizações de `Set-Cookie` e preservar o contexto de sessão associado às requisições.

O login válido rotaciona o identificador da sessão iniciada antes da autenticação; o logout válido invalida a sessão autenticada no servidor. A política SameSite complementa, mas não substitui, a proteção CSRF.

O comportamento foi validado com o proxy de desenvolvimento do Vite, em que o navegador acessa a API na mesma origem do frontend. Não se trata de validação de todas as topologias cross-site, nem de uma configuração definitiva de cookies de produção.

### Proteção CSRF

Operações que alteram estado exigem um token CSRF válido quando protegidas pela configuração de segurança.

Isso inclui operações públicas que não exigem autenticação prévia, como a criação de contas e o login.

O token pode ser obtido através de:

```http
GET /api/auth/csrf
```

O cliente deve:

1. obter as informações do token CSRF;
2. preservar o contexto de sessão associado ao token;
3. utilizar o header informado pela API;
4. enviar o token nas requisições protegidas;
5. obter um novo token após alterações no contexto de autenticação, antes de executar novas operações protegidas.

A autenticação por sessão não substitui a proteção CSRF.

Uma requisição sem token CSRF ou com token inválido pode ser rejeitada antes da avaliação das credenciais ou das demais regras de autorização.

Quando a proteção CSRF rejeita uma requisição, a resposta esperada é:

```http
403 Forbidden
```

A ausência de autenticação e a rejeição de um token CSRF são condições distintas.

### Identificadores

As principais entidades utilizam UUIDs:

- `userId`: usuário;
- `workId`: obra;
- `installmentId`: installment;
- `pageId`: página;
- `reportId`: denúncia de moderação.

Os identificadores relacionados ao usuário autenticado são obtidos internamente a partir da sessão, quando aplicável.

O cliente não deve informar o proprietário de uma obra ou de uma biblioteca.

Nas operações administrativas, o identificador do administrador é obtido a partir da identidade autenticada.

### Códigos HTTP

Os contratos utilizam, entre outros:

| Código | Significado |
|--------|-------------|
| `200 OK` | Operação bem-sucedida, incluindo consultas, login e logout |
| `201 Created` | Recurso criado |
| `204 No Content` | Operação concluída sem corpo de resposta |
| `400 Bad Request` | Dados ou parâmetros inválidos |
| `401 Unauthorized` | Autenticação necessária ou credenciais inválidas |
| `403 Forbidden` | Acesso negado ou rejeição pela proteção CSRF |
| `404 Not Found` | Recurso inexistente ou indisponível |
| `409 Conflict` | Conflito com uma regra de negócio ou transição inválida |

A indicação de possíveis respostas em cada endpoint não substitui todos os erros gerais que podem ocorrer durante o processamento HTTP.

Requisições protegidas podem ser rejeitadas pelos filtros de segurança antes de serem processadas pelo controller correspondente.

Em operações protegidas por CSRF, a ausência ou invalidade do token pode resultar em `403 Forbidden` mesmo quando o usuário também não está autenticado.

### Respostas de erro

A aplicação utiliza respostas HTTP apropriadas para falhas de validação, autenticação, autorização e regras de negócio.

Exceções de segurança tratadas pelos handlers do Spring Security utilizam respostas estruturadas com o tipo de conteúdo:

```text
application/problem+json
```

Alguns conflitos de domínio são representados utilizando `ProblemDetail`, compatível com o formato Problem Details.

Exemplo ilustrativo de conflito de domínio:

```json
{
  "type": "about:blank",
  "title": "Invalid moderation transition",
  "status": 409,
  "detail": "The requested moderation action is not allowed in the current state."
}
```

O conteúdo exato depende do tratamento de exceções associado à operação.

Os clientes devem considerar o status HTTP efetivamente recebido como referência principal para classificar a resposta.

Os campos estruturados do corpo complementam as informações fornecidas pelo status HTTP.

#### Respostas de segurança

As respostas produzidas pelos handlers de segurança incluem:

| Campo | Descrição |
|-------|-----------|
| `title` | Título resumido da falha |
| `status` | Código HTTP correspondente |
| `detail` | Descrição da falha |

Essas respostas não exigem a presença dos campos `type` ou `instance`.

Outras respostas de erro da aplicação podem apresentar campos adicionais.

#### Autenticação obrigatória

Uma tentativa de acesso a um recurso protegido sem autenticação pode retornar:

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

Essa resposta é produzida pelo `AuthenticationEntryPoint` quando a autenticação é necessária.

Exemplo:

```http
GET /api/auth/me
```

Sem uma sessão autenticada, o endpoint retorna `401 Unauthorized`.

#### Credenciais inválidas

Uma tentativa de login com token CSRF válido e credenciais inválidas retorna:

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

A mensagem não informa se o username existe nem qual credencial está incorreta.

#### Acesso negado

Uma requisição rejeitada pelo `AccessDeniedHandler`, incluindo falhas de proteção CSRF, retorna:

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

Essa resposta pode representar:

- ausência de token CSRF;
- token CSRF inválido;
- ausência de autorização suficiente para acessar um recurso protegido pelo Spring Security.

Regras de autorização avaliadas pelos serviços de domínio também podem retornar `403 Forbidden`, com o corpo definido pelo tratamento de exceções correspondente.

Portanto, nem toda resposta `403 Forbidden` possui necessariamente o mesmo corpo.

#### Diferenciação entre `401` e `403`

| Cenário | Status | Título da resposta de segurança |
|---------|--------|---------------------------------|
| Recurso protegido sem autenticação | `401` | `Authentication required` |
| Login com CSRF válido e credenciais inválidas | `401` | `Authentication failed` |
| Login sem CSRF | `403` | `Access denied` |
| Login com CSRF inválido | `403` | `Access denied` |
| Logout sem CSRF | `403` | `Access denied` |
| Usuário autenticado sem autoridade exigida pelo Spring Security | `403` | `Access denied` |

O cliente não deve interpretar automaticamente toda resposta `403 Forbidden` como indicação de que a sessão foi encerrada.

A aplicação não disponibiliza, nesse contrato, um código de erro específico para distinguir todas as causas possíveis de acesso negado.

O contexto da requisição e, quando necessário, a consulta a `GET /api/auth/me` podem ser utilizados para determinar o estado atual da autenticação.

#### Preservação das respostas de segurança

Durante a integração real com o frontend, foi identificada uma inconsistência em que uma requisição de login sem proteção CSRF válida era inicialmente rejeitada com `403 Forbidden`, mas o processamento interno de `/error` resultava em `401 Unauthorized`.

O tratamento direto implementado através de `AccessDeniedHandler` preserva o status original da rejeição.

A proteção CSRF permanece habilitada.

O endpoint `/error` não foi tornado publicamente acessível.

As regras existentes de autenticação e autorização permanecem inalteradas.

---

## 1. Identity — Contas e autenticação

### 1.1. Criar conta

```http
POST /api/users
```

Cria uma conta de usuário.

Não requer sessão previamente autenticada, mas exige token CSRF válido.

A requisição utiliza:

```text
Content-Type: application/json
```

Exemplo:

```json
{
  "username": "reader",
  "email": "reader@example.com",
  "displayName": "Metopa Reader",
  "password": "StrongPassword123!"
}
```

Regras:

- `username`, `email`, `displayName` e `password` são obrigatórios e devem atender às validações da aplicação;
- username e e-mail são normalizados com trim e conversão para minúsculas;
- display name é normalizado com trim;
- username e e-mail devem ser únicos;
- o UUID da conta é gerado pelo domínio;
- novas senhas são armazenadas como hashes Argon2id, nunca em texto puro;
- novas contas recebem o papel regular `USER`;
- o registro público não permite solicitar o papel `ADMIN`.

#### Validação dos campos

| Campo | Regra |
|-------|-------|
| `username` | Não vazio nem composto exclusivamente por espaços em branco; comprimento de 3 a 50 |
| `email` | Não vazio nem composto exclusivamente por espaços em branco; formato de e-mail válido; comprimento máximo de 254 |
| `displayName` | Não vazio nem composto exclusivamente por espaços em branco; comprimento máximo de 100 |
| `password` | Não vazio nem composto exclusivamente por espaços em branco; comprimento de 12 a 128 |

Os limites correspondem às validações de `CreateUserCommand`, após a normalização aplicável aos campos de identificação.

#### Política de senha

O contrato de cadastro utiliza `@NotBlank` e `@Size(min = 12, max = 128)` para o campo `password`. O comprimento é avaliado em unidades de código UTF-16, conforme `String.length()` em Java, inclusive os limites de 12 e 128. Não corresponde ao número de bytes UTF-8 nem necessariamente ao número de pontos de código Unicode ou grafemas.

A senha não sofre trim, conversão para minúsculas, normalização Unicode ou truncamento pela aplicação. Espaços iniciais e finais fazem parte de uma senha válida, desde que ela satisfaça as validações. Não há exigência adicional de letras maiúsculas, dígitos ou símbolos no contrato atual.

O encoder anterior utilizado para novos cadastros era BCrypt, que rejeitava entradas superiores a 72 bytes. A correção adota Argon2id e preserva integralmente o contrato existente. O limite de 72 bytes não deve ser reproduzido como validação do cadastro no frontend.

Exemplos de entradas verificadas:

| Entrada | Comprimento Java | Bytes UTF-8 | Resultado de cadastro, com os demais dados válidos |
|---------|-----------------:|------------:|----------------------------------------------------|
| 11 caracteres ASCII | 11 | 11 | `400 Bad Request` |
| 12 caracteres ASCII | 12 | 12 | `201 Created` |
| 128 caracteres ASCII | 128 | 128 | `201 Created` |
| 128 ocorrências de `é` (U+00E9) | 128 | 256 | `201 Created` |
| 129 caracteres ASCII | 129 | 129 | `400 Bad Request` |

A aplicação preserva a representação original da senha mesmo quando duas entradas visualmente semelhantes possuem representações Unicode diferentes. O cliente deve enviar exatamente a senha fornecida pelo usuário, sem transformações.

Os hashes BCrypt existentes continuam válidos para autenticação; os novos hashes utilizam Argon2id. O algoritmo, seus parâmetros e o hash são detalhes internos do backend e não fazem parte do payload público.

#### Respostas

Resposta de sucesso:

```http
201 Created
Content-Type: application/json
```

```json
{
  "id": "7cf3eb23-40c9-49cb-92e7-93c8e509e6bd"
}
```

O corpo contém somente o identificador da conta criada, não a senha nem o hash. O cadastro não deve ser interpretado como confirmação de que o usuário está autenticado; o fluxo de autenticação continua utilizando o endpoint de login e a consulta de sessão.

Possíveis respostas:

```text
400 → dados inválidos, incluindo senha fora dos limites de comprimento
403 → token CSRF ausente ou inválido
409 → username ou e-mail já utilizado
```

Os erros de validação mantêm o tratamento estruturado existente. Uma senha válida no contrato de cadastro não deve ser rejeitada apenas por possuir mais de 72 bytes em UTF-8. As regras existentes de unicidade e de proteção CSRF continuam aplicáveis.

### 1.2. Obter token CSRF

```http
GET /api/auth/csrf
```

Obtém as informações necessárias para o envio do token CSRF em requisições protegidas.

Não requer sessão previamente autenticada.

Resposta de sucesso:

```http
200 OK
```

As informações retornadas incluem:

| Campo | Descrição |
|-------|-----------|
| `headerName` | Nome do header que deve transportar o token |
| `parameterName` | Nome do parâmetro CSRF informado pelo servidor |
| `token` | Valor do token CSRF |

Exemplo ilustrativo dos campos necessários ao cliente:

```json
{
  "headerName": "X-CSRF-TOKEN",
  "parameterName": "_csrf",
  "token": "generated-csrf-token"
}
```

O valor apresentado é ilustrativo. O cliente deve utilizar o token efetivamente retornado pelo servidor.

O header utilizado deve corresponder ao informado pela API.

O cliente não deve assumir que um token obtido em uma sessão permanece válido em outra.

Após o login ou logout, um novo token deve ser obtido quando necessário para operações protegidas subsequentes.

A obtenção do token CSRF não autentica o usuário. Caso uma nova sessão seja estabelecida nessa requisição, o servidor emite `JSESSIONID` com HttpOnly e SameSite=Lax.

O cliente deve manter o cookie associado ao token. A existência de uma sessão anterior pode fazer com que não haja um novo header `Set-Cookie` na resposta.

### 1.3. Login

```http
POST /api/auth/login
```

Não requer sessão previamente autenticada.

Requer token CSRF válido.

A requisição utiliza:

```text
Content-Type: application/x-www-form-urlencoded
```

Campos:

| Campo | Descrição |
|-------|-----------|
| `username` | Nome de usuário |
| `password` | Senha original da conta, sem transformações |

O cliente deve realizar a codificação correta do formulário em UTF-8 e preservar integralmente a senha, inclusive espaços iniciais e finais e caracteres multibyte. A política de comprimento do cadastro não deve ser utilizada para alterar o valor enviado no login.

A verificação de credenciais ocorre internamente de acordo com o identificador do encoder armazenado: Argon2id para as novas contas ou BCrypt para contas legadas. O contrato de login permanece o mesmo; não há necessidade de redefinir senhas legadas nem informar o algoritmo na requisição. A autenticação bem-sucedida de uma conta BCrypt não modifica o hash legado nesta entrega.

Exemplo ilustrativo do corpo:

```text
username=reader&password=StrongPassword123%21
```

O token CSRF deve ser enviado através do header informado por `GET /api/auth/csrf`, preservando o contexto de sessão correspondente.

Após autenticação bem-sucedida, o servidor estabelece o contexto de segurança autenticado associado à sessão HTTP identificada pelo cookie `JSESSIONID`.

No fluxo de login com uma sessão anônima existente, o identificador da sessão é rotacionado. O cliente deve aceitar o novo cookie retornado pelo servidor, sem reutilizar o identificador anterior.

A rotação mantém os atributos HttpOnly e SameSite=Lax. O acesso a recursos protegidos utilizando o identificador anterior foi rejeitado com `401 Unauthorized` na validação operacional.

As autoridades de acesso utilizadas pelo Spring Security são derivadas do papel associado à conta autenticada. O login não retorna os papéis no corpo da resposta; o cliente consulta a representação da autenticação atual em `GET /api/auth/me`.

Resposta de sucesso, com exemplo de cookie após a rotação em ambiente HTTP local:

```http
200 OK
Set-Cookie: JSESSIONID=[REDACTED]; Path=/; HttpOnly; SameSite=Lax
```

O sucesso do login não depende de um corpo JSON contendo os dados do usuário.

Para obter os dados da identidade autenticada, utilize:

```http
GET /api/auth/me
```

Possíveis respostas:

```text
401 → credenciais inválidas, quando a validação CSRF é bem-sucedida
403 → token CSRF ausente ou inválido
```

Exemplo de falha de autenticação:

```json
{
  "title": "Authentication failed",
  "status": 401,
  "detail": "Invalid username or password."
}
```

Exemplo de falha de proteção CSRF:

```json
{
  "title": "Access denied",
  "status": 403,
  "detail": "Access to this resource is denied."
}
```

As mensagens de falha de autenticação não revelam se determinado username existe.

Uma tentativa de login rejeitada pela proteção CSRF não estabelece autenticação bem-sucedida.

Quando o token CSRF está ausente ou é inválido, as credenciais podem não chegar a ser avaliadas.

O cliente deve obter um novo token CSRF após a autenticação bem-sucedida, antes de executar outra operação protegida.

### 1.4. Consultar usuário autenticado

```http
GET /api/auth/me
```

Requer sessão autenticada.

Permite consultar a identidade e os papéis efetivos associados à autenticação atual. O endpoint é de leitura e não requer corpo de requisição, parâmetros de consulta ou token CSRF.

#### Resposta de sucesso

```http
200 OK
Content-Type: application/json
```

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

| Campo | Tipo JSON | Obrigatório na resposta 200 | Descrição |
|-------|-----------|-----------------------------|-----------|
| `username` | String | Sim | Nome da identidade autenticada, obtido de `Authentication.getName()` |
| `roles` | Array de strings | Sim | Papéis públicos reconhecidos presentes nas autoridades da autenticação atual |

O campo `username` preserva a representação anterior. A inclusão de `roles` é uma extensão aditiva da resposta bem-sucedida, não uma mudança no endpoint ou no mecanismo de autenticação.

#### Representação de roles

Os valores públicos reconhecidos são:

| Autoridade interna do Spring Security | Papel público |
|--------------------------------------|---------------|
| `ROLE_USER` | `USER` |
| `ROLE_ADMIN` | `ADMIN` |

O contrato de `roles` estabelece:

- array JSON sempre presente, não nulo, na resposta de sucesso;
- somente valores públicos `USER` e `ADMIN`, sensíveis a maiúsculas e minúsculas;
- nenhum prefixo `ROLE_`;
- ausência de duplicidades e ordenação determinística: `USER` antes de `ADMIN` quando ambos existem;
- somente papéis correspondentes às autoridades reconhecidas da autenticação atual; não são inferidos papéis ausentes;
- autoridades desconhecidas ou que não correspondam aos valores reconhecidos não integram a resposta;
- array vazio quando não houver autoridades reconhecidas.

O `IdentityUserDetailsService` estabelece `ROLE_USER` para uma conta regular e `ROLE_USER` e `ROLE_ADMIN` para uma conta ADMIN. O controller não deriva papéis a partir do nome de usuário, do cookie, de dados enviados pelo cliente ou de uma nova consulta ao banco. O campo corresponde às autoridades da autenticação atual, não necessariamente ao estado persistido da conta depois de uma alteração externa ao contexto da sessão.

Os testes de mapeamento incluem autenticações sintéticas: se apenas `ROLE_ADMIN` estiver presente, o resultado é `["ADMIN"]`; se apenas autoridades desconhecidas estiverem presentes, o resultado é `[]`. Esses cenários não constituem novos tipos de contas do Metopa, e um array vazio em uma resposta 200 não significa ausência de autenticação.

Não há neste contrato gerenciamento de papéis, alteração de autoridades de uma sessão existente, atualização automática do contexto autenticado por mudanças no banco ou exposição de credenciais, hashes ou identificadores de sessão.

#### Resposta sem autenticação

```http
401 Unauthorized
Content-Type: application/problem+json
```

```json
{
  "title": "Authentication required",
  "status": 401,
  "detail": "Authentication is required to access this resource."
}
```

A resposta de erro mantém o contrato anterior e não inclui `username` nem `roles`.

#### Uso do contrato

O cliente deve utilizar esse endpoint para verificar o estado efetivo da autenticação e obter os papéis reconhecidos para navegação e apresentação. A presença de `JSESSIONID` não substitui essa verificação. Um identificador anterior à rotação no login ou invalidado após o logout não permite recuperar a autenticação anterior.

A API não concede permissões a partir do campo JSON retornado. A autorização é verificada no backend para cada requisição protegida, incluindo a exigência de `ROLE_ADMIN` nos endpoints administrativos. O frontend não deve enviar `roles` como prova de autorização nem inferir autoridade administrativa pela presença de uma sessão autenticada.

### 1.5. Logout

```http
POST /api/auth/logout
```

Encerra a sessão autenticada atual.

Requer token CSRF válido.

O logout bem-sucedido invalida a sessão atual e encerra o contexto de autenticação.

O cliente não deve exigir a remoção imediata do cookie do armazenamento do navegador como critério de sucesso. A sessão pode estar invalidada no servidor mesmo que um identificador permaneça armazenado. A consulta subsequente ao usuário autenticado verifica o estado efetivo da sessão.

Resposta de sucesso:

```http
200 OK
```

O cliente não deve depender de um corpo JSON para identificar o sucesso da operação.

Uma consulta subsequente ao usuário autenticado:

```http
GET /api/auth/me
```

Retorna:

```http
401 Unauthorized
```

Enquanto não houver uma nova autenticação bem-sucedida.

Uma tentativa de logout sem token CSRF válido retorna:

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

A rejeição da requisição de logout pela proteção CSRF não invalida, por si só, uma sessão autenticada existente.

Portanto, o cliente não deve assumir que um logout rejeitado com `403 Forbidden` encerrou a sessão.

Após o logout bem-sucedido, o cliente deve descartar o token CSRF anteriormente associado ao contexto autenticado e obter um novo token antes da próxima operação protegida.

### 1.6. Fluxo de integração da autenticação

O fluxo esperado de integração é:

```text
GET /api/auth/csrf
        ↓
Obter token e preservar cookies
        ↓
POST /api/auth/login
        ↓
200 OK + rotação do JSESSIONID
        ↓
Preservar o novo cookie (HttpOnly; SameSite=Lax)
        ↓
GET /api/auth/me
        ↓
200 OK + username + roles
        ↓
GET /api/auth/csrf
        ↓
Obter token para o contexto autenticado
        ↓
Operações autenticadas
        ↓
POST /api/auth/logout
        ↓
200 OK + invalidação da sessão no servidor
        ↓
GET /api/auth/me
        ↓
401 Unauthorized
```

O cliente é responsável por:

- preservar corretamente os cookies de sessão, aceitando o novo identificador após o login;
- não utilizar o cookie como substituto da consulta ao estado autenticado;
- recuperar `username` e `roles` pelo contrato de consulta da autenticação atual;
- utilizar os papéis retornados somente para navegação e apresentação, sem substituir as verificações do backend;
- utilizar o formato de requisição esperado por cada endpoint;
- obter e enviar o token CSRF nas operações protegidas;
- atualizar o token após mudanças no contexto de autenticação;
- diferenciar falhas de autenticação e acesso negado;
- não assumir que uma operação rejeitada foi concluída;
- tratar respostas de sucesso sem corpo quando aplicável.

O backend permanece responsável pela validação efetiva da autenticação, da autorização e da proteção CSRF.

A interface do frontend não substitui essas verificações.

---

## 2. Catalog — Obras

### 2.1. Criar obra

```http
POST /api/works
```

Requer usuário autenticado e token CSRF válido.

Exemplo:

```json
{
  "title": "Metopa Origins",
  "description": "A science fiction graphic novel.",
  "type": "GRAPHIC_NOVEL",
  "readingDirection": "LEFT_TO_RIGHT",
  "presentationMode": "SINGLE_PAGE",
  "genres": [
    "SCI_FI",
    "ADVENTURE"
  ]
}
```

O proprietário da obra não é informado pelo cliente. O Metopa determina o `ownerId` a partir do usuário autenticado.

O campo `genres` é opcional. Quando omitido, a obra é criada sem gêneros associados.

Valores disponíveis:

```text
ACTION
ADVENTURE
COMEDY
DRAMA
FANTASY
HORROR
MYSTERY
ROMANCE
SCI_FI
SLICE_OF_LIFE
THRILLER
```

Valores duplicados não representam gêneros adicionais, pois o domínio mantém os gêneros da obra como um conjunto.

Novas obras possuem inicialmente visibilidade `PUBLIC`.

A visibilidade pública não significa que uma obra sem conteúdo publicado já esteja disponível na descoberta. A publicação de installments continua sendo necessária.

Resposta de sucesso:

```http
201 Created
```

Exemplo:

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000"
}
```

### 2.2. Atualizar metadados da obra

```http
PUT /api/works/{workId}
```

Requer usuário autenticado e token CSRF válido.

Somente o proprietário pode atualizar os metadados da obra.

A operação utiliza `PUT`: a requisição representa o novo estado completo dos metadados editáveis.

Exemplo:

```json
{
  "title": "Metopa Origins Revised",
  "description": "Updated description.",
  "type": "GRAPHIC_NOVEL",
  "readingDirection": "LEFT_TO_RIGHT",
  "presentationMode": "SINGLE_PAGE",
  "genres": [
    "SCI_FI",
    "ADVENTURE"
  ]
}
```

Campos editáveis:

```text
title
description
type
readingDirection
presentationMode
genres
```

Regras:

- `title`, `type`, `readingDirection` e `presentationMode` são obrigatórios;
- `description` pode ser omitida ou informada em branco;
- uma descrição vazia é normalizada para ausência de descrição;
- `genres` pode ser omitido, deixando a obra sem gêneros;
- os gêneros anteriores são substituídos pelo conjunto informado;
- título e descrição são normalizados antes da persistência.

O identificador da obra, o proprietário, a capa, a data de criação e a visibilidade não são modificados por esse endpoint.

A atualização utiliza bloqueio pessimista sobre a obra para coordenar alterações concorrentes de metadados e capas.

Resposta de sucesso:

```http
204 No Content
```

Possíveis respostas:

```text
400 → metadados inválidos
401 → usuário não autenticado
403 → CSRF ausente, inválido ou usuário não é proprietário
404 → obra não encontrada
```

### 2.3. Listar obras do criador

```http
GET /api/me/works
```

Requer sessão autenticada.

Retorna as obras pertencentes ao usuário autenticado, independentemente da existência de conteúdo publicado.

O cliente não informa `userId`.

Exemplo:

```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "title": "Metopa Origins",
    "type": "GRAPHIC_NOVEL",
    "genres": [
      "SCI_FI",
      "ADVENTURE"
    ],
    "hasCover": true
  }
]
```

A listagem pode incluir:

- obras sem installments;
- obras com apenas installments `DRAFT`;
- obras com conteúdo publicado.

A consulta de gerenciamento do criador é independente da descoberta pública.

Uma restrição de visibilidade impede o acesso público, mas não exclui o registro da obra do catálogo.

Somente obras pertencentes ao usuário autenticado são retornadas.

A ordenação considera as obras atualizadas mais recentemente primeiro.

A ordem dos elementos de `genres` não faz parte do contrato.

Uma listagem vazia retorna:

```json
[]
```

### 2.4. Consultar obra para o criador

```http
GET /api/me/works/{workId}
```

Requer sessão autenticada.

Retorna os metadados completos de uma obra pertencente ao usuário autenticado.

A consulta permite obras sem installments ou com apenas conteúdo `DRAFT`.

Exemplo:

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "title": "Metopa Origins",
  "description": "A science fiction graphic novel.",
  "type": "GRAPHIC_NOVEL",
  "readingDirection": "LEFT_TO_RIGHT",
  "presentationMode": "SINGLE_PAGE",
  "genres": [
    "SCI_FI",
    "ADVENTURE"
  ],
  "hasCover": true
}
```

O `storageKey` da capa não é exposto.

A ordem dos gêneros não representa informação semântica.

Quando uma capa é removida, `hasCover` passa a ser `false`.

Possíveis respostas:

```text
401 → usuário não autenticado
403 → usuário não é proprietário
404 → obra não encontrada
```

Diferença entre as consultas:

```text
GET /api/works/{workId}
→ visão pública
→ requer conteúdo publicado e visibilidade PUBLIC

GET /api/me/works/{workId}
→ visão do proprietário
→ independe do estado de publicação
```

### 2.5. Definir capa da obra

```http
PUT /api/works/{workId}/cover
```

Requer usuário autenticado e token CSRF válido.

Somente o proprietário da obra pode definir ou substituir sua capa.

A requisição utiliza:

```text
Content-Type: multipart/form-data
```

Campo:

```text
file → arquivo da capa
```

O cliente não informa o caminho físico ou o `storageKey`.

A chave de armazenamento é gerada internamente através do módulo `media`.

Quando uma capa existente é substituída:

1. o backend adquire um bloqueio pessimista na linha da obra;
2. a propriedade da obra é validada;
3. o serviço adquire um advisory lock compartilhado, vinculado à transação PostgreSQL, através de `StorageOperationGuard`;
4. o novo arquivo é armazenado através de `BinaryStorage`;
5. a nova referência é persistida no PostgreSQL;
6. após o commit, o arquivo da capa anterior é removido.

Se a transação sofrer rollback, a referência anterior permanece preservada e o novo arquivo é removido através de compensação transacional.

Quando a obra ainda não possui capa, o novo arquivo é preservado após a confirmação da transação.

Resposta de sucesso:

```http
204 No Content
```

Possíveis respostas:

```text
401 → usuário não autenticado
403 → CSRF ausente, inválido ou usuário não é proprietário
404 → obra não encontrada
```

A coordenação transacional não representa uma transação distribuída entre PostgreSQL e filesystem.

### 2.6. Remover capa da obra

```http
DELETE /api/works/{workId}/cover
```

Requer usuário autenticado e token CSRF válido.

Somente o proprietário da obra pode remover sua capa.

A operação remove a referência da capa no PostgreSQL e agenda a exclusão do arquivo físico para depois da confirmação da transação.

O cliente não precisa informar o `storageKey` ou qualquer identificador do arquivo.

Quando a obra possui uma capa:

1. o backend localiza e bloqueia a obra utilizando `PESSIMISTIC_WRITE`;
2. a propriedade da obra é validada;
3. os campos `coverStorageKey` e `coverContentType` são removidos;
4. a alteração é persistida na transação PostgreSQL;
5. após o commit, o arquivo físico é excluído através de `BinaryStorage`.

Se ocorrer rollback, a referência anterior e o arquivo permanecem preservados.

A operação é **idempotente**.

Quando a obra existe, mas não possui capa, a remoção continua sendo considerada bem-sucedida.

Resposta de sucesso:

```http
204 No Content
```

Possíveis respostas:

```text
401 → usuário não autenticado
403 → CSRF ausente, inválido ou usuário não é proprietário
404 → obra não encontrada
```

A remoção da capa não exclui a obra, seus metadados, installments ou páginas.

Após uma remoção confirmada:

- `hasCover` passa a ser `false`;
- a leitura da capa pelo criador deixa de disponibilizar o arquivo;
- a leitura pública da capa deixa de disponibilizar o arquivo;
- `coverUrl` passa a ser `null` nas representações públicas.

A exclusão física utiliza `TransactionSynchronization.afterCommit()`.

Como PostgreSQL e filesystem não compartilham uma transação atômica, falhas na limpeza após o commit podem deixar arquivos órfãos.

### 2.7. Ler capa para o criador

```http
GET /api/me/works/{workId}/cover
```

Requer sessão autenticada.

Retorna diretamente o conteúdo binário da capa quando o usuário é proprietário da obra.

A leitura pelo criador independe da existência de conteúdo publicado.

A propriedade da obra é validada antes do acesso ao armazenamento binário.

Exemplo:

```text
HTTP/1.1 200 OK
Content-Type: image/webp

<conteúdo binário da capa>
```

O `storageKey` não é exposto.

Possíveis respostas:

```text
401 → usuário não autenticado
403 → usuário não é proprietário
404 → obra ou capa não encontrada
```

### 2.8. Ler capa publicamente

```http
GET /api/works/{workId}/cover
```

Endpoint público.

Retorna os bytes da capa com seu `Content-Type`.

A capa somente é disponibilizada publicamente quando:

- a obra possui uma capa;
- a obra possui pelo menos um installment publicado;
- a visibilidade da obra é `PUBLIC`.

Exemplo:

```text
HTTP/1.1 200 OK
Content-Type: image/webp
```

Possível resposta:

```text
404 → capa não disponível
```

A restrição administrativa de uma obra também torna sua capa indisponível publicamente.

O `storageKey` não é exposto.

### 2.9. Excluir obra

```http
DELETE /api/works/{workId}
```

Requer sessão autenticada e token CSRF válido.

Somente o proprietário pode excluir a obra. O cliente não informa `ownerId` nem referências de arquivos.

A exclusão é permitida **somente quando a obra não possui installments**, independentemente de estarem em `DRAFT` ou `PUBLISHED`.

Não existe exclusão em cascata de installments ou páginas por essa operação.

Quando a operação é permitida:

1. o backend localiza e bloqueia a obra utilizando `PESSIMISTIC_WRITE`;
2. a propriedade da obra é validada antes de consultar os installments;
3. o módulo `catalog` consulta o contrato `WorkDeletionGuard`, implementado pelo módulo `publication`;
4. se houver qualquer installment, a operação é rejeitada;
5. se não houver installments, o registro é removido na transação PostgreSQL;
6. as associações de gêneros, entradas de biblioteca e progresso são removidas conforme as constraints do banco;
7. quando existe capa, o arquivo físico é removido somente após o commit.

Se ocorrer rollback, a obra, suas referências e o arquivo da capa permanecem preservados.

Restrições:

- obras sem installments podem ser excluídas;
- obras com installments `DRAFT` não podem ser excluídas;
- obras com installments `PUBLISHED` não podem ser excluídas;
- a existência de capa ou gêneros não impede a exclusão;
- o proprietário deve ser validado antes da consulta aos installments.

A migration `V10__add_work_reference_constraints.sql` reforça essas regras diretamente no PostgreSQL.

A relação `installment.work_id` utiliza `ON DELETE RESTRICT`, impedindo que obras com installments sejam excluídas por operações SQL diretas.

Resposta de sucesso:

```http
204 No Content
```

Possíveis respostas:

```text
401 → usuário não autenticado
403 → CSRF ausente, inválido ou usuário não é proprietário
404 → obra não encontrada
409 → obra possui installments DRAFT ou PUBLISHED
```

Quando a obra possui installments, a aplicação retorna `409 Conflict` com `ProblemDetail`.

A operação não retorna necessariamente o mesmo status HTTP quando repetida.

Após uma exclusão bem-sucedida, uma nova tentativa com o mesmo `workId` retorna `404 Not Found`, sem produzir um novo efeito sobre a obra já removida.

A exclusão da obra e a criação de installments utilizam bloqueio pessimista sobre a mesma entidade `Work`.

O objetivo é impedir que uma exclusão e uma criação concorrentes produzam registros inconsistentes.

A exclusão física da capa ocorre após commit e não constitui uma transação distribuída com o PostgreSQL.

---

## 3. Publication — Installments

### 3.1. Criar installment

```http
POST /api/works/{workId}/installments
```

Requer usuário autenticado e token CSRF válido.

O usuário deve ser proprietário da obra.

Exemplo:

```json
{
  "type": "CHAPTER",
  "number": 1,
  "title": "The Beginning"
}
```

Tipos disponíveis:

```text
CHAPTER
ISSUE
EPISODE
STRIP
```

O installment é criado inicialmente com status `DRAFT`.

A combinação de tipo e número deve ser única dentro da obra.

A criação ocorre dentro de uma transação e adquire bloqueio pessimista na linha da obra.

Essa coordenação impede condições de corrida com a exclusão concorrente da mesma obra.

### 3.2. Listar installments para o criador

```http
GET /api/me/works/{workId}/installments
```

Requer sessão autenticada e propriedade da obra.

Retorna installments `DRAFT` e `PUBLISHED`.

Exemplo:

```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440001",
    "type": "CHAPTER",
    "number": 1,
    "title": "Chapter One",
    "status": "PUBLISHED"
  },
  {
    "id": "550e8400-e29b-41d4-a716-446655440002",
    "type": "CHAPTER",
    "number": 2,
    "title": "Chapter Two",
    "status": "DRAFT"
  }
]
```

Os installments são ordenados por número crescente e, em caso de empate, pela data de criação.

Uma obra sem installments retorna:

```json
[]
```

Possíveis respostas:

```text
401 → usuário não autenticado
403 → usuário não é proprietário
404 → obra não encontrada
```

A consulta de gerenciamento do criador inclui drafts, diferentemente da leitura pública.

### 3.3. Consultar installment para o criador

```http
GET /api/me/installments/{installmentId}
```

Requer sessão autenticada.

Permite ao proprietário consultar installments `DRAFT` e `PUBLISHED`, incluindo suas páginas.

Exemplo:

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440001",
  "workId": "550e8400-e29b-41d4-a716-446655440000",
  "type": "CHAPTER",
  "number": 1,
  "title": "Chapter One",
  "status": "DRAFT",
  "pages": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440002",
      "number": 1,
      "contentType": "image/jpeg"
    }
  ]
}
```

As páginas são ordenadas por número crescente.

O `storageKey` não é exposto.

Possíveis respostas:

```text
401 → usuário não autenticado
403 → usuário não é proprietário
404 → installment não encontrado
```

### 3.4. Atualizar metadados do installment

```http
PUT /api/installments/{installmentId}
```

Requer sessão autenticada, token CSRF válido e propriedade da obra.

A atualização é permitida somente enquanto o installment estiver em estado `DRAFT`.

Exemplo:

```json
{
  "type": "ISSUE",
  "number": 2,
  "title": "Issue Two"
}
```

Campos editáveis:

```text
type
number
title
```

Regras:

- `type` é obrigatório;
- `number` deve ser maior que zero;
- `title` é opcional;
- espaços nas extremidades do título são removidos;
- título vazio é normalizado para ausência de título;
- a combinação de tipo e número deve ser única;
- alterar apenas o título não causa conflito com o próprio installment.

O identificador, a obra associada, o status e a data de criação não são modificados.

Resposta de sucesso:

```http
204 No Content
```

Possíveis respostas:

```text
400 → campos inválidos
401 → usuário não autenticado
403 → CSRF ausente, inválido ou usuário não é proprietário
404 → installment não encontrado
409 → combinação de tipo e número duplicada
409 → installment já publicado
```

### 3.5. Excluir installment em draft

```http
DELETE /api/installments/{installmentId}
```

Requer sessão autenticada, token CSRF válido e propriedade da obra.

A exclusão é permitida somente para installments `DRAFT`, inclusive quando não possuem páginas.

Installments `PUBLISHED` não podem ser excluídos.

Quando a operação é válida:

1. o backend adquire bloqueio pessimista na linha do installment;
2. a propriedade da obra é validada;
3. as referências dos arquivos são coletadas;
4. o installment é removido no PostgreSQL;
5. os registros das páginas são excluídos por `ON DELETE CASCADE`;
6. após o commit, os arquivos físicos são removidos através de `BinaryStorage`.

Se ocorrer rollback, os registros e arquivos existentes permanecem preservados.

Resposta de sucesso:

```http
204 No Content
```

Possíveis respostas:

```text
401 → usuário não autenticado
403 → CSRF ausente, inválido ou usuário não é proprietário
404 → installment não encontrado
409 → installment publicado
```

A autorização é verificada antes de revelar o estado de publicação.

A limpeza física posterior ao commit não é uma operação distribuída com o PostgreSQL.

### 3.6. Publicar installment

```http
POST /api/installments/{installmentId}/publish
```

Requer usuário autenticado e token CSRF válido.

Regras:

- o usuário deve ser proprietário da obra;
- o installment deve estar em estado `DRAFT`;
- o installment deve possuir pelo menos uma página.

Resposta de sucesso:

```http
204 No Content
```

Após a publicação, o status passa para `PUBLISHED`.

Installments publicados permanecem imutáveis no MVP.

A publicação de um installment não altera automaticamente a visibilidade administrativa da obra.

Uma obra `RESTRICTED` continua indisponível para leitura pública mesmo que possua installments publicados.

### 3.7. Consultar installment publicado

```http
GET /api/installments/{installmentId}
```

Endpoint público.

Retorna somente installments com status `PUBLISHED` pertencentes a obras com visibilidade `PUBLIC`.

Exemplo:

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440001",
  "workId": "550e8400-e29b-41d4-a716-446655440000",
  "type": "CHAPTER",
  "number": 1,
  "title": "The Beginning",
  "pages": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440002",
      "number": 1,
      "contentType": "image/jpeg"
    }
  ]
}
```

As páginas são retornadas em ordem de leitura.

Installments `DRAFT` são tratados como não encontrados.

Installments de obras `RESTRICTED` também não são disponibilizados publicamente.

A resposta pública não expõe o status nem o `storageKey`.

---

## 4. Publication — Páginas

### 4.1. Adicionar página

```http
POST /api/installments/{installmentId}/pages
```

Requer sessão autenticada, token CSRF válido e propriedade da obra.

A requisição utiliza:

```text
Content-Type: multipart/form-data
```

Campos:

```text
number → número da página
file   → arquivo da página
```

Regras:

- o installment deve estar em estado `DRAFT`;
- o número da página deve ser único;
- o arquivo é armazenado através do módulo `media`;
- o `storageKey` é gerado internamente;
- os metadados são persistidos no PostgreSQL.

O upload inclui compensação transacional. Após validar as regras de negócio e antes de armazenar o arquivo, o serviço adquire um advisory lock compartilhado, vinculado à transação PostgreSQL, através de `StorageOperationGuard`.

Após o armazenamento físico, o serviço registra um callback através de `TransactionSynchronization.afterCompletion()`.

Se a transação sofrer rollback, o arquivo recém-criado é removido por `BinaryStorage`.

Se a transação for confirmada, o arquivo é preservado.

Resposta de sucesso:

```http
201 Created
```

A compensação protege contra rollbacks transacionais normais. Encerramento abrupto da aplicação e falhas de limpeza física ainda podem produzir arquivos órfãos.

### 4.2. Excluir página em draft

```http
DELETE /api/installments/{installmentId}/pages/{pageId}
```

Requer sessão autenticada, token CSRF válido e propriedade da obra.

Regras:

- o installment deve estar em estado `DRAFT`;
- a página deve pertencer ao installment informado;
- installments `PUBLISHED` não permitem exclusão de páginas.

Quando a operação é válida:

1. o registro da página é removido na transação PostgreSQL;
2. a alteração é enviada ao banco por `flush()`;
3. após o commit, o arquivo físico é removido através de `BinaryStorage`.

Se houver rollback, o arquivo permanece preservado.

Resposta de sucesso:

```http
204 No Content
```

Possíveis respostas:

```text
401 → usuário não autenticado
403 → CSRF ausente, inválido ou usuário não é proprietário
404 → installment ou página não encontrada
409 → installment já publicado
```

A exclusão não renumera automaticamente as páginas restantes.

Para eliminar lacunas, utilize o endpoint de reordenação.

### 4.3. Reordenar páginas

```http
PUT /api/installments/{installmentId}/pages/order
```

Requer sessão autenticada, token CSRF válido e propriedade da obra.

Permitido somente para installments `DRAFT`.

A requisição utiliza:

```text
Content-Type: application/json
```

Exemplo:

```json
{
  "pageIds": [
    "11111111-1111-1111-1111-111111111111",
    "22222222-2222-2222-2222-222222222222",
    "33333333-3333-3333-3333-333333333333"
  ]
}
```

Regras:

- `pageIds` é obrigatório e não pode estar vazio;
- todos os elementos devem ser UUIDs válidos e não nulos;
- todas as páginas devem aparecer exatamente uma vez;
- IDs duplicados, ausentes ou externos são rejeitados;
- a ordem dos IDs define a nova ordem de leitura;
- os números são atribuídos sequencialmente a partir de `1`;
- lacunas anteriores são eliminadas;
- arquivos físicos e `Content-Type` não são alterados;
- installments publicados não podem ser reordenados.

A renumeração ocorre em duas fases, com `flush()` intermediário, preservando a unicidade do número da página no PostgreSQL.

Resposta de sucesso:

```http
204 No Content
```

Possíveis respostas:

```text
400 → JSON ou ordem inválida
401 → usuário não autenticado
403 → CSRF ausente, inválido ou usuário não é proprietário
404 → installment não encontrado
409 → installment publicado
```

### 4.4. Ler conteúdo de página para o criador

```http
GET /api/me/pages/{pageId}/content
```

Requer sessão autenticada.

Permite ao proprietário ler páginas de installments `DRAFT` ou `PUBLISHED`.

A propriedade da obra é validada antes do acesso ao armazenamento binário.

Exemplo:

```text
HTTP/1.1 200 OK
Content-Type: image/jpeg

<conteúdo binário da página>
```

Possíveis respostas:

```text
401 → usuário não autenticado
403 → usuário não é proprietário
404 → página não encontrada
```

O `storageKey` não é exposto.

### 4.5. Ler conteúdo de página publicada

```http
GET /api/pages/{pageId}/content
```

Endpoint público.

Retorna diretamente os bytes da página com o `Content-Type` correspondente.

Exemplo:

```text
HTTP/1.1 200 OK
Content-Type: image/jpeg
```

A página somente é disponibilizada quando:

- pertence a um installment `PUBLISHED`;
- a obra associada possui visibilidade `PUBLIC`.

Páginas em `DRAFT` são tratadas como não encontradas.

Páginas de obras `RESTRICTED` também são tratadas como indisponíveis.

O `storageKey` não é exposto.

---

## 5. Descoberta pública

A descoberta pública permite consultar obras disponíveis para leitura sem autenticação.

Uma obra precisa atender a duas condições:

1. possuir pelo menos um installment `PUBLISHED`;
2. possuir visibilidade `PUBLIC`.

A descoberta utiliza consultas PostgreSQL com filtros aplicados antes da paginação.

### 5.1. Consultar obra publicada

```http
GET /api/works/{workId}
```

Endpoint público.

Uma obra somente é disponibilizada quando possui conteúdo publicado e visibilidade `PUBLIC`.

Resposta de sucesso:

```http
200 OK
```

Exemplo:

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "title": "Metopa Origins",
  "description": "A science fiction graphic novel.",
  "type": "GRAPHIC_NOVEL",
  "readingDirection": "LEFT_TO_RIGHT",
  "presentationMode": "SINGLE_PAGE",
  "genres": [
    "SCI_FI",
    "ADVENTURE"
  ],
  "coverUrl": "/api/works/550e8400-e29b-41d4-a716-446655440000/cover",
  "installments": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440001",
      "type": "ISSUE",
      "number": 1,
      "title": "Issue One"
    }
  ]
}
```

Somente installments publicados são retornados.

Quando a obra não possui gêneros, a coleção é vazia.

Quando não possui capa, `coverUrl` é `null`.

A ordem dos gêneros não faz parte do contrato.

Possíveis respostas:

```text
404 → obra inexistente
404 → obra sem conteúdo publicado
404 → obra com visibilidade RESTRICTED
```

### 5.2. Listar obras publicadas

```http
GET /api/works
```

Endpoint público.

Retorna uma página de obras que possuem pelo menos um installment publicado e visibilidade `PUBLIC`.

O endpoint oferece:

- paginação;
- busca parcial por título;
- filtragem por gênero;
- combinação de filtros;
- ordenação determinística.

Parâmetros disponíveis:

| Parâmetro | Tipo | Padrão | Descrição |
|-----------|------|--------|-----------|
| `title` | String | Sem filtro | Busca parcial pelo título |
| `genre` | Enum | Sem filtro | Gênero da obra |
| `page` | Integer | `0` | Página solicitada, começando em zero |
| `size` | Integer | `20` | Quantidade de resultados por página |

O tamanho permitido é de 1 a 50 resultados por página.

Exemplos:

```http
GET /api/works
GET /api/works?page=0&size=10
GET /api/works?title=dragon
GET /api/works?genre=SCI_FI
GET /api/works?title=dragon&genre=SCI_FI
GET /api/works?title=dragon&genre=SCI_FI&page=0&size=10
```

Resposta de sucesso:

```http
200 OK
```

Exemplo ilustrativo de resposta paginada:

```json
{
  "content": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440000",
      "title": "Metopa Origins",
      "type": "GRAPHIC_NOVEL",
      "genres": [
        "SCI_FI",
        "ADVENTURE"
      ],
      "coverUrl": "/api/works/550e8400-e29b-41d4-a716-446655440000/cover"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

A resposta possui:

| Campo | Descrição |
|-------|-----------|
| `content` | Obras presentes na página solicitada |
| `page` | Índice da página |
| `size` | Tamanho configurado |
| `totalElements` | Quantidade total de obras que correspondem aos filtros |
| `totalPages` | Quantidade total de páginas |

Uma página sem resultados apresenta `content` vazio.

A contagem considera os filtros de título, gênero e visibilidade antes da paginação.

Parâmetros de paginação inválidos retornam:

```http
400 Bad Request
```

### 5.3. Filtrar obras por gênero

```http
GET /api/works?genre=SCI_FI
```

O filtro `genre` é opcional.

Quando informado, somente obras públicas associadas ao gênero solicitado são retornadas.

Valores disponíveis:

```text
ACTION
ADVENTURE
COMEDY
DRAMA
FANTASY
HORROR
MYSTERY
ROMANCE
SCI_FI
SLICE_OF_LIFE
THRILLER
```

Valores desconhecidos são rejeitados:

```http
400 Bad Request
```

Obras com o gênero solicitado, mas sem conteúdo publicado, permanecem invisíveis.

Obras restritas também são excluídas dos resultados.

### 5.4. Buscar obras por título

```http
GET /api/works?title=dragon
```

O parâmetro `title` permite realizar uma busca parcial e sem diferenciação entre maiúsculas e minúsculas.

A implementação utiliza PostgreSQL `ILIKE`, sem Elasticsearch ou outro mecanismo externo de busca.

Regras:

- o texto informado pode corresponder a qualquer trecho do título;
- espaços no início e no final são ignorados;
- valores ausentes ou em branco não aplicam filtro textual;
- `%` e `_` são tratados literalmente, não como curingas SQL;
- a busca considera somente obras publicadas e com visibilidade `PUBLIC`.

Exemplos:

```http
GET /api/works?title=dragon
GET /api/works?title=origins
GET /api/works?title=Dragon&page=0&size=10
```

A busca é aplicada no banco antes da paginação.

### 5.5. Combinar título, gênero e paginação

```http
GET /api/works?title=dragon&genre=FANTASY&page=0&size=10
```

Os filtros são opcionais e podem ser combinados.

Quando título e gênero são informados, a obra precisa corresponder aos dois critérios.

O PostgreSQL aplica os filtros antes de selecionar os resultados da página solicitada.

A contagem total corresponde às obras que atendem aos filtros, não apenas aos elementos retornados naquela página.

### 5.6. Ordenação e consistência da descoberta

Os resultados são ordenados por:

1. data de atualização mais recente de um installment publicado, em ordem decrescente;
2. identificador da obra, como critério de desempate.

Uma obra aparece somente uma vez, mesmo quando possui vários installments publicados.

A paginação é aplicada sobre obras distintas.

Obras `RESTRICTED` não participam da descoberta e não devem ser contabilizadas nos resultados públicos.

A implementação utiliza consultas PostgreSQL com filtragem e contagem no banco.

### 5.7. Visibilidade pública e moderação

O catálogo possui os estados:

```text
PUBLIC
RESTRICTED
```

Uma obra `PUBLIC` pode ser disponibilizada quando possui conteúdo publicado.

Uma obra `RESTRICTED` não é disponibilizada pelos endpoints públicos, mesmo que seus installments permaneçam `PUBLISHED`.

A restrição administrativa não remove:

- o registro da obra;
- seus installments;
- suas páginas;
- suas capas;
- seus metadados;
- o histórico da denúncia.

Quando a obra é restaurada para `PUBLIC`, o conteúdo publicado pode voltar a ser acessado.

Fluxo esperado:

```text
PUBLIC + PUBLISHED
        ↓
GET /api/works/{workId}
        ↓
200 OK

WORK_RESTRICTED
        ↓
RESTRICTED
        ↓
GET /api/works/{workId}
        ↓
404 Not Found

WORK_RESTORED
        ↓
PUBLIC
        ↓
GET /api/works/{workId}
        ↓
200 OK
```

---

## 6. Library — Biblioteca pessoal

### 6.1. Adicionar obra à biblioteca

```http
POST /api/library/works/{workId}
```

Requer sessão autenticada e token CSRF válido.

O proprietário da biblioteca é determinado pela sessão. O cliente não informa `userId`.

Somente obras com conteúdo publicado podem ser adicionadas.

Não é permitido adicionar a mesma obra duas vezes à biblioteca do mesmo usuário.

Resposta de sucesso:

```http
201 Created
```

Exemplo:

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000"
}
```

Possíveis respostas:

```text
401 → usuário não autenticado
403 → token CSRF ausente ou inválido
404 → obra não disponível para biblioteca
409 → obra já presente na biblioteca
```

### 6.2. Listar biblioteca

```http
GET /api/library
```

Requer sessão autenticada.

Retorna somente as entradas da biblioteca do usuário autenticado.

Resposta de sucesso:

```http
200 OK
```

Exemplo:

```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "workId": "550e8400-e29b-41d4-a716-446655440001",
    "title": "Metopa Origins",
    "type": "GRAPHIC_NOVEL",
    "addedAt": "2026-10-07T19:30:00Z"
  }
]
```

As entradas são ordenadas das adicionadas mais recentemente para as mais antigas.

Quando uma obra é excluída, suas referências em `library_entry` são removidas pelo PostgreSQL através de `ON DELETE CASCADE`.

Uma biblioteca vazia retorna:

```json
[]
```

Possível resposta:

```text
401 → usuário não autenticado
```

### 6.3. Remover obra da biblioteca

```http
DELETE /api/library/works/{workId}
```

Requer sessão autenticada e token CSRF válido.

A remoção considera exclusivamente a biblioteca do usuário autenticado.

Resposta de sucesso:

```http
204 No Content
```

A operação é idempotente.

Caso a obra não esteja presente na biblioteca, a resposta continua sendo:

```http
204 No Content
```

---

## 7. Reading — Progresso de leitura

### 7.1. Salvar progresso de leitura

```http
PUT /api/reading/progress/pages/{pageId}
```

Requer sessão autenticada e token CSRF válido.

O cliente informa somente a página atual.

A obra e o installment são identificados internamente a partir dessa página.

Regras:

- a página deve pertencer a um installment publicado;
- páginas inexistentes ou não publicadas são tratadas como indisponíveis;
- a obra associada deve possuir visibilidade `PUBLIC`;
- existe uma posição de leitura por usuário e obra;
- se não houver progresso, ele é criado;
- se houver progresso, a posição é atualizada;
- o progresso não depende da presença da obra na biblioteca pessoal.

Quando uma obra é restringida, a criação e a atualização de progresso são bloqueadas.

O progresso existente permanece preservado.

Resposta de sucesso:

```http
204 No Content
```

Possíveis respostas:

```text
401 → usuário não autenticado
403 → token CSRF ausente ou inválido
404 → página indisponível para progresso
404 → página pertencente a obra RESTRICTED
```

### 7.2. Consultar progresso de leitura

```http
GET /api/reading/progress/works/{workId}
```

Requer sessão autenticada.

Retorna a última posição registrada pelo usuário para a obra.

Resposta de sucesso:

```http
200 OK
```

Exemplo:

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "workId": "550e8400-e29b-41d4-a716-446655440001",
  "installmentId": "550e8400-e29b-41d4-a716-446655440002",
  "pageId": "550e8400-e29b-41d4-a716-446655440003",
  "updatedAt": "2026-10-09T03:00:00Z"
}
```

Quando não existe progresso para a obra:

```http
404 Not Found
```

A restrição administrativa de uma obra não elimina automaticamente seu progresso de leitura armazenado.

A consulta de progresso e a disponibilidade pública do conteúdo são responsabilidades distintas.

A exclusão de uma obra remove as referências em `reading_progress` através das restrições de integridade do PostgreSQL.

---

## 8. Moderation — Denúncias e administração

O módulo `moderation` permite registrar denúncias de obras e executar ações administrativas de análise, resolução, restrição e restauração.

O fluxo utiliza persistência no PostgreSQL, validações de transição e auditoria das ações administrativas.

As operações administrativas exigem `ROLE_ADMIN`.

### 8.1. Registrar denúncia de obra

```http
POST /api/works/{workId}/reports
```

Requer sessão autenticada e token CSRF válido.

O identificador da obra é informado na URL.

O usuário responsável pela denúncia é obtido a partir da sessão.

Exemplo:

```json
{
  "reason": "COPYRIGHT",
  "description": "Possible copyright infringement."
}
```

O campo `reason` representa o motivo da denúncia.

O campo `description` descreve o problema relatado.

Regras:

- o usuário deve estar autenticado;
- a obra denunciada deve existir;
- o motivo deve corresponder a um valor válido de `ReportReason`;
- a descrição deve atender às validações do domínio;
- o identificador do denunciante não é fornecido pelo cliente;
- uma nova denúncia começa no status `OPEN`.

Resposta de sucesso:

```http
201 Created
```

O registro criado possui um identificador UUID.

### 8.2. Estados da denúncia

O ciclo de vida da denúncia utiliza:

```text
OPEN
UNDER_REVIEW
RESOLVED
```

Transições permitidas:

```text
OPEN
  ↓
UNDER_REVIEW
  ↓
RESOLVED
```

As operações administrativas verificam o estado atual antes de realizar a transição.

Tentativas incompatíveis com o estado da denúncia são rejeitadas.

A alteração de estado é persistida em transação e acompanhada de registro de auditoria.

### 8.3. Listar denúncias administrativamente

```http
GET /api/admin/moderation/reports
```

Requer autenticação com `ROLE_ADMIN`.

Permite consultar denúncias com paginação e filtragem opcional por status.

Parâmetros:

| Parâmetro | Descrição | Padrão |
|-----------|-----------|--------|
| `status` | `OPEN`, `UNDER_REVIEW` ou `RESOLVED` | Sem filtro |
| `page` | Índice da página, começando em zero | `0` |
| `size` | Quantidade de denúncias por página | `20` |

O tamanho da página deve estar entre 1 e 50.

Exemplos:

```http
GET /api/admin/moderation/reports
GET /api/admin/moderation/reports?status=OPEN
GET /api/admin/moderation/reports?status=UNDER_REVIEW
GET /api/admin/moderation/reports?status=RESOLVED
GET /api/admin/moderation/reports?page=0&size=10
GET /api/admin/moderation/reports?status=OPEN&page=0&size=10
```

Resposta de sucesso:

```http
200 OK
```

A resposta é paginada e apresenta os dados resumidos das denúncias.

Os registros são ordenados pela data de criação mais recente, com desempate determinístico pelo identificador.

Possíveis respostas:

```text
400 → status ou paginação inválidos
401 → usuário não autenticado
403 → usuário sem ROLE_ADMIN
```

### 8.4. Iniciar análise administrativa

```http
POST /api/admin/moderation/reports/{reportId}/start-review
```

Requer autenticação com `ROLE_ADMIN` e token CSRF válido.

Exemplo:

```json
{
  "note": "Administrative review initiated."
}
```

Regras:

- a denúncia deve existir;
- a denúncia deve estar em `OPEN`;
- a justificativa é obrigatória;
- o administrador é identificado pela sessão;
- a operação altera o status para `UNDER_REVIEW`;
- uma auditoria `REVIEW_STARTED` é registrada.

A justificativa aceita até 2000 caracteres.

Resposta de sucesso:

```http
204 No Content
```

Possíveis respostas:

```text
400 → justificativa inválida
401 → usuário não autenticado
403 → usuário sem ROLE_ADMIN ou CSRF ausente ou inválido
404 → denúncia não encontrada
409 → denúncia não está em OPEN
```

A operação utiliza bloqueio pessimista para coordenar análises concorrentes.

### 8.5. Resolver denúncia sem violação

```http
POST /api/admin/moderation/reports/{reportId}/resolve
```

Requer autenticação com `ROLE_ADMIN` e token CSRF válido.

Exemplo:

```json
{
  "decision": "NO_VIOLATION",
  "note": "No copyright violation was found."
}
```

Regras:

- a denúncia deve estar `UNDER_REVIEW`;
- a decisão deve ser válida;
- a justificativa é obrigatória;
- a denúncia passa para `RESOLVED`;
- a decisão `NO_VIOLATION` é persistida;
- nenhuma restrição de visibilidade é aplicada;
- a auditoria registra `REPORT_RESOLVED`.

Resposta de sucesso:

```http
204 No Content
```

Tentativas de resolver uma denúncia já resolvida retornam `409 Conflict`.

### 8.6. Resolver denúncia com restrição da obra

```http
POST /api/admin/moderation/reports/{reportId}/resolve
```

Requer autenticação com `ROLE_ADMIN` e token CSRF válido.

Exemplo:

```json
{
  "decision": "WORK_RESTRICTED",
  "note": "Confirmed content policy violation."
}
```

Regras:

- a denúncia deve estar `UNDER_REVIEW`;
- a decisão deve ser `WORK_RESTRICTED`;
- a obra deve existir;
- a obra deve estar `PUBLIC`;
- a denúncia passa para `RESOLVED`;
- a decisão `WORK_RESTRICTED` é persistida;
- a obra passa para `RESTRICTED`;
- a auditoria registra `REPORT_RESOLVED`.

A alteração do estado da denúncia, a restrição da obra e a auditoria participam da mesma transação.

Se a restrição falhar, a resolução não deve ser persistida parcialmente.

Resposta de sucesso:

```http
204 No Content
```

Possíveis respostas:

```text
400 → decisão ou justificativa inválida
401 → usuário não autenticado
403 → usuário sem ROLE_ADMIN ou CSRF ausente ou inválido
404 → denúncia não encontrada
409 → transição inválida
409 → obra já restrita
```

### 8.7. Restaurar obra restringida

```http
POST /api/admin/moderation/reports/{reportId}/restore
```

Requer autenticação com `ROLE_ADMIN` e token CSRF válido.

Exemplo:

```json
{
  "note": "Restriction reversed after administrative review."
}
```

Regras:

- a denúncia deve existir;
- a denúncia deve estar `RESOLVED`;
- a decisão original deve ser `WORK_RESTRICTED`;
- a obra deve estar `RESTRICTED`;
- a justificativa é obrigatória;
- a obra retorna para `PUBLIC`;
- a denúncia permanece `RESOLVED`;
- a decisão original permanece `WORK_RESTRICTED`;
- uma nova auditoria `WORK_RESTORED` é registrada.

A restauração não altera retroativamente a decisão administrativa original.

Resposta de sucesso:

```http
204 No Content
```

Possíveis respostas:

```text
400 → justificativa inválida
401 → usuário não autenticado
403 → usuário sem ROLE_ADMIN ou CSRF ausente ou inválido
404 → denúncia não encontrada
409 → denúncia incompatível com restauração
409 → obra já pública
```

Uma segunda tentativa de restauração da mesma obra, sem nova restrição, é rejeitada.

### 8.8. Decisões de moderação

As decisões implementadas são:

```text
NO_VIOLATION
WORK_RESTRICTED
```

| Decisão | Efeito |
|---------|--------|
| `NO_VIOLATION` | Resolve a denúncia sem alterar a visibilidade |
| `WORK_RESTRICTED` | Resolve a denúncia e restringe a obra |

A restauração não é uma decisão de resolução.

Ela representa uma ação administrativa posterior, registrada na auditoria.

### 8.9. Auditoria administrativa

A moderação possui os eventos:

```text
REVIEW_STARTED
REPORT_RESOLVED
WORK_RESTORED
```

Cada entrada registra:

- identificador do evento;
- identificador da denúncia;
- identificador do administrador;
- ação realizada;
- justificativa;
- data de criação.

A auditoria mantém o histórico das ações administrativas mesmo após a restauração da visibilidade de uma obra.

A restauração não exclui a denúncia original nem substitui os registros anteriores.

### 8.10. Consistência transacional

As operações administrativas utilizam transações Spring e persistência PostgreSQL.

O módulo `moderation` coordena as alterações da denúncia e da auditoria.

O módulo `catalog` permanece responsável pela visibilidade da obra.

As operações de restrição e restauração utilizam bloqueio pessimista sobre a entidade `Work`.

A denúncia também é bloqueada durante transições administrativas.

Essa abordagem busca impedir:

- resolução simultânea da mesma denúncia;
- transições inválidas;
- auditorias duplicadas após operações rejeitadas;
- alterações parciais em caso de rollback;
- restauração duplicada de uma obra já pública.

As decisões históricas permanecem persistidas, independentemente do estado atual da visibilidade.

---

## 9. Segurança e regras de acesso

### Endpoints públicos

Os principais endpoints que dispensam uma sessão autenticada são:

```text
POST /api/users
GET  /api/auth/csrf
POST /api/auth/login

GET  /api/works
GET  /api/works/{workId}
GET  /api/works/{workId}/cover

GET  /api/installments/{installmentId}
GET  /api/pages/{pageId}/content
```

A dispensa de autenticação não representa uma dispensa da proteção CSRF.

As operações públicas de criação de conta e login continuam sujeitas à validação do token CSRF.

A leitura pública depende do estado de publicação e da visibilidade da obra.

### Endpoints autenticados

```text
GET    /api/auth/me
POST   /api/auth/logout

POST   /api/works
PUT    /api/works/{workId}
DELETE /api/works/{workId}
PUT    /api/works/{workId}/cover
DELETE /api/works/{workId}/cover

GET    /api/me/works
GET    /api/me/works/{workId}
GET    /api/me/works/{workId}/cover

POST   /api/works/{workId}/installments
GET    /api/me/works/{workId}/installments
GET    /api/me/installments/{installmentId}

PUT    /api/installments/{installmentId}
DELETE /api/installments/{installmentId}
POST   /api/installments/{installmentId}/publish

POST   /api/installments/{installmentId}/pages
DELETE /api/installments/{installmentId}/pages/{pageId}
PUT    /api/installments/{installmentId}/pages/order
GET    /api/me/pages/{pageId}/content

GET    /api/library
POST   /api/library/works/{workId}
DELETE /api/library/works/{workId}

GET    /api/reading/progress/works/{workId}
PUT    /api/reading/progress/pages/{pageId}

POST   /api/works/{workId}/reports
```

Essas operações correspondem aos fluxos autenticados da aplicação e podem possuir regras adicionais de propriedade.

O logout corresponde ao encerramento do contexto de autenticação atual e permanece sujeito ao tratamento específico do Spring Security.

Requisições que alteram estado exigem token CSRF válido.

### Endpoints administrativos

```text
GET  /api/admin/moderation/reports

POST /api/admin/moderation/reports/{reportId}/start-review

POST /api/admin/moderation/reports/{reportId}/resolve

POST /api/admin/moderation/reports/{reportId}/restore
```

Esses endpoints exigem `ROLE_ADMIN`.

Usuários regulares não podem executar operações administrativas de moderação.

Operações administrativas que alteram estado também exigem token CSRF válido.

### Tratamento das respostas de segurança

O tratamento de segurança HTTP é configurado pelo módulo `identity`, através de `WebSecurityConfiguration`.

As respostas são produzidas por handlers específicos do Spring Security.

| Componente | Responsabilidade |
|------------|------------------|
| `AuthenticationEntryPoint` | Responder a situações que exigem autenticação |
| Authentication failure handler | Responder a tentativas de login com credenciais inválidas |
| `AccessDeniedHandler` | Responder a rejeições de acesso, incluindo falhas CSRF |
| Authentication success handler | Confirmar autenticação bem-sucedida |
| Logout success handler | Confirmar encerramento da sessão |

As falhas tratadas por esses handlers utilizam `application/problem+json`.

O formato das respostas de segurança não implica que todas as demais exceções da aplicação utilizem exatamente os mesmos campos ou mensagens.

#### Tratamento direto de acesso negado

O `AccessDeniedHandler` escreve diretamente a resposta HTTP de acesso negado através do mecanismo compartilhado `writeProblem`.

A resposta contém:

- status HTTP `403`;
- tipo de conteúdo `application/problem+json`;
- título `Access denied`;
- detalhe genérico da rejeição.

Esse tratamento evita a utilização de `sendError` no fluxo tratado pelo handler, preservando o status original.

Antes da correção, uma rejeição CSRF podia provocar um processamento interno de `/error` que resultava em uma resposta `401 Unauthorized`.

Após a correção, a resposta `403 Forbidden` é produzida diretamente, sem o processamento secundário que alterava indevidamente o status HTTP.

A configuração preserva:

- autenticação baseada em sessão;
- proteção CSRF;
- endpoints públicos existentes;
- endpoints protegidos existentes;
- autorização administrativa;
- autorização baseada em propriedade;
- configuração de login;
- configuração de logout.

A correção não introduz uma autorização pública para `/error` nem uma permissão global para dispatches de erro.

### Política de cookies de sessão e proteção CSRF

A configuração explícita de SameSite utiliza a propriedade nativa do Spring Boot em `src/main/resources/application.properties`. Não exige mudanças em `WebSecurityConfiguration`, nos handlers de segurança, nas regras de acesso ou nos contratos HTTP.

A ausência de um atributo SameSite explícito foi identificada durante a integração do cadastro no frontend, sem evidência de comprometimento da sessão ou bypass de CSRF.

O atributo `SameSite=Lax` foi confirmado juntamente com HttpOnly no cookie emitido antes do login e após a rotação da sessão, sem alteração do modelo de autenticação.

As requisições de alteração de estado continuam exigindo CSRF válido quando protegidas pela configuração. Em particular, login e logout sem CSRF permanecem rejeitados com `403 Forbidden`. O logout rejeitado não invalida uma sessão autenticada existente.

A política explicitada não altera os endpoints públicos, as exigências de autenticação ou as autorizações por papel e propriedade.

### Ordem de processamento das verificações

As verificações da proteção CSRF, autenticação, autorização e regras de domínio são responsabilidades distintas.

Uma requisição pode ser rejeitada antes de chegar ao controller.

Por exemplo:

```text
POST /api/auth/login
        ↓
Token CSRF ausente ou inválido
        ↓
403 Forbidden
```

Nesse cenário, as credenciais não precisam ser avaliadas.

Quando a proteção CSRF é satisfeita:

```text
POST /api/auth/login
        ↓
Token CSRF válido
        ↓
Validação das credenciais
        ↓
Credenciais inválidas
        ↓
401 Unauthorized
```

Para um recurso protegido cuja requisição não é anteriormente rejeitada por outro mecanismo de segurança:

```text
GET /api/auth/me
        ↓
Ausência de autenticação
        ↓
401 Unauthorized
```

Essas diferenças fazem parte do contrato observado da API.

O cliente não deve assumir que a ausência de autenticação sempre terá precedência sobre outras rejeições de segurança.

### Propriedade da obra

Operações de gerenciamento do criador sobre obras, installments, páginas e capas validam a propriedade da obra.

O `ownerId` não é recebido diretamente pelo cliente.

A remoção de capas verifica a propriedade antes de modificar a entidade ou registrar a exclusão física.

A exclusão de uma obra verifica a propriedade antes de consultar a existência de installments.

Obras com qualquer installment são preservadas, e a operação retorna `409 Conflict` quando a exclusão é solicitada por seu proprietário.

As regras de propriedade são independentes da validação inicial de autenticação e da proteção CSRF.

### Estados de publicação

Installments utilizam:

```text
DRAFT
PUBLISHED
```

Installments `DRAFT` podem ser gerenciados por seus proprietários.

Installments `PUBLISHED` permanecem imutáveis no MVP.

O conteúdo em draft não é disponibilizado publicamente.

A definição, substituição ou remoção da capa não modifica o estado de publicação dos installments.

### Estados de visibilidade

Obras utilizam:

```text
PUBLIC
RESTRICTED
```

A visibilidade é distinta do estado de publicação.

Uma obra `PUBLIC` ainda precisa possuir conteúdo publicado para aparecer na descoberta.

Uma obra `RESTRICTED` permanece persistida, mas seu conteúdo publicado não é disponibilizado nos endpoints públicos.

A restauração administrativa altera a visibilidade para `PUBLIC`, sem modificar os installments publicados.

### Autorização administrativa

O Spring Security diferencia os papéis `USER` e `ADMIN`.

Os endpoints `/api/admin/**` são protegidos por `hasRole("ADMIN")`, associado à autoridade efetiva `ROLE_ADMIN`.

A resposta de `GET /api/auth/me` representa essa autoridade por meio do papel público `ADMIN` quando presente na autenticação atual. A representação não concede privilégios, não altera a cadeia de segurança e não substitui a verificação da autoridade no endpoint protegido.

Uma requisição anônima a um endpoint administrativo pode retornar `401 Unauthorized` quando não for anteriormente rejeitada pela proteção CSRF.

Um usuário autenticado sem a autoridade administrativa necessária recebe `403 Forbidden`.

As regras de propriedade das obras continuam sendo aplicadas aos endpoints de gerenciamento do criador.

As operações de moderação usam a identidade do administrador autenticado para registrar o histórico de auditoria.

### Concorrência

As operações de escrita sobre o mesmo installment utilizam bloqueio pessimista no PostgreSQL.

Isso inclui:

- criação, exclusão e reordenação de páginas;
- atualização de metadados;
- publicação;
- exclusão de installments.

O módulo `catalog` utiliza bloqueio pessimista sobre `Work` para coordenar:

- atualização dos metadados;
- definição e substituição de capas;
- remoção de capas;
- exclusão de obras;
- criação de installments;
- restrição de visibilidade;
- restauração de visibilidade.

O módulo `moderation` também utiliza bloqueio pessimista sobre as denúncias durante transições administrativas.

A estratégia utiliza `PESSIMISTIC_WRITE` através dos métodos de repositório apropriados.

A criação de installments utiliza `CatalogService.findWorkForInstallmentCreation()`, que exige uma transação existente através de `Propagation.MANDATORY`.

O PostgreSQL complementa as regras de negócio com constraints e integridade referencial.

### Armazenamento binário

Os endpoints nunca expõem diretamente caminhos físicos ou `storageKey`.

Os arquivos são acessados através da abstração `BinaryStorage`, fornecida pelo módulo `media`.

A remoção física associada à exclusão de páginas ou installments ocorre após o commit.

Uploads possuem compensação em caso de rollback.

As operações de capas incluem:

- upload inicial com compensação;
- substituição com remoção da capa anterior após commit;
- remoção física após commit;
- preservação das referências e arquivos durante rollback;
- exclusão da capa após a exclusão confirmada da obra.

As estratégias utilizam callbacks transacionais do Spring, como `afterCommit()` e `afterCompletion()`.

Essas operações não constituem uma transação distribuída entre PostgreSQL e filesystem.

Falhas abruptas da aplicação ou erros durante a limpeza física podem produzir arquivos órfãos.

Para tratar arquivos órfãos, o backend disponibiliza uma operação de reconciliação via CLI, independente da API HTTP.

A reconciliação considera somente arquivos regulares com chaves de armazenamento gerenciadas.

O inventário é comparado com todas as referências persistidas de capas e páginas, inclusive as de obras `RESTRICTED` e installments `DRAFT`.

A ausência de publicação ou de visibilidade pública não torna um arquivo órfão.

Os uploads de capas e páginas adquirem um advisory lock compartilhado antes da gravação física.

No modo `delete`, a reconciliação adquire o lock exclusivo correspondente, na mesma base de dados, antes de recalcular os candidatos e processar as exclusões.

Os locks são vinculados às transações PostgreSQL e complementam os bloqueios pessimistas das entidades.

O modo `dry-run` é o padrão e não exclui arquivos.

Como a simulação não adquire o lock exclusivo, seus resultados podem incluir arquivos de uploads ainda não confirmados.

O modo `delete` recalcula os candidatos sob o lock exclusivo. Não reutiliza o resultado de uma simulação anterior.

A reconciliação não modifica os contratos HTTP, não exclui registros de obras ou páginas e não recupera arquivos referenciados que estejam ausentes do filesystem.

Seu uso exige que o banco de dados e o diretório de armazenamento correspondam ao mesmo ambiente e que os processos responsáveis pelos uploads respeitem o protocolo de locks.

Para instruções operacionais e detalhes sobre consistência, segurança e limitações, consulte o [README](../README.md) e a [Arquitetura](ARCHITECTURE.md).

### Integridade referencial

A migration V10 reforça a integridade das referências relacionadas às obras:

| Relação | Restrição | Comportamento |
|---------|-----------|---------------|
| `installment.work_id` | `ON DELETE RESTRICT` | Impede excluir obras com installments |
| `library_entry.work_id` | `ON DELETE CASCADE` | Remove entradas de biblioteca associadas |
| `reading_progress.work_id` | `ON DELETE CASCADE` | Remove registros de progresso associados |
| `work_genre.work_id` | `ON DELETE CASCADE` | Remove gêneros associados; comportamento introduzido na V9 |

As migrations V11–V18 acrescentam a persistência e as constraints necessárias à moderação, aos papéis de acesso e à visibilidade das obras.

A aplicação permanece responsável pelas regras de domínio, autenticação e autorização.

O PostgreSQL complementa essas validações garantindo a integridade dos registros.

A correção das respostas HTTP de segurança não introduz novas migrations ou alterações nas constraints existentes.

A correção da codificação de senhas também preserva o schema. A coluna `user_account.password_hash` continua sendo `VARCHAR(255) NOT NULL`; os hashes Argon2id produzidos pela configuração atual ocupam 105 caracteres, incluindo o prefixo. A compatibilidade com as credenciais BCrypt existentes é mantida sem migração de dados.

---

## 10. Integração com o frontend

O frontend do Metopa utiliza a API HTTP como fronteira de comunicação com o backend.

Os repositórios possuem arquitetura, documentação, testes automatizados e ciclos de desenvolvimento independentes.

A integração deve respeitar os contratos implementados pelo backend.

### Integração do cadastro

O fluxo de cadastro deve respeitar as validações descritas em [Criar conta](#11-criar-conta). O frontend deve obter o token CSRF, preservar os cookies associados à sessão e enviar o payload JSON para `POST /api/users`.

A validação de comprimento do campo `password` deve ser compatível com as unidades de código UTF-16 utilizadas pelo backend. Não deve implementar o limite legado de 72 bytes do BCrypt, normalizar ou truncar a senha, nem inferir regras de complexidade que não existam no contrato. Caso haja confirmação de senha na interface, esse campo permanece responsabilidade do frontend e não integra o payload da API.

O retorno `201 Created` representa a criação da conta, com o UUID no campo `id`. O frontend deve tratar separadamente o fluxo de login, quando aplicável, mantendo a distinção entre erros de validação (`400`), proteção CSRF (`403`) e conflitos de unicidade (`409`).

A branch `feature/session-authentication` foi integrada ao frontend pelo PR #10 (merge commit `492103f`, 267 testes aprovados). A branch `feature/user-registration` foi integrada em 24 de dezembro de 2026 pelo PR #11 (merge commit `04a9398`, 381 testes aprovados em 27 arquivos), utilizando a referência `backend-mvp-v0.1.2` e com CI pré-merge e pós-merge bem-sucedidas.

A mesma revisão do frontend foi utilizada para validar a correção SameSite, sem alterações de código no frontend.

### Gerenciamento de sessão

A autenticação utiliza o cookie de sessão gerenciado pelo servidor, com HttpOnly e política explícita SameSite=Lax no ambiente validado.

O cliente deve permitir o gerenciamento apropriado dos cookies HTTP e aceitar as alterações do identificador de sessão emitidas pelo servidor.

O cookie de sessão não deve ser tratado como um token de autenticação a ser extraído e armazenado manualmente pela aplicação frontend.

A identidade autenticada deve ser consultada através de:

```http
GET /api/auth/me
```

Na integração local, o proxy do Vite disponibiliza as requisições `/api` na origem `http://localhost:5173`, encaminhando-as ao backend. O navegador gerencia o cookie, e o frontend mantém a infraestrutura de sessão e CSRF existente. A política SameSite não exige a leitura do identificador de sessão pelo código JavaScript, nem a introdução de um token de autenticação alternativo.

A persistência da autenticação após recarregamento deve ser confirmada por `GET /api/auth/me`. O logout bem-sucedido encerra a autenticação no servidor; após recarregar, o cliente deve permanecer desautenticado enquanto não houver novo login.

A configuração de HTTPS, Secure e a política de cookies para uma eventual topologia de implantação diferente serão avaliadas antes de deployment.

### Identidade autenticada e navegação protegida

A extensão `feature/current-user-roles` fornece o contrato necessário à quarta branch do M03 — HTTP and Authentication do frontend, `feature/protected-navigation`. Essa branch foi criada a partir de `04a9398` em 26/12/2026 e está pausada na verificação de contrato até a publicação da referência planejada `backend-mvp-v0.1.4`.

A consulta `GET /api/auth/me` retorna `username` e `roles` em caso de sucesso, conforme a seção 1.4. O cliente deve considerar o novo campo na recuperação da identidade após login e recarregamento da página.

| Resultado da consulta | Significado para a navegação |
|-----------------------|------------------------------|
| 200 com `roles: ["USER"]` | Sessão autenticada regular; não apresenta acesso administrativo |
| 200 com `roles: ["USER", "ADMIN"]` | Sessão autenticada com autoridade administrativa |
| 200 sem o papel público `ADMIN` na lista válida | Não concede navegação administrativa |
| 401 com resposta de segurança | Autenticação obrigatória |

O cliente deverá validar o contrato recebido, sem inferir privilégios a partir de username, do cookie ou de uma resposta incompleta. A regra para apresentação de acesso administrativo considera a presença exata de `ADMIN` no array válido de papéis. O backend continua responsável por aplicar suas regras de autorização e de propriedade, inclusive quando uma rota ou requisição é acessada diretamente.

Uma resposta 403 de um recurso administrativo não implica automaticamente perda da sessão autenticada. O cliente deve apresentar acesso negado conforme o contexto, sem pressupor logout ou falha CSRF.

A futura navegação após login deverá utilizar destinos internos seguros, sem delegar autorização ao mecanismo de roteamento. A implementação e a validação dos componentes do frontend seguem no repositório independente; esta extensão do backend foi validada através de testes e do JAR com clientes HTTP reais.

### Gerenciamento de CSRF

O cliente deve obter o token através de:

```http
GET /api/auth/csrf
```

O token e o header retornados devem ser utilizados nas requisições protegidas.

Após alterações no contexto de autenticação, o cliente deve obter um novo token antes de executar outras operações protegidas.

A proteção CSRF permanece habilitada independentemente da existência de uma infraestrutura compartilhada de comunicação HTTP no frontend.

### Formatos de requisição e resposta

A API utiliza diferentes formatos conforme a operação:

| Operação | Formato |
|----------|---------|
| Criação e atualização de recursos | `application/json`, quando aplicável |
| Login | `application/x-www-form-urlencoded` |
| Upload de capas e páginas | `multipart/form-data` |
| Consulta de conteúdo binário | `Content-Type` correspondente ao arquivo |
| Falhas tratadas pelos handlers de segurança | `application/problem+json` |

O cliente deve respeitar o formato esperado pelo endpoint.

Respostas `200 OK` não possuem necessariamente um corpo JSON.

Respostas `204 No Content` não possuem corpo.

O processamento de respostas deve considerar o status HTTP e o tipo de conteúdo efetivamente recebido.

### Tratamento de falhas de autenticação e autorização

O cliente deve diferenciar:

- respostas `401 Unauthorized` relacionadas à ausência de autenticação;
- respostas `401 Unauthorized` relacionadas a credenciais inválidas;
- respostas `403 Forbidden` relacionadas a falhas de proteção CSRF;
- respostas `403 Forbidden` relacionadas à ausência de autorização suficiente;
- conflitos e erros relacionados às regras de domínio.

O tratamento deve considerar o contexto da operação.

Uma resposta `401 Unauthorized` durante uma tentativa de login não possui necessariamente o mesmo significado funcional de uma resposta `401 Unauthorized` durante a consulta a um recurso protegido.

Uma resposta `403 Forbidden` não deve provocar automaticamente o descarte de uma sessão autenticada.

Quando necessário, o cliente pode consultar `GET /api/auth/me` para determinar o estado atual da autenticação.

O contrato atual não diferencia todas as causas de acesso negado através de códigos de erro específicos.

Por esse motivo, o cliente não deve assumir que toda resposta `403 Forbidden` corresponde a uma falha CSRF.

A repetição de operações rejeitadas deve considerar a causa da falha e a segurança da operação, sem depender de tentativas automáticas ilimitadas.

### Validação dos contratos de segurança

Os contratos de segurança foram validados através de testes automatizados utilizando um servidor HTTP real e pela execução direta do JAR do backend.

A validação operacional utilizou PostgreSQL real, banco de testes isolado e requisições HTTP realizadas com `curl`.

Os cenários manualmente verificados incluíram:

| Requisição | Resposta esperada | Resposta obtida |
|------------|-------------------|-----------------|
| `GET /api/auth/me` sem autenticação | `401` | `401` |
| `POST /api/auth/login` sem CSRF | `403` | `403` |
| `GET /error` sem autenticação | `401` | `401` |

As respostas apresentaram o formato estruturado esperado.

A correção preserva a rejeição original de acesso negado sem tornar `/error` publicamente acessível.

Os testes automatizados também cobrem credenciais inválidas, token CSRF inválido, autenticação bem-sucedida, encerramento de sessão, preservação da sessão após logout rejeitado e acesso aos endpoints públicos.

Os testes de regressão da codificação de senhas ampliaram a validação do contrato de cadastro e autenticação. Na branch `fix/password-encoding`, os dez testes de configuração do encoder e os oito testes de integração de cadastro foram aprovados, juntamente com a suíte completa de 522 testes.

A validação operacional do JAR em 21 de dezembro de 2026 confirmou, adicionalmente:

| Cenário | Resposta esperada | Resposta obtida |
|---------|-------------------|-----------------|
| `GET /api/auth/csrf` | `200` | `200` |
| Cadastro de senha ASCII com 128 caracteres | `201` | `201` |
| Cadastro de 128 ocorrências de `é` (256 bytes UTF-8) | `201` | `201` |
| Login com senha diferente após os primeiros 72 bytes | `401` | `401` |
| Login com as senhas longas corretas | `200` | `200` |
| Consulta da sessão após login | `200` | `200` |
| Login de conta BCrypt legada com senha incorreta | `401` | `401` |
| Login de conta BCrypt legada com senha correta | `200` | `200` |

As verificações de persistência confirmaram os hashes Argon2id e a preservação integral do hash BCrypt legado após login. Os mecanismos de sessão, CSRF e autorização continuam os mesmos.

A correção da política de cookies de sessão introduziu dois testes em `SessionCookieIntegrationTests`. Os testes falharam antes da alteração especificamente pela ausência de SameSite e passaram após a implementação, verificando tanto a emissão inicial quanto a rotação do identificador durante o login. A suíte completa totalizou 524 testes aprovados em 25 de dezembro de 2026.

A validação operacional com o JAR executável, banco `metopa_test` e storage temporário confirmou:

| Cenário | Resultado observado |
|---------|--------------------|
| Consulta anônima a `GET /api/auth/me` | `401 Unauthorized` |
| Login sem CSRF | `403 Forbidden` |
| Obtenção de CSRF | `200 OK`, `JSESSIONID` com HttpOnly e SameSite=Lax |
| Cadastro com CSRF | `201 Created` |
| Login com credenciais e CSRF válidos | `200 OK`, rotação do cookie e preservação dos atributos |
| Consulta com a sessão autenticada | `200 OK` |
| Reutilização do identificador anterior ao login | `401 Unauthorized` |
| Logout sem CSRF | `403 Forbidden`, autenticação preservada |
| Logout com CSRF válido | `200 OK` |
| Consulta após logout e reutilização do identificador invalidado | `401 Unauthorized` |

A integração com o frontend no commit `04a9398` também foi validada pelo Chrome DevTools, utilizando o proxy local do Vite. Foram confirmados a emissão e o armazenamento de `JSESSIONID` com HttpOnly, Path=/ e SameSite=Lax, o cadastro, o login, a rotação com preservação dos atributos, a recuperação da sessão após recarregamento e o logout. O usuário permaneceu desautenticado após recarregar a página depois do logout.

Não foi necessário modificar o frontend, os contratos de cadastro e login, as regras de CSRF ou os contratos de respostas estruturadas. A validação está restrita à integração local atual; não demonstra o comportamento de todas as topologias de implantação cross-site.

A extensão do contrato do usuário autenticado introduziu seis testes em `CurrentUserRolesIntegrationTests`, utilizando MockMvc e o contexto completo da aplicação. Cinco falharam antes da implementação especificamente pela ausência de `$.roles`, enquanto a consulta anônima manteve 401. Após a extensão do DTO e do controller, os seis passaram, incluindo os cenários de conta regular, conta administrativa, ordenação, duplicidades, autoridades desconhecidas e ausência de inferência de papéis. As verificações de regressão relacionadas também passaram. A suíte completa em 26/12/2026 totalizou 530 testes aprovados.

A validação operacional da extensão foi realizada com o JAR executável, PostgreSQL em `metopa_test`, storage temporário e sessões HTTP independentes de duas contas sintéticas. Ambas foram cadastradas pela API com papel USER; uma delas foi preparada como ADMIN somente no banco de testes, antes do login.

| Cenário | Resultado observado |
|---------|--------------------|
| Consulta anônima e login sem CSRF | 401 e 403, respectivamente |
| Cadastro das duas contas | 201 |
| Login USER e ADMIN | 200; rotação do identificador em ambas as sessões |
| Consulta USER em `GET /api/auth/me` | 200, `username` e `roles: ["USER"]` |
| Consulta ADMIN em `GET /api/auth/me` | 200, `username` e `roles: ["USER", "ADMIN"]` |
| USER em `GET /api/admin/moderation/reports?page=0&size=10` | 403, mantendo sua sessão autenticada |
| ADMIN no mesmo endpoint | 200 |
| Reutilização dos identificadores anteriores ao login | 401 |
| Logout sem CSRF, para ambas as contas | 403; identidade e papéis preservados |
| Logout válido e consulta posterior | 200 e 401, respectivamente |
| Reutilização do identificador invalidado pelo logout | 401 |
| Sessão ADMIN após logout USER | 200, `roles: ["USER", "ADMIN"]` |

Os atributos HttpOnly, Path=/ e SameSite=Lax foram confirmados na emissão inicial e após a rotação dos cookies. As duas contas temporárias foram removidas de `metopa_test`, com confirmação de zero registros remanescentes para a validação. Não foram modificadas as exigências de CSRF, a configuração de segurança, os contratos de erro, o modelo de contas ou o schema.

Esses resultados demonstram a extensão do contrato no backend e sua correspondência com as regras administrativas existentes. A integração com os novos componentes de navegação protegida do frontend ainda será realizada na respectiva branch.

A estratégia detalhada de validação está documentada em [Testes](TESTING.md).

A implementação da interface e dos fluxos de autenticação do frontend é desenvolvida em seu próprio repositório.

Este documento estabelece os contratos do backend, sem pressupor que todos os fluxos correspondentes da interface já estejam implementados.

---

## Documentação relacionada

- [Visão geral do projeto](../README.md)
- [Arquitetura](ARCHITECTURE.md)
- [Testes](TESTING.md)
- [Repositório do frontend](https://github.com/WardAndre/metopa-frontend)
