# Doma: business zadání

## 1. Účel aplikace

Doma je aplikace pro organizaci rodinných záležitostí. Tvoří ji samostatné oblasti, které sdílejí jednu domácnost a její členy. MVP obsahuje jedinou oblast, **Vaření**, která je popsána v [spec-vareni.md](spec-vareni.md). Další oblasti, například Úkoly nebo Úklid, lze doplnit později. Součástí bude i navigace, jejiž výchozí vybraná hodnota bude právě **Vaření**. Ostatní kategorie zde nebudou.

## 2. Domácnost a uživatelé

Tato část je společná pro celou aplikaci.

- Domácnost sdílí data všech oblastí.
- Každý člen je veden jako **dospělý** nebo **dítě**.
- **Správce** spravuje domácnost a její členy.
- **Člen** používá jednotlivé oblasti. Ve Vaření pracuje s recepty, jídelníčkem a nákupem a hodnotí jídla.
- Dítě nemusí mít vlastní přístup, hodnocení za něj může zadat dospělý.

Oblast Vaření je popsána v [spec-vareni.md](spec-vareni.md).

## 3. Doporučené další funkce mimo rozsah MVP

### Nové oblasti aplikace
- **Úkoly:** rozdělování a sledování úkolů mezi členy.
- **Úklid:** pravidelné práce a rozpis, kdo co dělá.
- **Rodinný kalendář.**
- **Termíny a připomínky** (narozeniny, lékařské prohlídky, STK).
- **Rozpočet domácnosti.**

### Zatím se s nimi nepočítá
- Samostatná mobilní aplikace z obchodu s aplikacemi.
