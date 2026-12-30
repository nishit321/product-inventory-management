import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Page } from '../../../shared/page';
import { EMPTY_FILTER, Product, ProductFilter, ProductQuery } from '../data/inventory.models';
import { ProductTable } from './product-table';

describe('ProductTable', () => {
  const product: Product = {
    id: 1,
    productSku: 'SKU-1',
    productName: 'Desk',
    category: 'Furniture',
    purchaseDate: '2025-01-31',
    unitPrice: 1234.5,
    quantity: 1000,
    stockAgeDays: 30,
  };
  let fixture: ComponentFixture<ProductTable>;
  let element: HTMLElement;
  let changes: Partial<ProductQuery>[];

  async function render(
    content: Product[],
    totalElements: number,
    filter: ProductFilter = EMPTY_FILTER,
  ): Promise<void> {
    const page: Page<Product> = { content, page: 1, size: 10, totalElements, totalPages: 3 };
    fixture = TestBed.createComponent(ProductTable);
    fixture.componentRef.setInput('page', page);
    fixture.componentRef.setInput('query', {
      page: 1,
      size: 10,
      sort: 'productSku',
      direction: 'asc',
      filter,
    });
    changes = [];
    fixture.componentInstance.queryChange.subscribe((change) => changes.push(change));
    await fixture.whenStable();
    element = fixture.nativeElement;
  }

  it('shows every column, including the stock age', async () => {
    await render([product], 25);
    const texts = (selector: string) =>
      [...element.querySelectorAll(selector)].map((cell) => cell.textContent?.trim());

    expect(texts('th')).toEqual([
      'Product SKU',
      'Product Name',
      'Category',
      'Purchase Date',
      'Unit Price',
      'Quantity',
      'Stock Age (Days)',
    ]);
    expect(texts('td')).toEqual([
      'SKU-1',
      'Desk',
      'Furniture',
      'Jan 31, 2025',
      '$1,234.50',
      '1,000',
      '30',
    ]);
  });

  it('sorts from the first page', async () => {
    await render([product], 25);
    element.querySelectorAll<HTMLElement>('.mat-sort-header-container')[6].click();
    expect(changes).toEqual([{ page: 0, sort: 'stockAgeDays', direction: 'asc' }]);
  });

  it('requests the next page', async () => {
    await render([product], 25);
    element.querySelector<HTMLElement>('.mat-mdc-paginator-navigation-next')!.click();
    expect(changes).toEqual([{ page: 2, size: 10 }]);
  });

  it('explains what to do when there are no products', async () => {
    await render([], 0);
    expect(element.textContent).toContain('No products yet');
  });

  it('says when the filters match nothing', async () => {
    await render([], 0, { ...EMPTY_FILTER, search: 'x' });
    expect(element.textContent).toContain('No matching products');
  });
});
