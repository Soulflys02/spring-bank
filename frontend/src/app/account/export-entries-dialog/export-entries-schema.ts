import { required, schema } from '@angular/forms/signals';

export type ExportEntriesForm = {
  from: Date | null;
  to: Date | null;
};

export const exportEntriesSchema = schema<ExportEntriesForm>((path) => {
  required(path.from);
  required(path.to);
});
