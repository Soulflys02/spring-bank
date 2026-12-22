import { Component } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatToolbar } from '@angular/material/toolbar';
import { EmptyState } from '../../shared/empty-state/empty-state';

@Component({
  imports: [MatButton, MatToolbar, EmptyState],
  selector: 'app-error-page',
  templateUrl: './error-page.html',
})
export class ErrorPage {
  protected retry(): void {
    window.location.reload();
  }
}
