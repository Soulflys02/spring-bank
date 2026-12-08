import { schema, validateStandardSchema } from '@angular/forms/signals';
import { OpenAccountRequest } from '../../api';
import { zOpenAccountRequest } from '../../api/zod.gen';
import * as z from 'zod';

export const openAccountSchema = schema<OpenAccountRequest>((path) => {
  validateStandardSchema(
    path,
    zOpenAccountRequest.extend({
      name: z
        .string()
        .trim()
        .min(1, 'Enter a name.')
        .max(30, 'Use at most 30 characters.'),
    }),
  );
});
