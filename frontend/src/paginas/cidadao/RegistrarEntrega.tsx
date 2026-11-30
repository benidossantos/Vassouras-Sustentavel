import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../../api/cliente';
import type { Entrega, PontoPublico } from '../../api/tipos';
import { LeitorQr } from '../../componentes/LeitorQr';
import { Alerta, CabecalhoPagina, SeloDemo } from '../../componentes/Ui';
import { distanciaMetros, novaChave, numero, rotulo } from '../../utilitarios/formato';

type Etapa = 'ler' | 'local' | 'materiais' | 'concluido';
interface Posicao { latitude: number; longitude: number; precisao: number }

export default function RegistrarEntrega() {
  const [params] = useSearchParams();
  const [etapa, setEtapa] = useState<Etapa>('ler');
  const [qr, setQr] = useState<string | null>(null);
  const [codigoManual, setCodigoManual] = useState('');
  const [ponto, setPonto] = useState<PontoPublico | null>(null);
  const [posicao, setPosicao] = useState<Posicao | null>(null);
  const [quantidades, setQuantidades] = useState<Record<number, string>>({});
  const [erro, setErro] = useState<string | null>(null);
  const [ocupado, setOcupado] = useState(false);
  const [resultado, setResultado] = useState<Entrega | null>(null);
  const [usarCamera, setUsarCamera] = useState(false);
  const chave = useRef(novaChave()); // garante que reenvios da mesma entrega não a dupliquem

  const identificar = useCallback(async (conteudo: string) => {
    setErro(null);
    setOcupado(true);
    try {
      const p = await api<PontoPublico>('/api/publico/pontos/qr', { params: { codigo: conteudo } });
      setQr(conteudo);
      setPonto(p);
      setUsarCamera(false);
      setEtapa('local');
    } catch (e) {
      setErro((e as Error).message);
      setUsarCamera(false);
    } finally {
      setOcupado(false);
    }
  }, []);

  useEffect(() => {
    const pev = params.get('pev');
    if (pev) void identificar(window.location.href);
  }, [params, identificar]);

  const obterLocal = () => {
    setErro(null);
    if (!navigator.geolocation) return setErro('Seu navegador não permite obter a localização.');
    setOcupado(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setPosicao({ latitude: pos.coords.latitude, longitude: pos.coords.longitude, precisao: pos.coords.accuracy });
        setOcupado(false);
        setEtapa('materiais');
      },
      (e) => {
        setOcupado(false);
        setErro(e.code === e.PERMISSION_DENIED ? 'Você precisa autorizar a localização para registrar a entrega.' : 'Não foi possível obter sua localização. Tente novamente em local aberto.');
      },
      { enableHighAccuracy: true, timeout: 20000, maximumAge: 0 },
    );
  };

  const distancia = useMemo(() => (ponto && posicao ? distanciaMetros(posicao.latitude, posicao.longitude, Number(ponto.latitude), Number(ponto.longitude)) : null), [ponto, posicao]);

  const itens = Object.entries(quantidades).filter(([, q]) => q && Number(q.replace(',', '.')) > 0).map(([id, q]) => ({ materialId: Number(id), quantidade: Number(q.replace(',', '.')) }));

  const registrar = async () => {
    if (!ponto || !posicao || !qr) return;
    if (itens.length === 0) return setErro('Selecione ao menos um material e informe a quantidade.');
    setErro(null);
    setOcupado(true);
    try {
      const r = await api<Entrega>('/api/me/entregas', {
        metodo: 'POST',
        corpo: { qrCode: qr, chaveIdempotencia: chave.current, latitude: posicao.latitude, longitude: posicao.longitude, precisaoMetros: posicao.precisao, itens },
      });
      setResultado(r);
      setEtapa('concluido');
    } catch (e) {
      setErro((e as Error).message);
    } finally {
      setOcupado(false);
    }
  };

  const reiniciar = () => {
    chave.current = novaChave();
    setEtapa('ler'); setPonto(null); setQr(null); setPosicao(null); setQuantidades({}); setResultado(null); setErro(null);
  };

  const ETAPAS: [Etapa, string][] = [['ler', '1. QR Code'], ['local', '2. Localização'], ['materiais', '3. Materiais'], ['concluido', '4. Enviado']];
  const ordem = ETAPAS.findIndex((x) => x[0] === etapa);

  return (
    <>
      <CabecalhoPagina titulo="Registrar entrega" descricao="Leia o QR Code do ponto de entrega, confirme sua localização e informe os materiais. Os pontos são creditados somente após a validação." />
      <div className="container conteudo-pagina" style={{ maxWidth: 760 }}>
        <div className="etapas" aria-label="Etapas">
          {ETAPAS.map(([k, t], i) => <span key={k} className={i === ordem ? 'ativa' : i < ordem ? 'feita' : ''} aria-current={i === ordem ? 'step' : undefined}>{t}</span>)}
        </div>
        {erro && <Alerta tipo="erro">{erro}</Alerta>}

        {etapa === 'ler' && (
          <div className="cartao">
            <h2 style={{ fontSize: '1.25rem' }}>Leia o QR Code do ponto</h2>
            <p className="texto-suave">O QR Code fica afixado no ponto de entrega. Ele apenas identifica o local; nenhum ponto é concedido pela leitura.</p>
            {usarCamera ? <LeitorQr aoLer={identificar} /> : <button className="botao" onClick={() => setUsarCamera(true)} disabled={ocupado}>Abrir câmera</button>}
            <details style={{ marginTop: 18 }}>
              <summary>Não consegue usar a câmera? Digite o código</summary>
              <div className="linha" style={{ marginTop: 10 }}>
                <label htmlFor="codigo-manual" className="sr-only">Código do QR</label>
                <input id="codigo-manual" value={codigoManual} onChange={(e) => setCodigoManual(e.target.value)} placeholder="Cole o endereço ou código lido" style={{ flex: 1 }} />
                <button className="botao botao-secundario" onClick={() => identificar(codigoManual)} disabled={!codigoManual || ocupado}>Identificar</button>
              </div>
            </details>
          </div>
        )}

        {ponto && etapa !== 'ler' && etapa !== 'concluido' && (
          <div className="cartao" style={{ marginBottom: 16 }}>
            <div className="linha-entre"><strong>{ponto.nome}</strong><SeloDemo mostrar={ponto.dadoDemonstracao} /></div>
            <div className="texto-suave">{ponto.endereco} — {ponto.bairro.nome}</div>
          </div>
        )}

        {etapa === 'local' && (
          <div className="cartao">
            <h2 style={{ fontSize: '1.25rem' }}>Confirme sua localização</h2>
            <p className="texto-suave">Para evitar fraudes, verificamos se você está próximo ao ponto. A localização é registrada apenas junto a esta entrega.</p>
            <button className="botao" onClick={obterLocal} disabled={ocupado}>{ocupado ? 'Obtendo localização…' : 'Autorizar e obter localização'}</button>
          </div>
        )}

        {etapa === 'materiais' && ponto && (
          <div className="cartao">
            {distancia !== null && (
              <Alerta tipo={distancia > 150 ? 'aviso' : 'info'}>Você está a aproximadamente {numero(distancia)} m do ponto (precisão do GPS: {numero(posicao?.precisao)} m). A conferência final é feita pelo servidor.</Alerta>
            )}
            <h2 style={{ fontSize: '1.25rem' }}>Quais materiais você entregou?</h2>
            <p className="texto-suave">Este ponto aceita somente os materiais abaixo. Informe uma quantidade aproximada; ela será conferida na validação.</p>
            <div className="pilha">
              {ponto.materiais.map((m) => {
                const sel = m.id in quantidades;
                return (
                  <div key={m.id} className={`material-chip ${sel ? 'selecionado' : ''}`}>
                    <input type="checkbox" id={`m-${m.id}`} checked={sel} onChange={(e) => setQuantidades((q) => { const n = { ...q }; if (e.target.checked) n[m.id] = '1'; else delete n[m.id]; return n; })} />
                    <label htmlFor={`m-${m.id}`} style={{ flex: 1, fontWeight: 600 }}>{m.nome}</label>
                    {sel && (
                      <span className="linha" style={{ gap: 6 }}>
                        <label htmlFor={`q-${m.id}`} className="sr-only">Quantidade de {m.nome}</label>
                        <input id={`q-${m.id}`} inputMode="decimal" value={quantidades[m.id]} onChange={(e) => setQuantidades((q) => ({ ...q, [m.id]: e.target.value }))} style={{ width: 100 }} />
                        <span>{rotulo(m.unidadeMedida)}</span>
                      </span>
                    )}
                  </div>
                );
              })}
            </div>
            <div className="linha" style={{ marginTop: 18 }}>
              <button className="botao" onClick={registrar} disabled={ocupado || itens.length === 0}>{ocupado ? 'Enviando…' : 'Registrar entrega'}</button>
              <button className="botao botao-secundario" onClick={reiniciar}>Cancelar</button>
            </div>
          </div>
        )}

        {etapa === 'concluido' && resultado && (
          <div className="cartao centro">
            <h2>Entrega registrada!</h2>
            <p>Código <strong>{resultado.codigo}</strong> — situação: <strong>{rotulo(resultado.status)}</strong>.</p>
            <p className="texto-suave">Os pontos serão creditados somente após a validação da Prefeitura. Você será notificado.</p>
            <div className="linha" style={{ justifyContent: 'center' }}>
              <Link to="/minha-conta/entregas" className="botao">Acompanhar entregas</Link>
              <button className="botao botao-secundario" onClick={reiniciar}>Registrar outra</button>
            </div>
          </div>
        )}
      </div>
    </>
  );
}
