import { schema, validate, validateStandardSchema } from '@angular/forms/signals';
import * as z from 'zod';
import { AccountResponse } from '../../api';
import { zTransferRequest } from '../../api/zod.gen';

export type TransferForm = { fromAccountId: string; toIban: string; amount: number };

const IBAN_FORMAT = /^[A-Z]{2}\d{2}[A-Z0-9]{11,30}$/;
const AMOUNT_ERROR = 'Enter an amount above 0 with at most two decimals.';

/** The IBAN as the server expects it: without spaces, in capitals. */
export const compactIban = (iban: string) => iban.replace(/\s/g, '').toUpperCase();

export function transferSchema(accounts: AccountResponse[]) {
  const accountWithId = (id: string) => accounts.find((account) => account.id === id)!;

  return schema<TransferForm>((path) => {
    validateStandardSchema(
      path,
      zTransferRequest.extend({
        toIban: z
          .string()
          .refine(
            (iban) => IBAN_FORMAT.test(compactIban(iban)),
            'Enter a valid IBAN, for example LU28 0019 4006 4475 0000.',
          ),
        amount: z.number(AMOUNT_ERROR).gt(0, AMOUNT_ERROR).multipleOf(0.01, AMOUNT_ERROR),
      }),
    );

    // The server checks these two again (422 and 409).
    validate(path.toIban, ({ value, valueOf }) =>
      compactIban(value()) === accountWithId(valueOf(path.fromAccountId)).iban
        ? {
            kind: 'sameAccount',
            message: 'Choose another account than the one you transfer from.',
          }
        : undefined,
    );
    validate(path.amount, ({ value, valueOf }) =>
      value() > accountWithId(valueOf(path.fromAccountId)).balance
        ? { kind: 'insufficientFunds', message: 'The amount exceeds the balance of this account.' }
        : undefined,
    );
  });
}
