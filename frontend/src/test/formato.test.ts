import { describe, expect, it } from 'vitest';
import { cpfValido, distanciaMetros, emailValido, mascararCpf, mascararTelefone, rotulo, senhaForte } from '../utilitarios/formato';

describe('validações e formatação', () => {
  it('valida CPF pelos dígitos verificadores', () => {
    expect(cpfValido('529.982.247-25')).toBe(true);
    expect(cpfValido('111.444.777-35')).toBe(true);
    expect(cpfValido('111.111.111-11')).toBe(false);
    expect(cpfValido('529.982.247-24')).toBe(false);
    expect(cpfValido('123')).toBe(false);
  });

  it('exige senha com letras e números', () => {
    expect(senhaForte('Senha123')).toBe(true);
    expect(senhaForte('senhasemnumero')).toBe(false);
    expect(senhaForte('1234567')).toBe(false);
  });

  it('aplica máscaras', () => {
    expect(mascararCpf('52998224725')).toBe('529.982.247-25');
    expect(mascararTelefone('24999990000')).toBe('(24) 99999-0000');
    expect(emailValido('a@b.co')).toBe(true);
    expect(emailValido('a@b')).toBe(false);
  });

  it('calcula distância aproximada', () => {
    const d = distanciaMetros(-22.4039, -43.6626, -22.4049, -43.6626);
    expect(d).toBeGreaterThan(105);
    expect(d).toBeLessThan(116);
  });

  it('traduz rótulos de domínio', () => {
    expect(rotulo('EM_REVISAO')).toBe('Em revisão');
    expect(rotulo(undefined)).toBe('—');
  });
});
