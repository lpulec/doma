export interface NavItem {
  readonly path: string;
  readonly label: string;
  readonly icon: string;
}

export const NAV_ITEMS: readonly NavItem[] = [
  { path: '/stravovani', label: 'Stravování', icon: 'restaurant' },
  { path: '/nakupni-seznamy', label: 'Nákupní seznamy', icon: 'shopping_cart' },
  { path: '/domacnost', label: 'Domácnost', icon: 'groups' },
];
