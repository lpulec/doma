export interface NavItem {
  readonly path: string;
  readonly label: string;
  readonly icon: string;
}

export const NAV_ITEMS: readonly NavItem[] = [
  { path: '/stravovani', label: 'Stravování', icon: 'restaurant' },
  { path: '/domacnost', label: 'Domácnost', icon: 'groups' },
];
