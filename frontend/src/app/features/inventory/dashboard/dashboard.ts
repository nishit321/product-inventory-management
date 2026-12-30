import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { InventoryStore } from '../data/inventory-store';
import { ImportResultPanel } from '../import-result/import-result';
import { ProductFilters } from '../product-filters/product-filters';
import { ProductTable } from '../product-table/product-table';
import { SummaryCards } from '../summary-cards/summary-cards';

@Component({
  selector: 'app-dashboard',
  imports: [ImportResultPanel, MatButtonModule, ProductFilters, ProductTable, SummaryCards],
  providers: [InventoryStore],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.scss',
})
export class Dashboard {
  protected readonly store = inject(InventoryStore);

  protected onFileSelected(input: HTMLInputElement): void {
    const file = input.files?.[0];
    if (file) {
      this.store.importFile(file);
    }
    // Lets the user select the same file again after correcting it.
    input.value = '';
  }
}
