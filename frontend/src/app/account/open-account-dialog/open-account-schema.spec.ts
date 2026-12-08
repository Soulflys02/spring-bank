import { Injector, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FieldTree, form } from '@angular/forms/signals';
import { OpenAccountRequest } from '../../api';
import { openAccountSchema } from './open-account-schema';

describe('openAccountSchema', () => {
  let openAccountForm: FieldTree<OpenAccountRequest>;

  beforeEach(() => {
    openAccountForm = form(signal({ name: '' }), openAccountSchema, {
      injector: TestBed.inject(Injector),
    });
  });

  it('accepts a non-empty name', () => {
    openAccountForm.name().value.set('Savings account');
    expect(openAccountForm.name().valid()).toBe(true);
  });

  it.each(['', '   ', 'Name that is 31 characters long'])('rejects "%s"', (name) => {
    openAccountForm.name().value.set(name);
    expect(openAccountForm.name().valid()).toBe(false);
  });
});
