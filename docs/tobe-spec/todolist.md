# Doma: rozpad na tasky

Rozpad cílového zadání ([spec.md](spec.md), [spec-vareni.md](spec-vareni.md)) na postupné změny aplikace. Každý task navazuje na předchozí a končí funkční aplikací, kterou lze spustit a ručně ověřit. Každý task zahrnuje BE (včetně Flyway migrací a OpenAPI v `docs/openapi/service.yaml`), FE a testy, pokud není uvedeno jinak.

## Přehled

| # | Task | Velikost | Závisí na |
|---|---|---|---|
| 1 | Kostra aplikace | S | — |
| 2 | Domácnost, členové a přihlášení | M | 1 |
| 3 | Recepty: základní správa | M | 2 |
| 4 | Recepty: vyhledávání, fotografie a hodnocení | M | 3 |
| 5 | Jídelníček: ruční plánování a historie | M | 4 |
| 6 | Jídelníček: automatické doporučení | L | 5 |
| 7 | Vaříme na dva dny, strávníci a porce | M | 6 |
| 8 | Nákupní seznam | L | 7 |
| 9 | Nákupní seznam v obchodě (offline, PWA) | M | 8 |
| 10 | AI odhady: cena nákupu a nutriční hodnoty | M | 8 |

---

## 1. Kostra aplikace

Malý task na ověření workflow. Neobsahuje žádnou business logiku.

**Rozsah**
- `backend/`: Spring Boot 4.2, Java 27, Maven Wrapper, adresářová struktura podle hexagonální architektury (`application/`, `domain/`, `adapters/`).
- PostgreSQL 19 v Dockeru (`docker-compose.yml`), Flyway s první prázdnou migrací, `ddl-auto=validate`.
- Endpoint `GET /api/health` popsaný v `docs/openapi/service.yaml`.
- `frontend/`: Angular 22 (standalone, zoneless), Angular Material, Tailwind 4, lokalizace `cs`.
- App shell s navigací: jediná položka **Vaření**, vybraná ve výchozím stavu, s prázdnou stránkou.
- Návod ke spuštění (README nebo `docs/`).

**Jak ověřit**
- `docker compose up`, BE a FE jdou spustit podle návodu.
- `GET /api/health` vrací OK.
- FE zobrazí navigaci s vybraným Vařením, na mobilu dole a na desktopu bokem.
- Projde build a testy BE i FE.

---

## 2. Domácnost, členové a přihlášení

**Rozsah**
- Založení domácnosti, jejímž správcem se stane zakladatel.
- Správce přidává, upravuje a odebírá členy. Člen je **dospělý** nebo **dítě**.
- Role **správce** a **člen**. Dítě nemusí mít vlastní přístup.
- Přihlášení uživatele a oddělení dat podle domácnosti.
- Výpočet výchozího počtu porcí domácnosti (dospělý 1, dítě ½), zobrazený v nastavení domácnosti.

**Před začátkem rozhodnout:** způsob přihlašování a autorizace (viz `docs/TECH_STACK.md`, „Doplní se během implementace“).

**Jak ověřit**
- Domácnost se 2 dospělými a 2 dětmi ukazuje 3 porce.
- Člen bez role správce nemůže měnit členy.
- Data jedné domácnosti nejsou vidět z jiné.

---

## 3. Recepty: základní správa

**Rozsah**
- Přidání, úprava, zobrazení a vyřazení receptu, včetně seznamu receptů.
- Recept obsahuje: název, počet porcí, suroviny (množství a jednotka), postup, čas přípravy, náročnost (snadná, střední, náročná), hlavní surovinu, štítky a vhodnost (oběd, večeře, obojí).
- Vyřazený recept se v seznamu standardně nezobrazuje a lze ho vrátit.

**Mimo rozsah:** fotografie, vyhledávání, filtrování a hodnocení (task 4), nutriční hodnoty (task 10).

**Jak ověřit**
- Recept jde založit, upravit, vyřadit a vrátit. Validace povinných polí funguje na FE i BE.

---

## 4. Recepty: vyhledávání, fotografie a hodnocení

**Rozsah**
- Vyhledávání podle názvu a filtrování podle náročnosti, času přípravy, typu jídla a štítků.
- Nahrání a zobrazení fotografie receptu.
- Hodnocení 1 až 5 hvězdičkami za každého člena. Dospělý může zadat hodnocení za dítě. Zobrazuje se průměr.

**Před začátkem rozhodnout:** kam ukládat fotografie.

**Jak ověřit**
- Filtry se dají kombinovat. Průměr hodnocení odpovídá zadaným hodnocením. Nehodnocený recept je tak označený.

---

## 5. Jídelníček: ruční plánování a historie

**Rozsah**
- Vytvoření jídelníčku: počáteční datum a délka 3, 7 nebo 14 dní.
- Mřížka obědů a večeří. Do každého jídla lze ručně vybrat libovolný nevyřazený recept, jídlo lze vyměnit nebo vyprázdnit.
- Označení jídel, kdy se nevaří (např. všední obědy).
- Uložení jídelníčku a historie jídelníčků. U receptu se zobrazuje, kdy se naposledy vařil.

