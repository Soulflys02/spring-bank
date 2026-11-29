import { Component, input } from '@angular/core';
import { MatIcon } from '@angular/material/icon';

@Component({
  imports: [MatIcon],
  selector: 'app-empty-state',
  styleUrl: './empty-state.scss',
  templateUrl: './empty-state.html',
  host: {
    class:
      'group flex min-w-0 flex-col items-center justify-center gap-6 rounded-(--mat-sys-corner-medium) border border-dashed p-6 text-center text-balance md:p-12 data-[variant=error]:border-error data-[variant=error]:bg-error-container data-[variant=error]:text-on-error-container',
    '[attr.data-variant]': 'variant()',
    '[attr.role]': "variant() === 'error' ? 'alert' : null",
  },
})
export class EmptyState {
  readonly heading = input.required<string>();
  readonly description = input<string>();
  readonly icon = input<string>();
  readonly variant = input<'default' | 'error'>('default');
}
