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
  protected readonly isNavigating = computed(() => !!this.router.currentNavigation());
}
