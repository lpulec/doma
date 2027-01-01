import { MatPaginatorIntl } from '@angular/material/paginator';

export function czechPaginator(): MatPaginatorIntl {
  const texts = new MatPaginatorIntl();
  texts.itemsPerPageLabel = 'Receptů na stránku';
  texts.nextPageLabel = 'Další stránka';
  texts.previousPageLabel = 'Předchozí stránka';
  texts.getRangeLabel = (page, size, total) =>
    `${Math.min(page * size + 1, total)}–${Math.min((page + 1) * size, total)} z ${total}`;
  return texts;
}
