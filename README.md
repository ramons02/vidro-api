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

Variáveis (valores padrão entre parênteses): `DB_URL` (`jdbc:postgresql://localhost:5432/artevidros`), `DB_USER`, `DB_PASS`, `SERVER_PORT` (`8080`), `JWT_SECRET` (obrigatória, mínimo de 32 caracteres), `COOKIE_SEGURO` (`true`; use `false` só em desenvolvimento sem HTTPS). Para criar os dois administradores iniciais com senha provisória: `ADMIN_1_NOME`, `ADMIN_1_EMAIL`, `ADMIN_1_SENHA` e as equivalentes `ADMIN_2_*`. Nunca versione senhas.

Os testes de integração usam o Docker (PostgreSQL em contêiner pelo Testcontainers).

```text
./mvnw test
./mvnw spring-boot:run
```

## Recursos prontos

- HU-01, Entrar no sistema: `POST /api/auth/login`, `POST /api/auth/renovar`, `POST /api/auth/sair`, `GET /api/auth/eu` (contrato em `../vidro-docs/specs/001-hu-01-entrar-no-sistema/contracts/auth.md`).
