import { Component, input } from '@angular/core';

@Component({
  selector: 'app-stat-card',
  host: { class: 'panel' },
  template: `
    <dt>{{ label() }}</dt>
    <dd>{{ value() ?? '–' }}</dd>
  `,
  styles: `
    :host {
      display: block;
      padding: 20px 24px;
    }
    dt {
      color: var(--mat-sys-on-surface-variant);
    }
    dd {
      margin: 4px 0 0;
      font-size: 1.75rem;
      font-weight: 600;
      line-height: 1.3;
      overflow-wrap: anywhere;
    }
  `,
})
export class StatCard {
  readonly label = input.required<string>();
  readonly value = input.required<string | null | undefined>();
}
