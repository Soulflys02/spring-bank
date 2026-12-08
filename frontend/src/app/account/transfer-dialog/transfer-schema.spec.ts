import { Injector, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FieldTree, form } from '@angular/forms/signals';
import { AccountResponse } from '../../api';
import { TransferForm, transferSchema } from './transfer-schema';

describe('transferSchema', () => {
  const accounts: AccountResponse[] = [
    {
      id: '0193a1b2-0000-7000-8000-000000000001',
      name: 'Current account',
      iban: 'LU359990000000000001',
      balance: 1234.5,
    },
    {
      id: '0193a1b2-0000-7000-8000-000000000002',
      name: 'Savings account',
      iban: 'LU089990000000000002',
      balance: 1000.0,
    },
  ];

  let transferForm: FieldTree<TransferForm>;

  beforeEach(() => {
    transferForm = form(
      signal({ fromAccountId: accounts[0].id, toIban: '', amount: NaN }),
      transferSchema(accounts),
      { injector: TestBed.inject(Injector) },
    );
  });

  it('accepts an IBAN typed with spaces and an amount equal to the balance', () => {
    transferForm.toIban().value.set('lu08 9990 0000 0000 0002');
    transferForm.amount().value.set(1234.5);
    expect(transferForm().valid()).toBe(true);
  });

  it.each([
    {
      mistake: 'an empty IBAN',
      toIban: '',
      amount: 100,
      field: 'toIban',
      error: 'Enter a valid IBAN, for example LU28 0019 4006 4475 0000.',
    },
    {
      mistake: 'a malformed IBAN',
      toIban: 'LU12 3456',
      amount: 100,
      field: 'toIban',
      error: 'Enter a valid IBAN, for example LU28 0019 4006 4475 0000.',
    },
    {
      mistake: 'the IBAN of the debited account',
      toIban: 'lu35 9990 0000 0000 0001',
      amount: 100,
      field: 'toIban',
      error: 'Choose another account than the one you transfer from.',
    },
    {
      mistake: 'an empty amount',
      toIban: 'LU08 9990 0000 0000 0002',
      amount: NaN,
      field: 'amount',
      error: 'Enter an amount above 0 with at most two decimals.',
    },
    {
      mistake: 'an amount with more than two decimals',
      toIban: 'LU08 9990 0000 0000 0002',
      amount: 10.555,
      field: 'amount',
      error: 'Enter an amount above 0 with at most two decimals.',
    },
    {
      mistake: 'an amount above the balance',
      toIban: 'LU08 9990 0000 0000 0002',
      amount: 1234.51,
      field: 'amount',
      error: 'The amount exceeds the balance of this account.',
    },
  ] as const)('rejects $mistake with a readable message', ({ toIban, amount, field, error }) => {
    transferForm.toIban().value.set(toIban);
    transferForm.amount().value.set(amount);

    const messages = transferForm[field]()
      .errors()
      .map((validationError) => validationError.message);
    expect(messages).toEqual([error]);
  });
});
