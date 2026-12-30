import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Page } from '../../../shared/page';
import {
  ImportResult,
  Product,
  ProductFilter,
  ProductQuery,
  ProductSummary,
} from './inventory.models';

const BASE_URL = '/api/products';

@Injectable({ providedIn: 'root' })
export class ProductApi {
  private readonly http = inject(HttpClient);

  list({ page, size, sort, direction, filter }: ProductQuery): Observable<Page<Product>> {
    return this.http.get<Page<Product>>(BASE_URL, {
      params: { page, size, sort: `${sort},${direction}`, ...activeFilters(filter) },
    });
  }

  categories(): Observable<string[]> {
    return this.http.get<string[]>(`${BASE_URL}/categories`);
  }

  summary(): Observable<ProductSummary> {
    return this.http.get<ProductSummary>(`${BASE_URL}/summary`);
  }

  importFile(file: File): Observable<ImportResult> {
    const body = new FormData();
    body.append('file', file);
    return this.http.post<ImportResult>(`${BASE_URL}/import`, body);
  }
}

function activeFilters(filter: ProductFilter): Record<string, string | number> {
  return Object.fromEntries(
    Object.entries(filter).filter(([, value]) => value !== null && value !== ''),
  );
}
