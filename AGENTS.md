# Doma
## Language
Use only English: documentation, plans, specs, code, comments and communication with the user. The only exception is the text of the application UI, which is in Czech. Quote UI texts in documentation exactly as they appear in the application.

## Where to look
Always read `docs\spec.md` first, it describes the whole application as of today.

- `docs/STANDARDS_BACKEND.md`: describes how to write backend (BE) code in this repository. Follow it in every task that touches the BE.
- `docs/STANDARDS_FRONTEND.md`: describes how to write frontend (FE) code in this repository. Follow it in every task that touches the FE.
- `docs/TECH_STACK.md`: contains the technologies used
- `docs/STATUS.md`: current state of the project, unresolved questions
- `docs/IMPROVE.md`: describes how to improve this harness, use it after finishing every task

Every change has its own directory, docs/changes/<branch name>/, containing `intent.md` and plans. Read only the directory for the current git branch. The others are past changes. If a change includes both FE and BE changes, always create separate plans for API, FE and BE. Always name them `plan-api.md`, `plan-fe.md` and `plan-be.md`. Plan for BE is made by `/discover` skill with `intent.md` as an input. Technical details and decesions for BE implemantation store to `docs/changes/<branch name>/plan-be-technical-decisions.md`. `plan-be.md` contains only rules and examples (output of `discover` skill).

Update `docs/STATUS.md` when you finish your work. When you change or add behaviour or a feature, update `docs/spec.md` so that the description matches the current state of the product. Notes in `STATUS.md` do not count.

Do not commit anything until you are explicitly asked to. Do not add git commit or git push to the plan. If the task included a change to the FE, start the application at the end of the task and open it in the browser.
