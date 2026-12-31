# Household, Members and Sign-in

**As a family member, I want to sign in and share a household with the people its administrator invites so that only those who belong to us have access to our data.**

## Rules and Examples

### Rule: Must let into an account only a person who proves ownership of the e-mail

- **Example:** The one where Jana signs in with Google for the first time with a verified e-mail and gets an account without a household.
- **Counter-example:** The one where Google does not mark the e-mail as verified and the sign-in is rejected.
- **Counter-example:** The one where the e-mail already belongs to a different Google account and the sign-in is rejected.

---

### Rule: Must update the e-mail in the account and in the member list after it changes at Google

The change takes effect at the next sign-in with the same Google account. Access to the household is kept.

- **Example:** The one where Tomáš changes his e-mail at Google and signs in again. He still has access to the household and the member list shows the new e-mail.
- **Counter-example:** The one where the new e-mail already belongs to another account and the sign-in is rejected.
- **Counter-example:** The one where Petra has already invited Tomáš's new e-mail as a separate member. Tomáš signs in and keeps his access, and the member list shows two entries for him: the original one with `tomas@old.cz` and the pending one with `tomas@new.cz`. Once Petra removes the pending entry, the original one takes over `tomas@new.cz` at his next sign-in.

---

### Rule: Must offer password sign-in only in the development and test environments

- **Example:** The one where a developer signs in locally with a test account.
- **Counter-example:** The one where someone tries it in production and the option does not exist there.

---

### Rule: Must keep the user signed in for 7 days from the last renewal

The sign-in is renewed on use, at most once a day.

- **Example:** The one where Petr uses the application every other day and stays signed in, even after a server restart.
- **Counter-example:** The one where Petr returns after 8 days and has to sign in again.

---

### Rule: Must make the founder an administrator with immediate access

- **Example:** The one where Petra creates the household "Novákovi" and can add members right away.

---

### Rule: Must limit a user to one household at most

- **Example:** The one where Jana has an invitation but creates her own household instead.
- **Counter-example:** The one where Jana then wants to accept the invitation and the system refuses because she already has a household. The invitation stays pending.

---

### Rule: Must give an invited person access only once they accept the invitation

An invitation does not expire. Nothing is sent by e-mail, the invited person sees it after signing in.

| Invitation state | Sees the household | Can accept or decline the invitation |
|---|---|---|
| pending | no | yes |
| accepted | yes | no |
| declined | no | no |

- **Counter-example:** The one where someone with a different e-mail tries to answer the invitation and the system behaves as if it did not exist.

---

### Rule: Must let only an administrator change members

- **Example:** The one where the administrator Petra adds Tomáš.
- **Counter-example:** The one where Tomáš, as a member, sees the list but is refused when adding, editing or removing.

---

### Rule: Must keep a household invisible to everyone without access to it

- **Example:** The one where the administrator of the Dvořákovi household knows the ID of the Novákovi household and gets the same answer as for a household that does not exist.
- **Example:** The one where the administrator of the Dvořákovi household tries to edit a member of the Novákovi household through their own household and the system behaves as if no such member existed.
- **Counter-example:** The one where Petra removes Tomáš and he loses access immediately, even though he is still signed in.

---

### Rule: Must derive the allowed role and the e-mail requirement from the member type

| Type | Role | E-mail | Result |
|---|---|---|---|
| adult | administrator or member | yes | invited |
| adult | any | no | rejected |
| child | member | yes | invited |
| child | member | no | no access |
| child | administrator | any | rejected |

---

### Rule: Must allow an e-mail only once in one household

Letter case does not matter. Names may repeat.

- **Example:** The one where Petra adds the same e-mail a second time, only with a capital letter, and the system refuses.
- **Counter-example:** The one where another household invites the same e-mail and the invitation is created. Petra does not learn about it.

---

### Rule: Must cancel the existing access and invitation when an administrator changes a member's e-mail

| State before the edit | E-mail change | State after the edit |
|---|---|---|
| pending, accepted or declined | different e-mail | pending for the new e-mail |
| pending, accepted or declined (child) | removed | no access |
| any | letter case only | unchanged |
| declined | none, only the name changes | declined |

The last row is the boundary: the same e-mail can be invited again only by removing the member and adding them anew.

---

### Rule: Must always keep an administrator with accepted access in the household

Applies to removal and to a change of role, type or e-mail.

- **Example:** The one where Petra and Tomáš are both administrators and Petra removes herself.
- **Counter-example:** The one where the second administrator is only invited so far and Petra cannot remove herself.
- **Counter-example:** The one where the last two administrators remove themselves at the same time and only the first request succeeds.
