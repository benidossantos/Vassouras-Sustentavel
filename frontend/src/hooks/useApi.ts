import { useCallback, useEffect, useRef, useState } from 'react';
import { api, ErroApi, type Opcoes } from '../api/cliente';

/** Carrega dados de um endpoint, com estados de carregamento e erro. */
export function useApi<T>(caminho: string | null, params?: Opcoes['params']) {
  const [dados, setDados] = useState<T | null>(null);
  const [carregando, setCarregando] = useState(!!caminho);
  const [erro, setErro] = useState<string | null>(null);
  const chave = JSON.stringify(params ?? {});
  const atual = useRef(0);

  const recarregar = useCallback(async () => {
    if (!caminho) return;
    const id = ++atual.current;
    setCarregando(true);
    setErro(null);
    try {
      const r = await api<T>(caminho, { params: JSON.parse(chave) });
      if (id === atual.current) setDados(r);
    } catch (e) {
      if (id === atual.current) setErro(e instanceof ErroApi ? e.message : 'Erro ao carregar dados.');
    } finally {
      if (id === atual.current) setCarregando(false);
    }
  }, [caminho, chave]);

  useEffect(() => {
    void recarregar();
  }, [recarregar]);

  return { dados, carregando, erro, recarregar, setDados };
}
