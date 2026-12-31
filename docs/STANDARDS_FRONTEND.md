# Standards
The source files for `frontend` are in the `frontend/` folder. Follow these rules in every task. If they conflict with the assignment or the project documentation, stop and ask.

## Workflow

1. **Read first, then write.** Go through `docs/spec.md`, the specification of the affected area (e.g. `docs/tobe-spec/spec-stravovani.md`), `docs/TECH_STACK.md` and the related code. Stick to established patterns, do only what is in the assignment, and do not make up business rules.

2. **Done means verified.** `ng lint`, `ng test --watch=false` and `ng build` pass without errors and warnings and the UI is checked at both mobile and desktop widths. Do not disable or bend tests to make them pass. At the end, summarize what changed and what remains open.

## Technologies and structure

3. **Modern Angular 22.** Standalone components (without `standalone: true`), zoneless, default OnPush (do not set it by hand), `inject()` instead of constructor injection, `@Service()` for new singletons. No NgModules or deprecated APIs. When you are not sure about an API, verify it on angular.dev or through the Angular CLI MCP (`ng mcp`).

4. **Dependencies.** Use Angular, CDK and Angular Material first. A new library or an upgrade to a higher major version only after approval. Create new files with `ng generate`.

5. **Structure by feature areas.** Load the routes of each area lazily.
   ```
   src/app/
     core/       # once per application: auth, interceptors, configuration, layout
     shared/     # reusable UI, pipes, directives without business logic
     features/
       recipes/
         recipes.routes.ts
         pages/  # routed components, orchestration
         ui/     # presentational components
         data/   # API services, state, models, mapping
   ```

6. **Dependency boundaries.** A feature may import from `core` and `shared`, never from another feature. `shared` imports from neither `core` nor `features`. Move code to `shared` only once a second feature needs it.

7. **Naming.** Files in kebab-case without type suffixes (`recipe-detail.ts` → `RecipeDetail`, `recipe-api.ts` → `RecipeApi`), with the exception of `-guard`, `-interceptor` and `-pipe`. Selector prefix `doma-`. No catch-all `utils.ts` or `helpers.ts`. Code and comments (including tests and e2e) in English, UI texts in Czech.

8. **Strict TypeScript.** `strict` and `strictTemplates` enabled, no `any` (use `unknown`), no `!` without a justification. `readonly` for inputs, outputs and queries, `protected` for members used only by the template. Prettier formatting, angular-eslint linting.

## Components, state, forms

9. **Components** are small and have a single responsibility. `pages` load data and control the flow, `ui` components only receive `input()` and report `output()` (two-way `model()`). Host bindings belong in `host`, not in `@HostBinding` and `@HostListener`.

10. **Templates** without complex logic: `@if`, `@switch`, `@defer`, `@for` with `track` by ID. Computations belong in `computed()`, not in methods called from the template. `[class]` and `[style]` instead of `ngClass` and `ngStyle`.

11. **State through signals.** `signal`, `computed`, `linkedSignal`, changes through `set` and `update`. `effect()` only for side effects, not for copying state. Shared state is held by a service of the given feature, which exposes it as read-only. Use RxJS for real streams of events. Do not introduce NgRx without approval.

12. **Forms** use Signal Forms with a typed model and validation in the schema. Show errors next to fields (including those from the server) and prevent double submission while saving.

## Communication with the backend

13. **API layer.** Components do not call `HttpClient` directly, only `*-api.ts` services in `data/`. Reads through `httpResource` (check `hasValue()` before `value()`), writes through `HttpClient`. The base address `/api` is set in one place.

14. **Contract.** Generate DTO types from the OpenAPI specification of the backend and do not edit the generated code. Introduce a separate UI model only where it differs from the DTO. Do not make up a missing endpoint or field, report it.

15. **Errors and states.** A functional interceptor handles common errors (401, 403, 5xx, network failure) and expects the ProblemDetail format (RFC 9457). Every screen with data has a loading state, an empty state and an error with an option to retry.

16. **Security.** There are no secrets or API keys in the frontend (only the backend calls OpenRouter). Do not store tokens in `localStorage`, an HttpOnly cookie is preferred. Do not use `bypassSecurityTrust*`. Guards serve UX only, permissions are enforced by the backend.

## Design and quality

17. **Consistent design.** Angular Material (Material 3) with a custom theme, light and dark mode. Colours, spacing, rounding and typography only through tokens (CSS variables). Styles in SCSS next to the component, without `::ng-deep`. Build a repeated element once in `shared`.

18. **Mobile-first UX.** Design for the phone first (the shopping list is checked off in the shop). Touch targets of at least 44 × 44 px, immediate response to actions, a confirmation or an undo option for destructive actions.

19. **Accessibility and performance.** WCAG 2.2 AA: semantic HTML, keyboard control, focus management, contrast, ARIA only where HTML is not enough. Images through `NgOptimizedImage`, heavy parts through `@defer`, watch the bundle budgets.

20. **Tests.** Vitest for logic, state and behaviour of components from the user's point of view, mock HTTP through `provideHttpClientTesting`. Playwright for key flows (e.g. meal plan → shopping list). Add a regression test to every bug fix.
