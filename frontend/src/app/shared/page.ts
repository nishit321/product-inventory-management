export type SortDirection = 'asc' | 'desc';

/** Mirrors the backend's PageResponse. */
export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface PageQuery<TField extends string> {
  page: number;
  size: number;
  sort: TField;
  direction: SortDirection;
}
