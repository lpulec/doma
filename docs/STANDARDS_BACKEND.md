# Používané standardy
Zdrojové soubory pro `backend` se nacházejí ve složce `backend/`.

## Sestavení
Používá se `maven`.

## Coding styles
- Komentáře v kódu (včetně SQL, testů a popisů v `docs/openapi/service.yaml`) piš anglicky
- Max 120 znaků na řádek, max 1 000 řádků na soubor
- Nikdy nepoužívej wildcard importy — vždy importuj konkrétní třídu
- Žádná po sobě jdoucí velká písmena v názvech: HttpClient, ne HTTPClient
- Pro test assertions a běžné utility používej static importy
- Nikdy nepoužívej System.out.println() ani System.err.println() — vždy používej SLF4J logger
- Cyclomatic complexity drž ≤ 16 na metodu — složité metody rozděl na menší
- Žádný over-engineering
    - Nevynucuj Javadoc všude — přehnané vynucování vytváří šum, který přehluší skutečnou dokumentaci. Javadoc pouze tam, kde logika není zřejmá.
- Upřednostňuj streamy před cykly. Každá netriviální stream pipeline musí mít komentář vysvětlující, co dělá — streamy mohou být na první pohled těžko čitelné.
- Nikdy nevracej z metody null — vracej Optional<T>
- Pro povinné parametry v konstruktorech a public metodách používej Objects.requireNonNull()
- Pro víceřádkové stringy používej text blocks
- Pro data carriers používej record

## Mapování objektů
- Veškerá mapovací logika patří do package mapper/ — nikdy přímo do controllerů nebo services
- VŽDY používej MapStruct s componentModel = "spring" — žádnou jinou mapper knihovnu
- Entity nikdy nepřekračují service boundary — services vracejí DTO přes mappery
- Jeden mapper na aggregate root (UserMapper, OrderMapper)

# Databáze
- Pro DB migrace používej Flyway skripty
- Všechny relationships defaultně FetchType.LAZY — nevyjednatelné
- ddl-auto=validate
- JPA entity nejsou domain objekty — používej pro ně mappery
- Používej DDD aggregates — modifikace aggregates pouze přes AggregateRoot (pouze pokud to může ovlivnit performance, zeptej se mě a použij samostatné repositories)

## Architektura
Aplikace používá **Hexagonal** architekturu. Struktura aplikace, její vrstvy:
- application/
    - ports/
        - in/ - pojmenování tříd: `*UseCase.java`
            - bez business logiky, pouze orchestrace
        - out/ - pojmenování tříd: `*Port.java`
            - pouze interface, který je implementován adapterem
    - service/
- domain/ - pure Java, bez frameworků
    - model/ - entities a value objects
    - service/ - business pravidla
- adapters: implementace portů
    - in/
        - např. controllers (nikdy neobsahují business logiku, pouze delegují na UseCase port)
    - out/
        - implementace `out` portů

## API Design
RESTful endpointy zdokumentované v `docs\openapi\service.yaml`.

## Testování
Bude dospecifikováno ATDD a TDD workflow.

## Upřednostňované datové typy

### Peníze, částky
Používej datový typ BigDecimal s přesností na 2 desetinná místa. Zaokrouhlování HALF_UP. Měna je hardcoded globální konstanta na CZK. Přesnost je také globální konstanta. Překlad na `Kč` se řeší na FE.
