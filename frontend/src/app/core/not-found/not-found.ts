import { Component } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatToolbar } from '@angular/material/toolbar';
import { RouterLink } from '@angular/router';
import { EmptyState } from '../../shared/empty-state/empty-state';

@Component({
  imports: [MatButton, MatToolbar, RouterLink, EmptyState],
  selector: 'app-not-found',
  templateUrl: './not-found.html',
})
export class NotFound {}
