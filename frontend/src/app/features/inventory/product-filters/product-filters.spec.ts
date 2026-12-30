import { ComponentFixture, TestBed } from '@angular/core/testing';
import { EMPTY_FILTER, ProductFilter } from '../data/inventory.models';
import { ProductFilters } from './product-filters';

describe('ProductFilters', () => {
  let fixture: ComponentFixture<ProductFilters>;
  let element: HTMLElement;
  let changes: ProductFilter[];

  function type(control: keyof ProductFilter, value: string): void {
    const field = element.querySelector<HTMLInputElement>(`[formControlName=${control}]`)!;
    field.value = value;
    field.dispatchEvent(new Event('input'));
  }

  beforeEach(() => {
    vi.useFakeTimers();
    fixture = TestBed.createComponent(ProductFilters);
    fixture.componentRef.setInput('categories', ['Food']);
    changes = [];
    fixture.componentInstance.filterChange.subscribe((value) => changes.push(value));
    fixture.detectChanges();
    element = fixture.nativeElement;
  });

  afterEach(() => vi.useRealTimers());

  it('emits once after typing stops', () => {
    type('search', 'de');
    type('search', 'desk');
    type('minPrice', '9');
    vi.advanceTimersByTime(300);
    expect(changes).toEqual([{ ...EMPTY_FILTER, search: 'desk', minPrice: 9 }]);
  });

  it('explains an invalid range instead of requesting it', () => {
    type('minPrice', '10');
    type('maxPrice', '9');
    vi.advanceTimersByTime(300);
    fixture.detectChanges();
    expect(changes).toEqual([]);
    expect(element.querySelector('[role=alert]')?.textContent).toContain('minimum price');
  });

  it('clears every filter', () => {
    type('search', 'desk');
    vi.advanceTimersByTime(300);
    element.querySelector('button')!.click();
    vi.advanceTimersByTime(300);
    expect(changes.at(-1)).toEqual(EMPTY_FILTER);
  });
});
