import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, input, output } from '@angular/core';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSortModule, Sort } from '@angular/material/sort';
import { MatTableModule } from '@angular/material/table';
import { Page } from '../../../shared/page';
import { Product, ProductQuery, ProductSortField } from '../data/inventory.models';

interface Column {
  field: ProductSortField;
  label: string;
  numeric?: boolean;
}

/** Filtering, sorting and paging happen on the server, so they always cover the full data set. */
@Component({
  selector: 'app-product-table',
  imports: [
    CurrencyPipe,
    DatePipe,
    DecimalPipe,
    MatPaginatorModule,
    MatProgressBarModule,
    MatSortModule,
    MatTableModule,
  ],
  host: { class: 'panel' },
  templateUrl: './product-table.html',
  styleUrl: './product-table.scss',
})
export class ProductTable {
  readonly page = input.required<Page<Product> | undefined>();
  readonly query = input.required<ProductQuery>();
  readonly loading = input(false);
  readonly queryChange = output<Partial<ProductQuery>>();

  protected readonly filtered = computed(() =>
    Object.values(this.query().filter).some((value) => value !== null && value !== ''),
  );
  protected readonly columns: readonly Column[] = [
    { field: 'productSku', label: 'Product SKU' },
    { field: 'productName', label: 'Product Name' },
    { field: 'category', label: 'Category' },
    { field: 'purchaseDate', label: 'Purchase Date' },
    { field: 'unitPrice', label: 'Unit Price', numeric: true },
    { field: 'quantity', label: 'Quantity', numeric: true },
    { field: 'stockAgeDays', label: 'Stock Age (Days)', numeric: true },
  ];
  protected readonly fields = this.columns.map((column) => column.field);
  protected readonly pageSizes = [10, 25, 50, 100];

  protected onSort({ active, direction }: Sort): void {
    this.queryChange.emit({
      page: 0,
      sort: active as ProductSortField,
      direction: direction || 'asc',
    });
  }

  protected onPage({ pageIndex, pageSize }: PageEvent): void {
    this.queryChange.emit({ page: pageIndex, size: pageSize });
  }
}
