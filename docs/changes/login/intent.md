# 2. Household, members and sign-in

## Scope

- Creating a household, whose administrator becomes the founder.
- The administrator adds, edits and removes members. A member is an **adult** or a **child**.
- The roles **administrator** and **member**. A child does not have to have their own access and cannot be an administrator.
- User sign-in and separation of data by household:
  - a sign-in form for one test user whose password hash is in the configuration (or another easily testable way, see the [proposal](#test-user-sign-in)),
  - a second option: signing in with a Google account.
- The **Vaření** section is renamed to **Stravování** and has a subsection **Recepty**.
- A new look of the FE: colour palette, layout and navigation according to the chapter [FE design](#fe-design).

## How to verify

- A member without the administrator role cannot change members.
- Data of one household are not visible from another, even when someone knows its ID.
- A child cannot be given the administrator role, not even by calling the API directly.
- A new user with a Google account and no household can create their own. A member with a pre-filled e-mail sees an invitation after signing in, which they accept or decline. Until they accept, they have no access to the household.
- Restarting the BE does not sign the user out.
- The navigation, heading and page title show **Stravování**, the selected subsection **Recepty** is below the heading. The word „Vaření“ no longer appears in the UI.
- `/` leads to `/stravovani/recepty`.
- The layout matches [layout.png](design/layout.png) at widths of 390, 1024 and 1280 px, in light and dark mode.

## Test user sign-in

The proposal keeps the password hash in the configuration, but allows a **list** instead of a single user. With a single user, neither of the first two points above can be verified.

- The configuration contains the e-mail and the bcrypt hash of the password. The password itself is not in it.
- Locally one user is enough. Integration tests set up three: an administrator and a member of household A and an administrator of household B.
- The form works only with the `local` or `test` profile enabled. Elsewhere it is not shown and the endpoint does not exist, only Google remains.
- After signing in, both methods behave the same: a signed token in an HttpOnly cookie, nothing in `localStorage`. The BE is stateless and keeps nothing in memory.

## Navigation

- Navigation item, heading and title: **Stravování**, icon `restaurant`.
- Subsection **Recepty**, icon `menu_book`. Subsections are tabs below the page heading, the same at all widths.
- The default page `/` and `/stravovani` both lead to `/stravovani/recepty`.

## FE design

### Colour palette

**Modrotisk:** indigo and yolk yellow ([preview](design/modrotisk/preview.png), [tokens](design/modrotisk/palette.css)). The warm colours of food photos stand out on a cool base, and the palette also suits future areas other than food.

It has light and dark mode as Angular Material tokens (`--mat-sys-*`). Text contrast meets WCAG 2.2 AA (at least 4.5 : 1), which is guarded by the generator.

### Layout and navigation

All screens are in [layout.png](design/layout.png).

| Width | Navigation | Main action of the page |
|---|---|---|
| up to 767 px | floating bar at the bottom | a separate button next to the bar, within reach of the thumb |
| 768 to 1199 px | narrow rail on the left, icons with labels | a button next to the heading |
| from 1200 px | side panel of 248 px, icons and text in a row | a button next to the heading |

- Navigation items: **Stravování** (default) and **Domácnost**.
- The avatar of the signed-in user is at the top right on mobile, otherwise at the bottom of the navigation. It opens a menu with sign-out.
- Sign-in, invitation and creating a household have no navigation.
- From 768 px the content lies on a rounded panel on a tinted background. On mobile it spans the full width.

### Screens

- **Sign-in:** e-mail and password, below them „Pokračovat přes Google“. On desktop a motif of house windows on the left, on mobile at the top.
- **Invitation:** shown after signing in to a user without a household who has been invited by one. The options are „Připojit se“, „Odmítnout“ and „Založit vlastní domácnost“.
- **Creating a household:** shown after signing in to a user without a household and without an invitation. Household name and the user's own name.
- **Household:** a list of members with type, role and invitation state. The administrator has a menu with „Upravit“ and „Odebrat“ on each member. A member without the administrator role sees the same list without actions.
- **Adding and editing a member:** a bottom sheet on mobile, a dialog from 768 px. For a child the e-mail is optional and the role choice is not shown.
- **Stravování:** heading, the Recepty tab and an empty state in it.

### Modern elements

- The shape of an arch (window, door) as a common motif of the logo, avatars and empty states.
- A segmented switch instead of a dropdown for choices with two values.
- A smooth transition between pages through View Transitions (`withViewTransitions()`), disabled with `prefers-reduced-motion`.
- A skeleton in the shape of the content while loading.
- Removing a member requires a confirmation. The result of an action is announced by a snackbar.
- The **Figtree** font instead of Roboto, including Czech diacritics.
- Touch targets of at least 44 × 44 px, visible focus, state never expressed by colour alone.

## Decisions

1. **Palette.** Modrotisk.
2. **How a member gets into a household.** The administrator fills in an e-mail for the member, and after signing in with an account with that e-mail (verified for Google) an invitation is shown. The member accepts or declines it. Nothing is sent by e-mail.
3. **Last administrator.** They can neither be removed nor lose the role until someone else is an administrator.
4. **Multiple households.** For now a user belongs to one at most. The household ID (UUID) is part of the API, however, so that more can be allowed later.
5. **Household in the navigation.** `docs/tobe-spec/spec.md` expects a single item. A second one is added so that member management is not hidden in a menu.
6. **Where the meal plan and shopping will go.** They will be further subsections of **Stravování**, next to Recepty. They are not shown in this task.
7. **Registration.** Open: anyone with a Google account can create a household.
8. **Child and role.** A child with their own access always has the member role. The backend rejects the administrator role.
9. **The name Stravování.** The area is already renamed in `docs/tobe-spec/`.
10. **Stateless BE.** The sign-in is carried by a signed token in a cookie. Sign-out deletes the cookie, the server cannot invalidate the token.

## Materials

The previews are regenerated with `docs/changes/login/design/preview/render.sh` (Chrome, Node.js and an internet connection because of the fonts). Colours are changed in `preview/build-palettes.mjs`, not in `palette.css`. The `design/` folder is only a design, the application loads nothing from it.
