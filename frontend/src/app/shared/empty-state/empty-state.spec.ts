import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { MatIcon } from '@angular/material/icon';
import { By } from '@angular/platform-browser';
import { EmptyState } from './empty-state';

@Component({
  imports: [EmptyState],
  template: `
    <app-empty-state heading="Your accounts could not be loaded.">
      <button>Retry</button>
    </app-empty-state>
  `,
})
class EmptyStateWithAction {}

describe('EmptyState', () => {
  async function createEmptyState(inputs: Record<string, string>) {
    const fixture = TestBed.createComponent(EmptyState);
    for (const [name, value] of Object.entries(inputs)) {
      fixture.componentRef.setInput(name, value);
    }
    await fixture.whenStable();
    return fixture;
  }

  it('should show its heading', async () => {
    const fixture = await createEmptyState({ heading: 'Your accounts could not be loaded.' });

    expect(fixture.nativeElement.textContent).toContain('Your accounts could not be loaded.');
  });

  it('should show its description when one is given', async () => {
    const fixture = await createEmptyState({
      heading: 'Your accounts could not be loaded.',
      description: 'Check your connection and try again.',
    });

    expect(fixture.nativeElement.textContent).toContain('Check your connection and try again.');
  });

  it('should show the given icon', async () => {
    const fixture = await createEmptyState({
      heading: 'Your accounts could not be loaded.',
      icon: 'error',
    });

    const icon = fixture.debugElement.query(By.directive(MatIcon));
    expect(icon.componentInstance.fontIcon).toBe('error');
  });

  it('should show no icon by default', async () => {
    const fixture = await createEmptyState({ heading: 'Your accounts could not be loaded.' });

    expect(fixture.debugElement.query(By.directive(MatIcon))).toBeNull();
  });

  it('should show the action it is given', async () => {
    const fixture = TestBed.createComponent(EmptyStateWithAction);
    await fixture.whenStable();

    const emptyState: HTMLElement = fixture.nativeElement.querySelector('app-empty-state');
    expect(emptyState.querySelector('button')?.textContent).toBe('Retry');
  });

  it('should be announced to assistive technologies in the error variant', async () => {
    const fixture = await createEmptyState({
      heading: 'Your accounts could not be loaded.',
      variant: 'error',
    });

    expect(fixture.nativeElement.getAttribute('role')).toBe('alert');
  });

  it('should not be announced by default', async () => {
    const fixture = await createEmptyState({ heading: 'Your accounts could not be loaded.' });

    expect(fixture.nativeElement.getAttribute('role')).toBeNull();
  });
});
