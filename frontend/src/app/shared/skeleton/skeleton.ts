import { Component } from '@angular/core';

@Component({
  selector: 'app-skeleton',
  template: '',
  host: {
    class: 'block animate-pulse rounded-medium bg-surface-container-highest',
    'aria-hidden': 'true',
  },
})
export class Skeleton {}
