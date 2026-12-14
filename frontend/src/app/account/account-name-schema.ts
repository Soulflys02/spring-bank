import { schema, validateStandardSchema } from '@angular/forms/signals';
import * as z from 'zod';

export const accountNameSchema = schema<{ name: string }>((path) => {
  validateStandardSchema(
    path,
    z.object({
      name: z.string().trim().min(1, 'Enter a name.').max(30, 'Use at most 30 characters.'),
    }),
  );
});
