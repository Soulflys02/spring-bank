import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import Keycloak from 'keycloak-js';
import type { Mock } from 'vitest';
import { CustomerLayout } from './customer-layout';

describe('CustomerLayout', () => {
  let keycloak: { tokenParsed: { name: string }; logout: Mock };
  let fixture: ComponentFixture<CustomerLayout>;

  beforeEach(async () => {
    keycloak = {
      tokenParsed: { name: 'Client Test' },
      logout: vi.fn(),
    };
    await TestBed.configureTestingModule({
      imports: [CustomerLayout],
      providers: [provideRouter([]), { provide: Keycloak, useValue: keycloak }],
    }).compileComponents();

    fixture = TestBed.createComponent(CustomerLayout);
    await fixture.whenStable();
  });

  it('should show the user name', () => {
    expect(fixture.nativeElement.textContent).toContain('Client Test');
  });

  it('should log out through Keycloak', () => {
    fixture.nativeElement.querySelector('[data-testid="logout"]').click();

    expect(keycloak.logout).toHaveBeenCalledWith({ redirectUri: window.location.origin });
  });

  it('should link to the profile', () => {
    const link: HTMLAnchorElement = fixture.nativeElement.querySelector('a[href="/profile"]');
    expect(link.textContent).toContain('My profile');
  });
});
