import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Skeleton } from './skeleton';

@Component({
  imports: [Skeleton],
  template: '<app-skeleton class="h-16" />',
})
class SkeletonHost {}

describe('Skeleton', () => {
  it('should be hidden from assistive technologies', async () => {
    const fixture = TestBed.createComponent(Skeleton);
    await fixture.whenStable();

    expect(fixture.nativeElement.getAttribute('aria-hidden')).toBe('true');
  });

  it('should pulse at the size chosen by its parent', async () => {
    const fixture = TestBed.createComponent(SkeletonHost);
    await fixture.whenStable();

    const skeleton: HTMLElement = fixture.nativeElement.querySelector('app-skeleton');
    expect(skeleton.classList).toContain('animate-pulse');
    expect(skeleton.classList).toContain('h-16');
  });
});
