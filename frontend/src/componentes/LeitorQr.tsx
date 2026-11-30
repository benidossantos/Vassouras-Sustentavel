import { useEffect, useRef, useState } from 'react';

/**
 * Leitura de QR Code pela câmera (html5-qrcode). O conteúdo lido apenas identifica o ponto;
 * nenhum ponto é concedido pela leitura.
 */
export function LeitorQr({ aoLer }: { aoLer: (texto: string) => void }) {
  const id = useRef(`leitor-${Math.random().toString(36).slice(2)}`);
  const [erro, setErro] = useState<string | null>(null);
  const lido = useRef(false);

  useEffect(() => {
    let ativo = true;
    let leitor: { stop: () => Promise<void>; isScanning?: boolean } | null = null;
    (async () => {
      try {
        const { Html5Qrcode } = await import('html5-qrcode');
        if (!ativo) return;
        const h = new Html5Qrcode(id.current);
        leitor = h as unknown as typeof leitor;
        await h.start({ facingMode: 'environment' }, { fps: 10, qrbox: { width: 240, height: 240 } }, (texto) => {
          if (lido.current) return;
          lido.current = true;
          aoLer(texto);
        }, () => undefined);
      } catch {
        if (ativo) setErro('Não foi possível acessar a câmera. Autorize o uso da câmera no navegador ou digite o código impresso abaixo do QR Code.');
      }
    })();
    return () => {
      ativo = false;
      if (leitor?.isScanning) void leitor.stop().catch(() => undefined);
    };
  }, [aoLer]);

  return (
    <div>
      <div id={id.current} className="leitor-qr" aria-label="Visualização da câmera para leitura do QR Code" />
      {erro && <div className="alerta alerta-aviso" style={{ marginTop: 12 }} role="alert">{erro}</div>}
    </div>
  );
}
