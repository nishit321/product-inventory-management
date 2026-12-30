import { Component, inject, input } from '@angular/core';
import { outputFromObservable } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { debounceTime, filter, map } from 'rxjs';
import { EMPTY_FILTER, ProductFilter } from '../data/inventory.models';

/** Waits for a pause in typing, so each keystroke does not send a request. */
const DEBOUNCE_MS = 300;

/** Rejects a range that starts after it ends. ISO dates compare correctly as text. */
function rangeValidator(
  from: keyof ProductFilter,
  to: keyof ProductFilter,
  message: string,
): ValidatorFn {
  return ({ value }: AbstractControl<ProductFilter>): ValidationErrors | null => {
    const [start, end] = [value[from] ?? '', value[to] ?? ''];
    return start !== '' && end !== '' && start > end ? { [from]: message } : null;
  };
}

/** Collects the filters; the backend applies them. */
@Component({
  selector: 'app-product-filters',
  imports: [
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    ReactiveFormsModule,
  ],
  host: { class: 'panel' },
  templateUrl: './product-filters.html',
  styleUrl: './product-filters.scss',
})
export class ProductFilters {
  readonly categories = input.required<string[]>();

  protected readonly form = inject(NonNullableFormBuilder).group(EMPTY_FILTER, {
    validators: [
      rangeValidator(
        'purchasedFrom',
        'purchasedTo',
        'The start date cannot be after the end date.',
      ),
      rangeValidator(
        'minPrice',
        'maxPrice',
        'The minimum price cannot be higher than the maximum price.',
      ),
    ],
  });

  readonly filterChange = outputFromObservable(
    this.form.valueChanges.pipe(
      debounceTime(DEBOUNCE_MS),
      filter(() => this.form.valid),
      map((): ProductFilter => this.form.getRawValue()),
    ),
  );

  protected errors(): string[] {
    return Object.values(this.form.errors ?? {});
  }
}
