import { Component, computed, inject } from '@angular/core';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { Router, RouterOutlet } from '@angular/router';

@Component({
  imports: [RouterOutlet, MatProgressSpinner],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  private readonly router = inject(Router);
  // Only the first navigation, which waits for the customer guard: later ones keep the current page on screen
  protected readonly isStarting = computed(
    () => !!this.router.currentNavigation() && !this.router.lastSuccessfulNavigation(),
  );
}
