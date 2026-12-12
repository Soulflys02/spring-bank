import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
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
  let fixture: ComponentFixture<EmptyState>;

  beforeEach(() => {
    fixture = TestBed.createComponent(EmptyState);
    fixture.componentRef.setInput('heading', 'Your accounts could not be loaded.');
  });

  it('should show its heading', async () => {
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Your accounts could not be loaded.');
  });

  it('should show its description when one is given', async () => {
    fixture.componentRef.setInput('description', 'Check your connection and try again.');
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('Check your connection and try again.');
  });

  it('should show the given icon', async () => {
    fixture.componentRef.setInput('icon', 'error');
    await fixture.whenStable();

    const icon = fixture.debugElement.query(By.directive(MatIcon));
    expect(icon.componentInstance.fontIcon).toBe('error');
  });

  it('should show no icon by default', async () => {
    await fixture.whenStable();

    expect(fixture.debugElement.query(By.directive(MatIcon))).toBeNull();
  });

  it('should be announced to assistive technologies in the error variant', async () => {
    fixture.componentRef.setInput('variant', 'error');
    await fixture.whenStable();

    expect(fixture.nativeElement.getAttribute('role')).toBe('alert');
  });

  it('should not be announced by default', async () => {
    await fixture.whenStable();

    expect(fixture.nativeElement.getAttribute('role')).toBeNull();
  });
});

describe('EmptyState with an action', () => {
  it('should show the action it is given', async () => {
    const fixture = TestBed.createComponent(EmptyStateWithAction);
    await fixture.whenStable();

    const emptyState: HTMLElement = fixture.nativeElement.querySelector('app-empty-state');
    expect(emptyState.querySelector('button')?.textContent).toBe('Retry');
  });
});
