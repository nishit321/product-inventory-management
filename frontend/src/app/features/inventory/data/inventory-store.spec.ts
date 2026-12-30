import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { EMPTY_FILTER, ImportResult } from './inventory.models';
import { InventoryStore } from './inventory-store';
import { ProductApi } from './product-api';

describe('InventoryStore', () => {
  const result: ImportResult = { totalRows: 1, importedRows: 1, failedRows: 0, errors: [] };
  const page = { content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 };
  const file = new File(['x'], 'products.xlsx');
  const api = { list: vi.fn(), summary: vi.fn(), categories: vi.fn(), importFile: vi.fn() };
  let store: InventoryStore;

  async function settle(): Promise<void> {
    TestBed.tick();
    await new Promise((resolve) => setTimeout(resolve));
  }

  beforeEach(async () => {
    vi.resetAllMocks();
    api.list.mockReturnValue(of(page));
    api.categories.mockReturnValue(of(['Food']));
    api.summary.mockReturnValue(
      of({ totalProducts: 0, totalInventoryValue: 0, averageStockAgeDays: 0 }),
    );
    TestBed.configureTestingModule({
      providers: [InventoryStore, { provide: ProductApi, useValue: api }],
    });
    store = TestBed.inject(InventoryStore);
    await settle();
  });

  it('loads the first page sorted by SKU', () => {
    expect(api.list).toHaveBeenCalledWith({
      page: 0,
      size: 10,
      sort: 'productSku',
      direction: 'asc',
      filter: EMPTY_FILTER,
    });
    expect(store.products()).toEqual(page);
  });

  it('reloads the table when the query changes', async () => {
    store.updateQuery({ page: 2 });
    await settle();
    expect(api.list).toHaveBeenLastCalledWith(expect.objectContaining({ page: 2, size: 10 }));
  });

  it('returns to the first page when the filter changes', async () => {
    store.updateQuery({ page: 2 });
    store.updateFilter({ ...EMPTY_FILTER, category: 'Food' });
    await settle();
    expect(api.list).toHaveBeenLastCalledWith(
      expect.objectContaining({ page: 0, filter: { ...EMPTY_FILTER, category: 'Food' } }),
    );
  });

  it('refreshes the table and summary after an import', async () => {
    api.importFile.mockReturnValue(of(result));
    store.importFile(file);
    await settle();

    expect(store.importResult()).toEqual(result);
    expect(store.importing()).toBe(false);
    expect(api.list).toHaveBeenCalledTimes(2);
    expect(api.summary).toHaveBeenCalledTimes(2);
    expect(api.categories).toHaveBeenCalledTimes(2);
  });

  it('keeps the current data and reports a rejected file', async () => {
    api.importFile.mockReturnValue(throwError(() => new Error('The file is empty.')));
    store.importFile(file);
    await settle();

    expect(store.importError()).toBe('The file is empty.');
    expect(store.importResult()).toBeNull();
    expect(api.list).toHaveBeenCalledTimes(1);
  });

  it('keeps showing loaded products when a later request fails', async () => {
    expect(store.products()).toEqual(page);
    api.list.mockReturnValue(throwError(() => new Error('Offline')));
    store.updateQuery({ page: 1 });
    await settle();

    expect(store.loadError()).toBe('Offline');
    expect(store.products()).toEqual(page);
  });
});
