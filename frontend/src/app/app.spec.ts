import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { NEVER } from 'rxjs';
import { App } from './app';

describe('App', () => {
  it('should show a loading indicator while navigating', () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: 'slow', canActivate: [() => NEVER], children: [] }])],
    });
    const fixture = TestBed.createComponent(App);

    void TestBed.inject(Router).navigateByUrl('/slow');
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('mat-spinner')).not.toBeNull();
  });

  it('should hide the loading indicator once the navigation ends', async () => {
    TestBed.configureTestingModule({
      providers: [provideRouter([{ path: 'fast', children: [] }])],
    });
    const fixture = TestBed.createComponent(App);

    await TestBed.inject(Router).navigateByUrl('/fast');
    await fixture.whenStable();

    expect(fixture.nativeElement.querySelector('mat-spinner')).toBeNull();
  });
});
