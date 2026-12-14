import { Injector, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FieldTree, form } from '@angular/forms/signals';
import { accountNameSchema } from './account-name-schema';

describe('accountNameSchema', () => {
  let nameForm: FieldTree<{ name: string }>;

  beforeEach(() => {
    nameForm = form(signal({ name: '' }), accountNameSchema, {
      injector: TestBed.inject(Injector),
    });
  });

  it('accepts a non-empty name', () => {
    nameForm.name().value.set('Savings account');
    expect(nameForm.name().valid()).toBe(true);
  });

  it.each(['', '   ', 'Name that is 31 characters long'])('rejects "%s"', (name) => {
    nameForm.name().value.set(name);
    expect(nameForm.name().valid()).toBe(false);
  });
});
