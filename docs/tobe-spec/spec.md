# Doma: business assignment

## 1. Purpose of the application

Doma is an application for organizing family matters. It consists of separate areas that share one household and its members. The MVP contains a single area, **Stravování** (meals), which is described in [spec-stravovani.md](spec-stravovani.md). Other areas, for example Tasks or Cleaning, can be added later. It will also include navigation, whose default selected value will be **Stravování**. Other categories will not be there.

## 2. Household and users

This part is common to the whole application.

- The household shares the data of all areas.
- Every member is recorded as an **adult** or a **child**.
- The **administrator** manages the household and its members.
- A **member** uses the individual areas. In Stravování they work with recipes, the meal plan and shopping, and rate meals.
- A child does not have to have their own access, an adult can enter a rating for them.

The Stravování area is described in [spec-stravovani.md](spec-stravovani.md).

## 3. Recommended additional features outside the MVP scope

### New application areas
- **Tasks:** distributing and tracking tasks among members.
- **Cleaning:** regular chores and a schedule of who does what.
- **Family calendar.**
- **Dates and reminders** (birthdays, medical check-ups, vehicle inspection).
- **Household budget.**

### Not planned for now
- A standalone mobile application from an app store.
