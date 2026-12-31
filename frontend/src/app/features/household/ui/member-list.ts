import { Component, computed, input, output } from '@angular/core';
import { MatIconButton } from '@angular/material/button';
import { MatMenu, MatMenuContent, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { Avatar, AvatarTone } from '../../../shared/ui/avatar';
import { Member } from '../data/household-api';

const ACCESS_TEXTS: Record<Member['access'], string> = {
  NONE: ', bez přístupu',
  INVITED: ', pozvánka čeká',
  DECLINED: ', pozvánka odmítnuta',
  ACCEPTED: '',
};

interface MemberRow {
  readonly member: Member;
  readonly tone: AvatarTone;
  readonly description: string;
  readonly role: string;
}

function toRow(member: Member, ownId: string | undefined): MemberRow {
  const adult = member.type === 'ADULT';
  const admin = member.role === 'ADMIN';
  const type = adult ? 'Dospělý' : 'Dítě';
  const adultTone = admin ? 'primary' : 'soft';
  return {
    member,
    tone: adult ? adultTone : 'accent',
    description: type + ACCESS_TEXTS[member.access] + (member.id === ownId ? ' (vy)' : ''),
    role: admin ? 'Správce' : 'Člen',
  };
}

@Component({
  selector: 'doma-member-list',
  imports: [Avatar, MatIconButton, MatMenu, MatMenuContent, MatMenuItem, MatMenuTrigger],
  template: `
    <ul>
      @for (row of rows(); track row.member.id) {
        <li>
          <doma-avatar [name]="row.member.name" [tone]="row.tone" />
          <div class="text">
            <p class="name">{{ row.member.name }}</p>
            <p class="description">{{ row.description }}</p>
          </div>
          @if (row.member.type === 'ADULT') {
            <span class="role" [class.admin]="row.member.role === 'ADMIN'">{{ row.role }}</span>
          }
          @if (editable()) {
            <button
              matIconButton
              type="button"
              [matMenuTriggerFor]="menu"
              [matMenuTriggerData]="{ member: row.member }"
              [attr.aria-label]="'Možnosti: ' + row.member.name"
            >
              <span class="material-symbols-outlined" aria-hidden="true">more_vert</span>
            </button>
          }
        </li>
      }
    </ul>
    <mat-menu #menu="matMenu" xPosition="before">
      <ng-template matMenuContent let-member="member">
        <button mat-menu-item type="button" (click)="edit.emit(member)">Upravit</button>
        <button mat-menu-item type="button" (click)="remove.emit(member)">Odebrat</button>
      </ng-template>
    </mat-menu>
  `,
  styles: `
    li {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 14px 0;
    }
    li + li {
      border-top: 1px solid var(--mat-sys-outline-variant);
    }
    .text {
      flex: 1;
      min-width: 0;
      overflow-wrap: anywhere;
    }
    .name {
      font-weight: 600;
    }
    .description {
      font-size: 0.875rem;
      line-height: 1.4;
      color: var(--mat-sys-on-surface-variant);
    }
    .role {
      padding: 5px 11px;
      border-radius: 10px;
      font-size: 0.8125rem;
      font-weight: 600;
      line-height: 1.4;
      background: var(--mat-sys-surface-container-high);
    }
    .role.admin {
      background: var(--mat-sys-primary-container);
      color: var(--mat-sys-on-primary-container);
    }
  `,
})
export class MemberList {
  readonly members = input.required<readonly Member[]>();
  readonly ownId = input<string>();
  readonly editable = input(false);
  readonly edit = output<Member>();
  readonly remove = output<Member>();

  protected readonly rows = computed(() =>
    this.members().map((member) => toRow(member, this.ownId())),
  );
}
