import { Injector, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { form } from '@angular/forms/signals';
import { depositSchema } from './deposit-schema';

describe('depositSchema', () => {
  function amountOf(amount: number) {
    const depositForm = form(signal({ amount }), depositSchema, {
      injector: TestBed.inject(Injector),
    });
    return depositForm.amount();
  }

  it('accepts a positive amount with at most two decimals', () => {
    expect(amountOf(10.5).valid()).toBe(true);
  });

  it.each([0, -5, 10.555, NaN])('rejects %s', (amount) => {
    expect(amountOf(amount).valid()).toBe(false);
  });
});
