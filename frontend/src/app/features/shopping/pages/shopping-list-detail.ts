import { LiveAnnouncer } from '@angular/cdk/a11y';
import { HttpErrorResponse } from '@angular/common/http';
import {
  afterNextRender,
  Component,
  computed,
  ElementRef,
  inject,
  Injector,
  input,
  linkedSignal,
  signal,
  untracked,
} from '@angular/core';
import { FieldTree, form, FormField, FormRoot, ValidationError } from '@angular/forms/signals';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatError, MatFormField, MatLabel } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { IngredientUnitsApi } from '../../../core/api/ingredient-units';
import { leaveWhenHouseholdIsLost } from '../../../core/auth/household-access';
import { isCommonError, problemText, toProblem } from '../../../core/http/problem';
import { toSubmissionErrors } from '../../../core/http/submission-errors';
import { isBlank } from '../../../shared/ingredients/ingredient-draft';
import { plural } from '../../../shared/plural';
import { ConfirmData, ConfirmDialog } from '../../../shared/ui/confirm-dialog';
import { EmptyState } from '../../../shared/ui/empty-state';
import { ErrorState } from '../../../shared/ui/error-state';
import { Skeleton } from '../../../shared/ui/skeleton';
import { Checks } from '../data/checks';
import { confirmDiscard } from '../data/confirm-discard';
import { Overview } from '../data/overview';
import { NAME_ROW, RowEditor } from '../data/row-editor';
import { ShoppingList, ShoppingListApi } from '../data/shopping-list-api';
import {
  EditedList,
  isChanged,
  ListDraft,
  listRules,
  serverFields,
  toDraft,
  toUpdateRequest,
} from '../data/shopping-list-draft';
import { ItemRow } from '../ui/item-row';
import { Paper } from '../ui/paper';
import { SaveBar } from '../ui/save-bar';

const OVERVIEW = '/nakupni-seznamy';
const DATE = new Intl.DateTimeFormat('cs', { dateStyle: 'long' });

