# Doma: zadání oblasti Vaření

Tato oblast je součástí aplikace Doma. Společná pravidla domácnosti a uživatelů, navigace a účel aplikace jsou popsány v [spec.md](spec.md).

## 1. Účel oblasti

**Vaření** pomáhá rodině plánovat obědy a večeře. Udržuje rodinné recepty, navrhne jídelníček na 3, 7 nebo 14 dní a připraví k němu nákupní seznam s orientační cenou nákupu.

**Řeší tyto problémy:**
- opakované rozhodování, co vařit,
- stále stejná jídla,
- zapomenuté suroviny a zbytečný nákup toho, co už doma je.

**Cíle:**
- Jídelníček na týden i s nákupním seznamem vznikne do 5 minut.
- Pokud je dost receptů, jídla se v plánovaném období neopakují.
- Nákupní seznam se pohodlně používá přímo v obchodě.

## 2. Typický průběh

1. Rodina založí domácnost a zadá její členy.
2. Přidá recepty a ohodnotí je.
3. Zvolí období a náročnost přípravy a nechá si doporučit jídelníček.
4. Jídelníček upraví podle chuti.
5. Zkontroluje počet strávníků.
6. Vytvoří nákupní seznam, označí, co má doma, a zkontroluje odhad ceny.
7. V obchodě nakupuje a odškrtává položky.
8. Po jídle případně upraví hodnocení.

## 3. Recepty a hodnocení

- Recept lze přidat, upravit, vyřadit, vyhledat a filtrovat, mimo jiné podle náročnosti a času přípravy.
- Recept obsahuje název, počet porcí, suroviny s množstvím a jednotkou, postup, čas přípravy, náročnost přípravy, hlavní surovinu, štítky a fotografii.
- Náročnost má tři úrovně: **snadná, střední a náročná**. Určuje ji ten, kdo recept zadává.
- U receptu je určeno, zda se hodí k obědu, k večeři, nebo k obojímu.
- Každý člen může recept hodnotit 1 až 5 hvězdičkami, zobrazuje se průměr.

## 4. Jídelníček

- Uživatel zvolí počáteční datum a délku období: 3, 7 nebo 14 dní.
- Plánují se obědy a večeře, na každé z nich jeden recept.
- Lze označit, kdy se nevaří (např. všední obědy v práci a ve škole).
- **Náročnost přípravy:** před doporučením lze vybrat jednu nebo více úrovní, zvlášť pro všední dny a pro víkend. Výchozí jsou všechny. U konkrétního jídla lze volbu změnit a nechat ho navrhnout znovu.
- Aplikace doporučí celé období jedním krokem a u každého jídla ukáže, proč ho vybrala.
- Uživatel může jídlo vyměnit, vybrat ručně, zamknout a zbytek nechat navrhnout znovu.
- **Vaříme na dva dny:** recept obsadí stejné jídlo ve dvou po sobě jdoucích dnech (např. oběd v sobotu a v neděli) a suroviny se počítají pro obě. Pro náročnost rozhoduje den, kdy se vaří.
- Uložené jídelníčky slouží jako historie, podle které se pozná, kdy se jídlo vařilo naposled.

## 5. Pravidla doporučování

**Při automatickém doporučení vždy platí:**
1. Recept odpovídá typu jídla (oběd nebo večeře).
2. Recept odpovídá zvolené náročnosti.
3. Recept se v období neopakuje, s výjimkou vaření na dva dny.
4. Vyřazené recepty se nenabízejí.

Ručně lze vybrat kterýkoli nevyřazený recept.

**Aplikace upřednostňuje:**
- lépe hodnocené recepty,
- jídla, která se dlouho nevařila,
- pestrost: stejná hlavní surovina ne v obědě i večeři téhož dne a ne dva dny po sobě,
- ve všední dny recepty s kratší přípravou.

**Nové recepty:** nehodnocený recept se posuzuje jako průměrný (3,5 hvězdičky). Je-li dost hodnocených receptů, navrhnou se nejvýše 2 nehodnocené týdně.

**Opakovaný návrh:** nové doporučení nabídne jinou skladbu jídel.

**Málo receptů:** bez opakování a vaření na dva dny je potřeba až 6 receptů na 3 dny, 14 na týden a 28 na 14 dní. Pokud chybí jen recepty zvolené náročnosti, aplikace se nejdřív zeptá, zda smí přidat další úroveň. Jinak rozloží opakování co nejdál od sebe a upozorní na to.

## 6. Strávníci a porce

- Výchozí počet porcí vychází ze složení domácnosti: dospělý je 1 porce, dítě ½ porce. Příklad: 2 dospělí a 2 děti jsou 3 porce.
- Před nákupem lze počet dospělých a dětí upravit, a to pro celé období nebo jen pro konkrétní jídlo (např. návštěva).
- Úprava platí jen pro daný jídelníček a nemění složení domácnosti.
- Množství surovin z receptu se přepočítá na skutečný počet porcí.

