import { Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { ExportEntriesForm, exportEntriesSchema } from './export-entries-schema';
import { form, FormRoot, FormField } from '@angular/forms/signals';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { provideDateFnsAdapter } from '@angular/material-date-fns-adapter';
import { MAT_DATE_LOCALE } from '@angular/material/core';
import { enGB } from 'date-fns/locale';
import { format } from 'date-fns';
import { firstValueFrom } from 'rxjs';
import { AccountApi } from '../account-api';

@Component({
  imports: [
    MatDialogModule,
    MatButtonModule,
    MatFormFieldModule,
    FormRoot,
    FormField,
    MatDatepickerModule,
  ],
  selector: 'app-export-entries-dialog',
  templateUrl: './export-entries-dialog.html',
  providers: [provideDateFnsAdapter(), { provide: MAT_DATE_LOCALE, useValue: enGB }],
})
export class ExportEntriesDialog {
  private readonly accountId = inject<string>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef<ExportEntriesDialog>);
  private readonly accountApi = inject(AccountApi);
  private readonly exportModel = signal<ExportEntriesForm>({
    from: null,
    to: null,
  });
  protected readonly exportForm = form(this.exportModel, exportEntriesSchema, {
    submission: {
      action: async (field) => {
        const { from, to } = field().value();
        const period = { from: format(from!, 'yyyy-MM-dd'), to: format(to!, 'yyyy-MM-dd') };

        try {
          const file = await firstValueFrom(this.accountApi.exportEntries(this.accountId, period));
          // The API needs the access token, so a plain link to it cannot download the file.
          const url = URL.createObjectURL(file);
          const link = document.createElement('a');
          link.href = url;
          link.download = 'entries.csv';
          link.click();
          URL.revokeObjectURL(url);
          this.dialogRef.close();
        } catch {
          // The error interceptor already shows it, keep the dialog open so the user can retry.
        }
      },
    },
  });
}
