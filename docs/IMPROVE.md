# Improve the harness
Use this file after finishing a task. Find what the user asked you to correct in this session and add it to the chapter `What will need fixing` at the end of this file.

## What will need fixing

- FE routes do not belong in BE code. When the BE has to redirect the browser to an FE page, put the address into a setting.
- Do not propose a database lock for simultaneous changes before checking that they touch the same rows. Look for a solution without locks first.
- Do not write examples into a spec that cannot happen in production.
- Do not create a "not found" exception per entity, use the shared `NotFoundException`.
- Do not write getters and setters by hand, use Lombok.
- When asking the user to choose between rules, first say what is already decided and show a table of the same examples for every option.
- Do not write UI texts about sign-in as if Google were the only option, sign-in with Facebook is planned.
- Put all new tables of one change into one Flyway migration.
