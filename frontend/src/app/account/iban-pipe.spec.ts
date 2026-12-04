import { IbanPipe } from './iban-pipe';

describe('IbanPipe', () => {
  const pipe = new IbanPipe();

  it('groups the IBAN in blocks of four characters', () => {
    expect(pipe.transform('LU359990000000000001')).toBe('LU35 9990 0000 0000 0001');
  });

  it('keeps a shorter last block', () => {
    expect(pipe.transform('DE89370400440532013000')).toBe('DE89 3704 0044 0532 0130 00');
  });
});
