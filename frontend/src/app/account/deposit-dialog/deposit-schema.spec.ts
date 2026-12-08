import { Injector, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FieldTree, form } from '@angular/forms/signals';
import { DepositRequest } from '../../api';
import { depositSchema } from './deposit-schema';

describe('depositSchema', () => {
  let depositForm: FieldTree<DepositRequest>;

  beforeEach(() => {
    depositForm = form(signal({ amount: NaN }), depositSchema, {
      injector: TestBed.inject(Injector),
    });
  });

  it('accepts a positive amount with at most two decimals', () => {
    depositForm.amount().value.set(10.5);
    expect(depositForm.amount().valid()).toBe(true);
  });

  it.each([0, -5, 10.555, NaN])('rejects %s', (amount) => {
    depositForm.amount().value.set(amount);
    expect(depositForm.amount().valid()).toBe(false);
  });
});
