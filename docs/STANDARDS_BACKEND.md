# Standards
The source files for `backend` are in the `backend/` folder. The backend is a stateless Spring Boot application.

## Build
`maven` is used.

## Coding styles
- Write comments in code (including SQL, tests and descriptions in `docs/openapi/service.yaml`) in English
- Max 120 characters per line, max 1,000 lines per file
- Never use wildcard imports — always import the specific class
- No consecutive capital letters in names: HttpClient, not HTTPClient
- Use static imports for test assertions and common utilities
- Never use System.out.println() or System.err.println() — always use an SLF4J logger
- Keep cyclomatic complexity ≤ 16 per method — split complex methods into smaller ones
- No over-engineering
    - Do not enforce Javadoc everywhere — excessive enforcement creates noise that drowns out the real documentation. Javadoc only where the logic is not obvious.
- Prefer streams over loops. Every non-trivial stream pipeline must have a comment explaining what it does — streams can be hard to read at first glance.
- Never return null from a method — return Optional<T>
- Use Objects.requireNonNull() for required parameters in constructors and public methods
- Use text blocks for multi-line strings
- Use record for data carriers
- Use Lombok (except @Data) for setters, getters a constructors
- Use the single `NotFoundException` for anything that is not found, never an exception per entity

## Object mapping
- All mapping logic belongs in the mapper/ package — never directly in controllers or services
- ALWAYS use MapStruct with componentModel = "spring" — no other mapper library
- Entities never cross the service boundary — services return DTOs through mappers
- One mapper per aggregate root (UserMapper, OrderMapper)

# Database
- Use Flyway scripts for DB migrations
- All relationships default to FetchType.LAZY — non-negotiable
- ddl-auto=validate
- JPA entities are not domain objects — use mappers for them
- Use DDD aggregates — modify aggregates only through the AggregateRoot (only if this can affect performance, ask me and use separate repositories)

## Architecture
The application uses the **Hexagonal** architecture. The structure of the application, its layers:
- application/
    - ports/
        - in/ - class naming: `*UseCase.java`
            - no business logic, orchestration only
        - out/ - class naming: `*Port.java`
            - only an interface, implemented by an adapter
    - service/
- domain/ - pure Java, no frameworks
    - model/ - entities and value objects
    - service/ - business rules
- adapters: implementations of the ports
    - in/
        - e.g. controllers (never contain business logic, only delegate to a UseCase port)
    - out/
        - implementations of the `out` ports

## API Design
RESTful endpoints documented in `docs\openapi\service.yaml`. Address resources in the API by their ID (UUID), even when it can be derived from the signed-in user.

## Testing
The ATDD and TDD workflow will be specified later.

## Preferred data types

### Money, amounts
Use the BigDecimal data type with a precision of 2 decimal places. HALF_UP rounding. The currency is a hardcoded global constant set to CZK. The precision is a global constant too. Translation to `Kč` is handled on the FE.
