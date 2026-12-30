import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { StatCard } from '../../../shared/stat-card/stat-card';
import { ProductSummary } from '../data/inventory.models';

@Component({
  selector: 'app-summary-cards',
  imports: [CurrencyPipe, DecimalPipe, StatCard],
  template: `
    <dl>
      <app-stat-card label="Total products" [value]="summary()?.totalProducts | number" />
      <app-stat-card
        label="Total inventory value"
        [value]="summary()?.totalInventoryValue | currency: 'USD'"
      />
      <app-stat-card
        label="Average stock age (days)"
        [value]="summary()?.averageStockAgeDays | number: '1.0-1'"
      />
    </dl>
  `,
  styles: `
    dl {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(min(220px, 100%), 1fr));
      gap: 16px;
      margin: 0;
    }
  `,
})
export class SummaryCards {
  readonly summary = input.required<ProductSummary | undefined>();
}
