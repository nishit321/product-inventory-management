import { PageQuery } from '../../../shared/page';

export interface Product {
  id: number;
  productSku: string;
  productName: string;
  category: string;
  /** ISO date, for example 2025-01-31 */
  purchaseDate: string;
  unitPrice: number;
  quantity: number;
  stockAgeDays: number;
}

export type ProductSortField = Exclude<keyof Product, 'id'>;

/** Empty strings and null mean "no filter". */
export interface ProductFilter {
  search: string;
  category: string;
  purchasedFrom: string;
  purchasedTo: string;
  minPrice: number | null;
  maxPrice: number | null;
}

export const EMPTY_FILTER: ProductFilter = {
  search: '',
  category: '',
  purchasedFrom: '',
  purchasedTo: '',
  minPrice: null,
  maxPrice: null,
};

export type ProductQuery = PageQuery<ProductSortField> & { filter: ProductFilter };

export interface ProductSummary {
  totalProducts: number;
  totalInventoryValue: number;
  averageStockAgeDays: number;
}

export interface ImportError {
  row: number;
  column: string;
  type: 'VALIDATION' | 'FORMULA' | 'DUPLICATE';
  message: string;
}

export interface ImportResult {
  totalRows: number;
  importedRows: number;
  failedRows: number;
  errors: ImportError[];
}
