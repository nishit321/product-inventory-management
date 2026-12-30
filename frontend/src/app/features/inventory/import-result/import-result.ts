import { DecimalPipe } from '@angular/common';
import { Component, computed, input, output } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { ImportResult } from '../data/inventory.models';

/** Limits the rendered rows, since every row of a large file can fail. */
const MAX_VISIBLE_ERRORS = 100;

@Component({
  selector: 'app-import-result',
  imports: [DecimalPipe, MatButtonModule],
  host: { class: 'panel' },
  templateUrl: './import-result.html',
  styleUrl: './import-result.scss',
})
export class ImportResultPanel {
  readonly result = input.required<ImportResult>();
  readonly dismiss = output<void>();

  protected readonly visibleErrors = computed(() =>
    this.result().errors.slice(0, MAX_VISIBLE_ERRORS),
  );
  protected readonly hiddenErrors = computed(
    () => this.result().errors.length - this.visibleErrors().length,
  );
}