**Mimo rozsah:** automatické doporučení (task 6), vaření na dva dny a porce (task 7).

**Jak ověřit**
- Jídelníček na 7 dní má 14 jídel. Jídla „nevaří se“ zůstanou prázdná. Po uložení se u receptu ukáže datum posledního vaření.

---

## 6. Jídelníček: automatické doporučení

Doporučovací logika patří do `domain/service/` a je pokrytá unit testy pro každé pravidlo.

**Rozsah**
- Výběr náročnosti zvlášť pro všední dny a víkend (výchozí všechny) a její změna u konkrétního jídla.
- Doporučení celého období jedním krokem. U každého jídla je vidět, proč bylo vybráno.
- Povinná pravidla: typ jídla, náročnost, bez opakování v období, bez vyřazených receptů.
- Preference: hodnocení (nehodnocený recept = 3,5), dlouho nevařená jídla, pestrost hlavní suroviny, kratší příprava ve všední dny, nejvýše 2 nehodnocené recepty týdně.
- Zamknutí jídla a nové doporučení zbytku. Opakovaný návrh nabídne jinou skladbu.
- Málo receptů: dotaz na přidání další úrovně náročnosti, jinak rozložení opakování co nejdál od sebe s upozorněním.

**Jak ověřit**
- S dostatkem receptů se jídla v jídelníčku na 3, 7 i 14 dní neopakují.
- Zamknutá jídla zůstanou po novém doporučení beze změny.
- S malým počtem receptů aplikace zobrazí dotaz nebo upozornění.

---

## 7. Vaříme na dva dny, strávníci a porce

**Rozsah**
- **Vaříme na dva dny:** recept obsadí stejné jídlo ve dvou po sobě jdoucích dnech. Náročnost se posuzuje podle dne vaření a doporučování to respektuje.
- Výchozí počet strávníků podle složení domácnosti.
- Úprava počtu dospělých a dětí pro celý jídelníček nebo pro jedno jídlo. Úprava nemění složení domácnosti.
- Přepočet množství surovin z receptu na skutečný počet porcí, zobrazený u jídla.

**Jak ověřit**
- Recept pro 4 porce v domácnosti se 3 porcemi a dvoudenním vařením ukáže suroviny pro 6 porcí.
- Návštěva u jednoho jídla nezmění porce ostatních jídel ani domácnost.

---

## 8. Nákupní seznam

**Rozsah**
- Vytvoření seznamu z jídelníčku za celé období.
- Sčítání stejných surovin, převod jednotek (g/kg, ml/l…), zaokrouhlení kusových surovin nahoru a sloučení tvarů názvu (rajče/rajčata).
- Úpravy: změna množství, smazání, odškrtnutí, vlastní položky.
- **„Mám doma“** s možností vrácení.
- **Stálé zásoby:** spravovatelný seznam domácnosti, automaticky vyřazené a zobrazené zvlášť.
- Přepočet po změně jídelníčku se zachováním ručních úprav, vlastních položek a voleb „mám doma“. Upozornění, když vzroste množství u položky „mám doma“.

**Před začátkem rozhodnout:** jak slučovat tvary názvu (pevný slovník, normalizace, nebo AI).

**Jak ověřit**
- 500 g a 1 kg mouky dají 1,5 kg. 2 lžíce a 100 g zůstanou zvlášť.
- Po výměně jídla v jídelníčku zůstanou ruční úpravy a „mám doma“ zachované.

---

## 9. Nákupní seznam v obchodě (offline, PWA)

**Rozsah**
- PWA: instalace na plochu, cache aplikace přes service worker.
- Režim nákupu: velké dotykové plochy, odškrtávání a jeho vrácení, koupené položky oddělené od zbývajících.
- Offline: seznam uložený v IndexedDB, změny se po obnovení spojení synchronizují na server.
- Seznam je sdílený v domácnosti.

**Jak ověřit**
- V DevTools v režimu offline jde seznam otevřít a odškrtávat. Po obnovení spojení se změny projeví u jiného člena domácnosti.

---

## 10. AI odhady: cena nákupu a nutriční hodnoty

**Rozsah**
- Integrace AI na BE přes out port (adapter vyměnitelný, v testech mock).
- **Cena:** orientační cena položek a celého nákupu v Kč podle běžných balení. Bez položek „mám doma“ a stálých zásob. Aktualizuje se po změně seznamu. Chybějící odhad se u celkové ceny uvede.
- **Nutriční hodnoty:** na porci pro dospělého (energie, bílkoviny, sacharidy, z toho cukry, tuky, z toho nasycené, vláknina, sůl), označené jako odhad. Lze je ručně přepsat, ručně upravené se bez potvrzení nepřepočítají. Recept jde uložit i bez odhadu, hodnoty se doplní později (asynchronně).

**Před začátkem rozhodnout:** poskytovatel a model AI, práce s API klíčem a limity nákladů.

**Jak ověřit**
- Seznam funguje i při nedostupné AI. Cena je označená jako orientační.
- Ručně přepsaná nutriční hodnota se po úpravě surovin bez potvrzení nezmění.
- Po dokončení tasku jsou splněna všechna akceptační kritéria MVP (spec-vareni.md, kap. 9).
