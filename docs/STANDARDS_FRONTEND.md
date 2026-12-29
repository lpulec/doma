# Používané standardy
Zdrojové soubory pro `frontend` se nacházejí ve složce `frontend/`. Tato pravidla dodržuj při každém úkolu. Pokud jsou v rozporu se zadáním nebo dokumentací projektu, zastav se a zeptej se.

## Postup práce

1. **Nejdřív čti, potom piš.** Projdi `docs/spec.md`, specifikaci dotčené oblasti (např. `docs/spec-vareni.md`), `docs/TECH_STACK.md` a související kód. Drž se zavedených vzorů, dělej jen to, co je v zadání, a business pravidla si nedomýšlej.

2. **Hotovo znamená ověřeno.** Projde `ng lint`, `ng test --watch=false` i `ng build` bez chyb a varování a UI je zkontrolované na mobilní i desktopové šířce. Testy nevypínej ani neohýbej, aby prošly. Na konci shrň, co se změnilo a co zůstává otevřené.

## Technologie a struktura

3. **Moderní Angular 22.** Standalone komponenty (bez `standalone: true`), zoneless, výchozí OnPush (nenastavuj ho ručně), `inject()` místo injekce v konstruktoru, `@Service()` pro nové singletony. Žádné NgModules ani zastaralá API. Když si API nejsi jistý, ověř ho na angular.dev nebo přes Angular CLI MCP (`ng mcp`).

4. **Závislosti.** Nejdřív využij Angular, CDK a Angular Material. Novou knihovnu nebo přechod na vyšší major verzi jen po schválení. Nové soubory zakládej přes `ng generate`.

5. **Struktura podle funkčních oblastí.** Routy každé oblasti načítej lazy.
   ```
   src/app/
     core/       # jednou za aplikaci: auth, interceptory, konfigurace, layout
     shared/     # znovupoužitelné UI, pipes, direktivy bez business logiky
     features/
       recipes/
         recipes.routes.ts
         pages/  # routované komponenty, orchestrace
         ui/     # prezentační komponenty
         data/   # API služby, stav, modely, mapování
   ```

6. **Hranice závislostí.** Feature smí importovat z `core` a `shared`, nikdy z jiné feature. `shared` neimportuje z `core` ani `features`. Kód přesuň do `shared` až ve chvíli, kdy ho potřebuje druhá feature.

7. **Pojmenování.** Soubory v kebab-case bez typových přípon (`recipe-detail.ts` → `RecipeDetail`, `recipe-api.ts` → `RecipeApi`), výjimkou jsou `-guard`, `-interceptor` a `-pipe`. Prefix selektorů `doma-`. Žádné sběrné `utils.ts` nebo `helpers.ts`. Kód a komentáře (včetně testů a e2e) anglicky, texty v UI česky.

8. **Přísný TypeScript.** Zapnuté `strict` a `strictTemplates`, žádné `any` (použij `unknown`), žádné `!` bez zdůvodnění. `readonly` pro inputy, outputy a queries, `protected` pro členy používané jen šablonou. Formátování Prettier, lint angular-eslint.

## Komponenty, stav, formuláře

9. **Komponenty** jsou malé a mají jednu odpovědnost. `pages` načítají data a řídí tok, `ui` komponenty jen přijímají `input()` a hlásí `output()` (obousměrně `model()`). Host bindingy patří do `host`, ne do `@HostBinding` a `@HostListener`.

10. **Šablony** bez složité logiky: `@if`, `@switch`, `@defer`, `@for` s `track` podle ID. Výpočty patří do `computed()`, ne do metod volaných ze šablony. `[class]` a `[style]` místo `ngClass` a `ngStyle`.

11. **Stav přes signály.** `signal`, `computed`, `linkedSignal`, změny přes `set` a `update`. `effect()` jen pro vedlejší efekty, ne pro kopírování stavu. Sdílený stav drží služba dané feature a ven ho vystavuje jen pro čtení. RxJS použij pro skutečné proudy událostí. NgRx nezaváděj bez schválení.

12. **Formuláře** dělej přes Signal Forms s typovaným modelem a validací ve schématu. Chyby zobrazuj u polí (i ty ze serveru) a během ukládání zabraň dvojímu odeslání.

## Komunikace s backendem

13. **API vrstva.** Komponenty nevolají `HttpClient` přímo, jen služby `*-api.ts` v `data/`. Čtení přes `httpResource` (před `value()` ověř `hasValue()`), zápisy přes `HttpClient`. Základní adresa `/api` je nastavená na jednom místě.

14. **Kontrakt.** Typy DTO generuj z OpenAPI specifikace backendu a generovaný kód neupravuj. Vlastní UI model zaveď jen tam, kde se od DTO liší. Chybějící endpoint nebo pole si nevymýšlej, nahlas to.

15. **Chyby a stavy.** Funkční interceptor řeší společné chyby (401, 403, 5xx, výpadek sítě) a očekává formát ProblemDetail (RFC 9457). Každá obrazovka s daty má stav načítání, prázdný stav a chybu s možností opakovat.

16. **Bezpečnost.** Ve frontendu nejsou žádná tajemství ani API klíče (OpenRouter volá jen backend). Tokeny neukládej do `localStorage`, přednost má HttpOnly cookie. Nepoužívej `bypassSecurityTrust*`. Guardy slouží jen k UX, oprávnění vynucuje backend.

## Design a kvalita

17. **Jednotný design.** Angular Material (Material 3) s vlastním tématem, světlý i tmavý režim. Barvy, rozestupy, zaoblení a typografie jen přes tokeny (CSS proměnné). Styly v SCSS u komponenty, bez `::ng-deep`. Opakující se prvek udělej jednou v `shared`.

18. **Mobile-first UX.** Navrhuj nejdřív pro telefon (nákupní seznam se odškrtává v obchodě). Dotykové plochy alespoň 44 × 44 px, okamžitá odezva na akce, u destruktivních akcí potvrzení nebo možnost vrácení.

19. **Přístupnost a výkon.** WCAG 2.2 AA: sémantické HTML, ovládání klávesnicí, správa focusu, kontrast, ARIA jen kde HTML nestačí. Obrázky přes `NgOptimizedImage`, těžké části přes `@defer`, hlídej bundle budgets.

20. **Testy.** Vitest pro logiku, stav a chování komponent z pohledu uživatele, HTTP mockuj přes `provideHttpClientTesting`. Playwright pro klíčové průchody (např. jídelníček → nákupní seznam). Ke každé opravě chyby přidej regresní test.