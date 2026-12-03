import { Pipe, PipeTransform } from '@angular/core';

/**
 * Shows an IBAN in its print format: blocks of four characters separated by spaces,
 * the last block possibly shorter.
 *
 * Expects the electronic format sent by the API (no spaces).
 */
@Pipe({
  name: 'iban',
})
export class IbanPipe implements PipeTransform {
  transform(iban: string): string {
    return iban.replace(/(.{4})(?!$)/g, '$1 ');
  }
}
