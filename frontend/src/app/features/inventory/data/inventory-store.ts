import { computed, inject, Injectable, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { finalize } from 'rxjs';
import { latestValue } from '../../../shared/util/latest-value';
import { EMPTY_FILTER, ImportResult, ProductFilter, ProductQuery } from './inventory.models';
import { ProductApi } from './product-api';

/** State of the inventory dashboard. Changing the query reloads the table. */
@Injectable()
export class InventoryStore {
  private readonly api = inject(ProductApi);

  private readonly queryState = signal<ProductQuery>({
    page: 0,
    size: 10,
    sort: 'productSku',
    direction: 'asc',
    filter: EMPTY_FILTER,
  });
  private readonly importingState = signal(false);
  private readonly importResultState = signal<ImportResult | null>(null);
  private readonly importErrorState = signal<string | null>(null);

  private readonly productsResource = rxResource({
    params: () => this.queryState(),
    stream: ({ params }) => this.api.list(params),
  });
  private readonly summaryResource = rxResource({ stream: () => this.api.summary() });

  private readonly categoriesResource = rxResource({ stream: () => this.api.categories() });

  readonly query = this.queryState.asReadonly();
  readonly products = latestValue(this.productsResource);
  readonly summary = latestValue(this.summaryResource);
  readonly categories = latestValue(this.categoriesResource);
  readonly loading = this.productsResource.isLoading;
  readonly loadError = computed(
    () =>
      (
        this.productsResource.error() ??
        this.summaryResource.error() ??
        this.categoriesResource.error()
      )?.message ?? null,
  );

  readonly importing = this.importingState.asReadonly();
  readonly importResult = this.importResultState.asReadonly();
  readonly importError = this.importErrorState.asReadonly();

  updateQuery(change: Partial<ProductQuery>): void {
    this.queryState.update((query) => ({ ...query, ...change }));
  }

  /** The current page may not exist in the filtered list, so start from the first. */
  updateFilter(filter: ProductFilter): void {
    this.updateQuery({ filter, page: 0 });
  }

  reload(): void {
    this.productsResource.reload();
    this.summaryResource.reload();
    this.categoriesResource.reload();
  }

  importFile(file: File): void {
    if (this.importingState()) {
      return;
    }
    this.dismissImport();
    this.importingState.set(true);
    this.api
      .importFile(file)
      .pipe(finalize(() => this.importingState.set(false)))
      .subscribe({
        next: (result) => {
          this.importResultState.set(result);
          this.reload();
        },
        error: (error: Error) => this.importErrorState.set(error.message),
      });
  }

  dismissImport(): void {
    this.importResultState.set(null);
    this.importErrorState.set(null);
  }
}
