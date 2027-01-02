import type { components } from '../src/app/core/api/schema.ts';

type Schemas = components['schemas'];
export type Member = Schemas['Member'];
export type Household = Schemas['Household'];

/** The signed-in member of the household whose data are requested. */
export interface User {
  readonly household: Household;
  readonly membership: Member;
  readonly email: string;
}

/** The name of a member follows a rename, and stays after they have left. */
export const currentName = (household: Household, email: string, last: string): string =>
  household.members.find((member) => member.email === email && member.access === 'ACCEPTED')
    ?.name ?? last;

export const PASSWORD = 'doma';

/** Signed in by the mocked Google account. */
export const GOOGLE_EMAIL = 'novy@example.com';

/** Every household request of this account ends with 500. */
export const BROKEN_EMAIL = 'chyba@example.com';

export const EMAILS: readonly string[] = [
  'spravce@example.com',
  'clen@example.com',
  'pozvany@example.com',
  GOOGLE_EMAIL,
  BROKEN_EMAIL,
];

const HOUSEHOLDS: readonly Household[] = [
  {
    id: '6f1f0c3e-8f0b-4a53-9d0f-0c8f5d3f1a01',
    name: 'Novákovi',
    members: [
      {
        id: 'a3b1c9d0-1111-4c1e-9a10-000000000001',
        name: 'Petra Nováková',
        type: 'ADULT',
        role: 'ADMIN',
        access: 'ACCEPTED',
        email: 'spravce@example.com',
      },
      {
        id: 'a3b1c9d0-1111-4c1e-9a10-000000000002',
        name: 'Tomáš Novák',
        type: 'ADULT',
        role: 'MEMBER',
        access: 'ACCEPTED',
        email: 'clen@example.com',
      },
      {
        id: 'a3b1c9d0-1111-4c1e-9a10-000000000003',
        name: 'Jana Nováková',
        type: 'ADULT',
        role: 'MEMBER',
        access: 'INVITED',
        email: 'pozvany@example.com',
      },
      {
        id: 'a3b1c9d0-1111-4c1e-9a10-000000000004',
        name: 'Eliška',
        type: 'CHILD',
        role: 'MEMBER',
        access: 'NONE',
      },
      {
        id: 'a3b1c9d0-1111-4c1e-9a10-000000000005',
        name: 'Matěj',
        type: 'CHILD',
        role: 'MEMBER',
        access: 'NONE',
      },
    ],
  },
  {
    id: '6f1f0c3e-8f0b-4a53-9d0f-0c8f5d3f1a02',
    name: 'Dvořákovi',
    members: [
      {
        id: 'a3b1c9d0-2222-4c1e-9a10-000000000001',
        name: 'Karel Dvořák',
        type: 'ADULT',
        role: 'ADMIN',
        access: 'ACCEPTED',
        email: BROKEN_EMAIL,
      },
    ],
  },
];

/** A private copy of the initial data, so that sessions never affect each other. */
export const createHouseholds = (): Household[] => structuredClone(HOUSEHOLDS) as Household[];
