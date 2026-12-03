import { schema, validateStandardSchema } from '@angular/forms/signals';
import { DepositRequest } from '../../api';
import { zDepositRequest } from '../../api/zod.gen';

export const depositSchema = schema<DepositRequest>((path) =>
  validateStandardSchema(
    path,
    zDepositRequest.extend({ amount: zDepositRequest.shape.amount.multipleOf(0.01) }),
  ),
);