@Component({
  selector: 'doma-shopping-list-detail',
  imports: [
    EmptyState,
    ErrorState,
    FormField,
    FormRoot,
    ItemRow,
    MatButton,
    MatError,
    MatFormField,
    MatIconButton,
    MatInput,
    MatLabel,
    MatMenu,
    MatMenuItem,
    MatMenuTrigger,
    Paper,
    RouterLink,
    SaveBar,
    Skeleton,
  ],
  templateUrl: './shopping-list-detail.html',
  styleUrl: './shopping-list-detail.scss',
  host: { '(window:beforeunload)': 'warnBeforeUnload($event)' },
})
export class ShoppingListDetail {
  private readonly api = inject(ShoppingListApi);
  private readonly overview = inject(Overview);
  private readonly router = inject(Router);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);
  private readonly announcer = inject(LiveAnnouncer);
  private readonly injector = inject(Injector);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);

  /** From the address. The page stays when only this changes. */
  readonly shoppingListId = input.required<string>();

  protected readonly back = OVERVIEW;
  protected readonly nameRow = NAME_ROW;
  protected readonly list = this.api.list(this.shoppingListId);
  private readonly unitList = inject(IngredientUnitsApi).units();
  private readonly saved = computed(() =>
    this.list.hasValue() && this.list.value().id === this.shoppingListId()
      ? this.list.value()
      : undefined,
  );
  protected readonly isLoaded = computed(() => this.saved() !== undefined);
  protected readonly isMissing = computed(() => {
    const error = this.list.error();
    return error instanceof HttpErrorResponse && error.status === 404;
  });

  protected readonly openKey = linkedSignal<string, string | null>({
    source: () => this.shoppingListId(),
    computation: () => null,
  });
  protected readonly conflicted = linkedSignal<string, boolean>({
    source: () => this.shoppingListId(),
    computation: () => false,
  });
  protected readonly cartOpen = signal(true);

  /** Follows the saved list until the user starts to edit it. */
  protected readonly model = linkedSignal<
    { id: string; list: ShoppingList | undefined },
    EditedList
  >({
    source: () => ({ id: this.shoppingListId(), list: this.saved() }),
    computation: ({ id, list }, previous) => {
      const kept = previous?.value;
      if (kept?.listId === id && (isChanged(kept) || untracked(this.openKey) !== null)) {
        return kept;
      }
      const next = toDraft(list);
      const isSame =
        kept?.listId === next.listId &&
        kept.version === next.version &&
        kept.original === next.original;
      return isSame ? kept : next;
    },
  });

  protected readonly form = form(this.model, (path) => listRules(path, () => this.units(), 0), {
    submission: {
      action: () => this.save(),
      onInvalid: () => this.openInvalid(),
    },
  });
  /** The form without what only the detail keeps in its draft. */
  private readonly listForm = this.form as unknown as FieldTree<ListDraft>;
  private readonly editor = new RowEditor(this.model, this.listForm, this.openKey);

  /** Includes stored units that are no longer allowed, so that the user sees what to replace. */
  protected readonly units = computed(() => {
    const offered = this.unitList.hasValue() ? this.unitList.value().units : [];
    const stored = (this.saved()?.items ?? []).flatMap(({ unit }) => (unit ? [unit] : []));
    return [...new Set([...offered, ...stored])];
  });

  private readonly checks = new Checks({
    send: (listId, itemId, checked) => firstValueFrom(this.api.check(listId, itemId, checked)),
    saved: (listId, itemId, checked) =>
      this.list.update(
        (list) =>
          list &&
          (list.id === listId
            ? {
                ...list,
                items: list.items.map((item) => (item.id === itemId ? { ...item, checked } : item)),
              }
            : list),
      ),
    failed: (error) => this.checkFailed(error),
  });

  private readonly rows = computed(() => {
    const stored = new Map(this.saved()?.items.map((item) => [item.id, item.checked]));
    return this.model().items.map((item, index) => ({
      key: item.key,
      id: item.id,
      blank: isBlank(item),
      field: this.form.items[index],
      checked: this.checks.pending(item.id) ?? stored.get(item.id) ?? false,
    }));
  });
  protected readonly remaining = computed(() => this.rows().filter((row) => !row.checked));
  protected readonly inCart = computed(() => this.rows().filter((row) => row.checked));
  protected readonly isEmpty = computed(() => this.rows().length === 0);

  protected readonly progress = computed(() => {
    const total = this.rows().filter((row) => !row.blank).length;
    const left = this.remaining().filter((row) => !row.blank).length;
    if (total === 0) {
      return '';
    }
    if (left === 0) {
      return 'Vše je v košíku';
    }
    const verb = plural(left, { one: 'Zbývá', few: 'Zbývají', other: 'Zbývá' });
    return `${verb} ${left} z ${total}`;
  });
  protected readonly history = computed(() => {
    const list = this.saved();
    if (!list) {
      return '';
    }
    const created = `${list.authorName}, ${DATE.format(new Date(list.createdAt))}`;
    return list.updatedByName ? `${created}. Poslední úprava: ${list.updatedByName}` : created;
  });

  private readonly isDirty = computed(() => isChanged(this.model()));
  protected readonly isEditing = computed(() => this.isDirty() || this.openKey() !== null);
  protected readonly formError = computed(
    () =>
      [...this.form().errors(), ...this.form.items().errors()].find(({ message }) => message)
        ?.message,
  );

  constructor() {
    leaveWhenHouseholdIsLost(() => this.list.error());
  }

  canLeave(): boolean | Promise<boolean> {
    return !this.isDirty() || this.isMissing() || confirmDiscard(this.dialog);
  }

  protected warnBeforeUnload(event: Event): void {
    if (this.isDirty()) {
      event.preventDefault();
    }
  }

  protected openRow(key: string): void {
    if (this.editor.open(key)) {
      this.focusRow(key);
    }
  }

  protected addItem(): void {
    const key = this.editor.add();
    if (key) {
      this.focusRow(key);
    }
  }

  /** Enter in a new item goes on to the next one, so that a list can be typed quickly. */
  protected enter(key: string): void {
    const row = this.model().items.find((item) => item.key === key);
    if (!row || isBlank(row)) {
      return;
    }
    if (row.id) {
      if (this.editor.close()) {
        this.focus(`[data-key="${key}"] button`);
      }
    } else {
      this.addItem();
    }
  }

  protected removeItem(key: string): void {
    this.editor.drop(key);
    this.focus('.add');
  }

  protected check(itemId: string, checked: boolean): void {
    const section = checked ? this.remaining() : this.inCart();
    const position = section.findIndex((row) => row.id === itemId);
    const next = section.slice(position + 1).find((row) => row.id && row.key !== this.openKey());
    this.checks.set(this.shoppingListId(), itemId, checked);
    const fallback = this.inCart().length > 0 ? '.cart' : '.add';
    this.focus(next ? `[data-key="${next.key}"] input` : fallback);
    void this.announcer.announce(this.progress(), 'polite');
  }

  protected discard(): void {
    this.openKey.set(null);
    this.conflicted.set(false);
    this.model.set(toDraft(this.saved()));
  }

  protected loadCurrent(): void {
    this.discard();
    this.list.reload();
    this.overview.changed();
  }

  protected async remove(): Promise<void> {
    const list = this.saved();
    if (!list) {
      return;
    }
    const data: ConfirmData = {
      title: `Smazat seznam ${list.name}?`,
      text: 'Smaže se natrvalo pro celou domácnost. Nejde to vrátit zpět.',
      action: 'Smazat',
    };
    const dialog = this.dialog.open<ConfirmDialog, ConfirmData, boolean>(ConfirmDialog, { data });
    if (!(await firstValueFrom(dialog.afterClosed()))) {
      return;
    }
    try {
      await firstValueFrom(this.api.remove(list.id));
      this.discard();
      this.overview.changed();
      this.announce(`${list.name}: smazáno`);
      await this.router.navigateByUrl(OVERVIEW, { replaceUrl: true });
    } catch (error) {
      this.announceUncommon(error);
      this.list.reload();
    }
  }

  private async save(): Promise<ValidationError.WithOptionalFieldTree[] | undefined> {
    await this.checks.settled();
    const id = this.shoppingListId();
    try {
      const request = firstValueFrom(this.api.update(id, toUpdateRequest(this.model())));
      this.checks.holdUntil(request);
      const list = await request;
      this.overview.changed();
      if (id === this.shoppingListId()) {
        this.openKey.set(null);
        this.list.set(list);
        this.model.set(toDraft(list));
      }
      return undefined;
    } catch (error) {
      if (toProblem(error)?.code === 'CONCURRENT_CHANGE') {
        this.conflicted.set(true);
        return [{ kind: 'server' }];
      }
      if (toProblem(error)?.code === 'NOT_FOUND') {
        this.loadCurrent();
        return undefined;
      }
      afterNextRender(() => this.openInvalid(), { injector: this.injector });
      return toSubmissionErrors(error, serverFields(this.listForm));
    }
  }

  /** Errors are shown next to fields, so the first wrong row is opened. */
  private openInvalid(): void {
    const index = this.model().items.findIndex((_, position) =>
      this.form.items[position]().invalid(),
    );
    const key = this.form.name().invalid() ? NAME_ROW : this.model().items[index]?.key;
    if (key === undefined) {
      return;
    }
    this.form().markAsTouched();
    this.openKey.set(key);
    if (this.inCart().some((row) => row.key === key)) {
      this.cartOpen.set(true);
    }
    this.focusRow(key);
  }

  private checkFailed(error: unknown): void {
    if (toProblem(error)?.code === 'NOT_FOUND') {
      // Someone has removed the item or the whole list.
      this.list.reload();
      this.overview.changed();
    }
    if (!isCommonError(error)) {
      this.announce(problemText(error));
    }
  }

  private focusRow(key: string): void {
    afterNextRender(
      () => {
        const index = this.model().items.findIndex((row) => row.key === key);
        const field = key === NAME_ROW ? this.form.name : this.form.items[index]?.name;
        field?.().focusBoundControl();
      },
      { injector: this.injector },
    );
  }

  private focus(selector: string): void {
    afterNextRender(
      () =>
        this.host.nativeElement
          .querySelector<HTMLElement>(selector)
          ?.focus({ preventScroll: true }),
      { injector: this.injector },
    );
  }

  private announceUncommon(error: unknown): void {
    if (!isCommonError(error)) {
      this.announce(problemText(error));
    }
  }

  private announce(message: string): void {
    this.snackBar.open(message, undefined, { duration: 5000 });
  }
}
