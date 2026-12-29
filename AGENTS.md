# Doma
## Kde hledat
Vždy prvni přečti `docs\spec.md`, popisuje celou aplikaci k dnesnimu dni. 

- `docs/STANDARDS_BACKEND.md`: popisuje jak psát backend (BE) kód v tomto repository. Respektuj při každém tasku, který zasahuje do BE. 
- `docs/STANDARDS_FRONTEND.md`: popisuje jak psát frontend (FE) kód v tomto repository. Respektuj při každém tasku, který zasahuje do FE.
- `docs/TECH_STACK.md`: obsahuje použité technologie
- `docs/STATUS.md`: aktuální stav projektu, nedořešené otázky
- `docs/IMPROVE.md`: popis jak vylepšovat tento harness, použij ho po dokončení každého tasku

Každá změna má svůj adresář, docs/changes/<branch name>/, obsahující `intent.md` a `plan.md`. Čti pouze adresář pro aktuální git branch. Ostatní jsou minulé změny.

Aktualizuj `docs/STATUS.md` když dokončíš práci. Když změníš nebo přidáš chování/feature, aktualizuj `docs/spec.md` tak aby popis odpovídal aktuálnímu stavu produktu. Poznámky v `STATUS.md` se nepočítají. 

Nic necomituj dokud nejsi výslovně požádán. Nepřidávej git commit ani git push do plánu. Pokud úkol zahrnoval změnu na FE, na konci úkolu spusť aplikaci a otevři ji v prohlížeči. 