# vidro-api

API REST da Arte Vidros (sistema interno, empresa única; JWT, PostgreSQL).

Stack: **Java 25 + Spring Boot 4 + PostgreSQL**, acesso a dados com `JdbcTemplate` e migrações Flyway. Especificações e constituição em `../vidro-docs` (`specs/` e `.specify/memory/constitution.md`).

## Estrutura

```text
src/main/java/br/com/artevidros/
├── core/        classes genéricas (BaseModel, GenericService, GenericController, ApiResponse, exceções)
├── config/      DatabaseConfig e PerfilHerdadoConfig (protege as rotas herdadas do GenericController)
└── business/    um pacote por módulo, estendendo o core
src/main/resources/db/migration/   migrações Flyway (V<HU>_<n>__descricao.sql)
```

Regras: controller sem regra de negócio, service sem SQL, repository sem regra de negócio; todo controller declara `@PreAuthorize` na classe; resposta sempre em DTO dentro de `ApiResponse`.

## Executar

Variáveis (valores padrão entre parênteses): `DB_URL` (`jdbc:postgresql://localhost:5432/artevidros`), `DB_USER`, `DB_PASS`, `SERVER_PORT` (`8080`), `JWT_SECRET` (obrigatória, mínimo de 32 caracteres), `ARTE_VIDROS_CHAVE_DADOS` (obrigatória, mínimo de 32 caracteres: chave que cifra os dados pessoais no banco, LGPD; sem ela a API não sobe; guarde fora do git e faça cópia segura, pois sem a chave os dados cifrados não podem ser lidos; para trocá-la, informe a antiga em `ARTE_VIDROS_CHAVE_DADOS_ANTERIOR` até regravar os dados), `COOKIE_SEGURO` (`true`; use `false` só em desenvolvimento sem HTTPS). Para criar o administrador padrão na primeira subida: `ADMIN_INICIAL_SENHA` (obrigatória para a carga; sem ela nada é criado e a API só registra isso) e `ADMIN_INICIAL_EMAIL` (padrão `admin@artevidros.com`). A senha é provisória: a troca é exigida no primeiro acesso e vale por 7 dias. Nunca versione senhas.

Os arquivos que a API grava em disco (PDFs de proposta, assinaturas, fotos do projeto 3D) ficam cifrados em repouso (AES-256-GCM, mesma chave dos dados do banco, com cabeçalho `AVC1`). A leitura aceita arquivos antigos em claro, e a rotina de proteção de dados do módulo de privacidade os cifra e regrava os de chave anterior. Não há variável nova.

### Carga inicial e recomendação de segurança

1. Suba a API com `ADMIN_INICIAL_SENHA` definida; ela cria o usuário "Administrador" com o e-mail padrão, se ainda não existir.
2. Entre com ele, troque a senha e, na tela de usuários, cada um dos dois donos cria o seu próprio login.
3. Recomendação de segurança: depois que os donos criarem os seus logins, desativem o `admin@artevidros.com` na tela de usuários, porque o e-mail é previsível.

Os testes de integração usam o Docker (PostgreSQL em contêiner pelo Testcontainers).

```text
./mvnw test
./mvnw spring-boot:run
```

## Recursos prontos

- HU-01, Entrar no sistema: `POST /api/auth/login`, `POST /api/auth/renovar`, `POST /api/auth/sair`, `GET /api/auth/eu` (contrato em `../vidro-docs/specs/001-hu-01-entrar-no-sistema/contracts/auth.md`).