## 7. Nákupní seznam

### Vytvoření
- Seznam vzniká z jídelníčku za celé zvolené období.
- Stejné suroviny se sečtou.
- Různé jednotky se sečtou, pokud je lze převést (např. g a kg), jinak zůstanou zvlášť.
- Kusové suroviny (např. vejce) se zaokrouhlují nahoru.
- Surovina pod různými tvary názvu (rajče, rajčata) se vede jen jednou.

### Úpravy
- Položce lze změnit množství, lze ji smazat nebo odškrtnout.
- Lze přidat vlastní položku, i mimo recepty (např. drogerii).
- **„Mám doma“** vyřadí položku ze seznamu, lze ji vrátit.
- **Stálé zásoby** (sůl, pepř, olej…) se vyřazují automaticky a zobrazují se zvlášť. Domácnost si jejich přehled upravuje.

### Po změně jídelníčku
- Seznam se přepočítá a zachová ruční úpravy, vlastní položky i volby „mám doma“.
- Pokud u položky „mám doma“ vzroste potřebné množství, aplikace na to upozorní.

### V obchodě
- Seznam je sdílený v domácnosti a jde používat na mobilu i bez signálu.
- Položky se odškrtávají přímo v aplikaci. Odškrtnutí lze vrátit a koupené položky jsou oddělené od zbývajících.

### Odhad ceny nákupu
- Umělá inteligence odhadne cenu jednotlivých položek i celého nákupu v Kč.
- Odhad vychází z běžných balení, která je potřeba koupit.
- Položky „mám doma“ a stálé zásoby se nezapočítávají.
- Po změně seznamu se odhad aktualizuje.
- Cena je označená jako **orientační**, nevychází z aktuálních cen konkrétního obchodu.
- Pokud u některé položky odhad chybí, aplikace to u celkové ceny uvede. Seznam funguje i bez odhadu.

## 8. Nutriční informace

- U receptu se zobrazuje na porci pro dospělého: energie, bílkoviny, sacharidy (z toho cukry), tuky (z toho nasycené), vláknina a sůl.
- Hodnoty automaticky odhadne umělá inteligence podle surovin a jsou označené jako **odhad**.
- Hodnoty lze ručně přepsat. Ručně upravené se bez potvrzení nepřepočítají.
- Pokud odhad není hned k dispozici, recept jde uložit a hodnoty se doplní později.

## 9. Akceptační kritéria MVP

- [ ] Při dostatku receptů nemá jídelníček na 3, 7 ani 14 dní nechtěné opakování.
- [ ] Jídelníček obsahuje obědy i večeře a respektuje místa, kde se nevaří.
- [ ] Automatické doporučení respektuje zvolenou náročnost a jinou úroveň použije jen se souhlasem uživatele.
- [ ] Počet porcí odpovídá složení domácnosti a jde před nákupem upravit.
- [ ] Nákupní seznam správně sčítá suroviny podle počtu porcí.
- [ ] Ruční úpravy a volby „mám doma“ zůstanou i po přepočtu seznamu.
- [ ] Položky jde v obchodě odškrtávat i bez signálu.
- [ ] Nákupní seznam ukazuje orientační cenu nákupu v Kč a po změně položek ji aktualizuje.
- [ ] Recept zobrazuje odhad nutričních hodnot, který jde ručně upravit.

## 10. Doporučené další funkce Vaření

### Doporučuji zařadit jako první
- **Import receptu z URL, textu nebo fotky** s kontrolou před uložením. Výrazně usnadní naplnění aplikace recepty.
- **Živě sdílený nákupní seznam**, když v obchodě nakupují dva lidé najednou.
- **Výzva k hodnocení po jídle** a přehledná historie vaření.

### Další rozšíření
- Alergie a diety.
- Plánování snídaní a svačin.
- „Vař z toho, co je doma“ a využití zbytků.
- Hlasování a přání členů rodiny.
- **Seřazení seznamu podle trasy v obchodě:** umělá inteligence přiřadí každé surovině kategorii (např. zelenina, pečivo, mléčné výrobky) a seznam se podle kategorií seřadí pro co nejkratší cestu obchodem. Pořadí kategorií lze upravit podle oblíbeného obchodu.
- **Napojení na Rohlik.cz:** z nákupního seznamu se připraví košík. Uživatel zkontroluje vybrané produkty a objednávku potvrdí a zaplatí na Rohlíku.
- Zohlednění sezónnosti surovin.
- Zásoby s množstvím a datem spotřeby, čtení čárových kódů.
- Týdenní nutriční přehled.
- Režim vaření (velké písmo, nezhasínající displej, časovače).
- Tisk jídelníčku a jeho přenos do kalendáře.

### Zatím se s nimi nepočítá
- Veřejné sdílení receptů.
- Objednávky z jiných e-shopů než Rohlik.cz.
- Dietologické nebo zdravotní poradenství.
