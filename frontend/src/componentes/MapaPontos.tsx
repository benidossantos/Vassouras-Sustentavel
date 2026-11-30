import { useEffect, useState } from 'react';
import { MapContainer, Marker, Popup, TileLayer, Circle, useMap } from 'react-leaflet';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { Link } from 'react-router-dom';
import type { PontoPublico } from '../api/tipos';
import { rotulo } from '../utilitarios/formato';

const CENTRO_VASSOURAS: [number, number] = [-22.4039, -43.6626];

function icone(cor: string) {
  return L.divIcon({
    className: '',
    html: `<svg width="30" height="40" viewBox="0 0 30 40" xmlns="http://www.w3.org/2000/svg"><path d="M15 39s13-13.4 13-23A13 13 0 0 0 2 16c0 9.6 13 23 13 23z" fill="${cor}" stroke="#fff" stroke-width="2"/><circle cx="15" cy="15" r="5" fill="#fff"/></svg>`,
    iconSize: [30, 40],
    iconAnchor: [15, 39],
    popupAnchor: [0, -34],
  });
}
const ICONE_ATIVO = icone('#0d5b3f');
const ICONE_INATIVO = icone('#9aa59e');
const ICONE_MANUT = icone('#e9a63c');
const ICONE_USUARIO = L.divIcon({ className: '', html: '<div style="width:18px;height:18px;border-radius:50%;background:#1b63b8;border:3px solid #fff;box-shadow:0 0 0 2px #1b63b8"></div>', iconSize: [18, 18], iconAnchor: [9, 9] });

function Enquadrar({ pontos, usuario }: { pontos: PontoPublico[]; usuario?: [number, number] | null }) {
  const map = useMap();
  useEffect(() => {
    const coords: [number, number][] = pontos.map((p) => [Number(p.latitude), Number(p.longitude)]);
    if (usuario) coords.push(usuario);
    if (coords.length > 1) map.fitBounds(L.latLngBounds(coords), { padding: [40, 40], maxZoom: 16 });
    else if (coords.length === 1) map.setView(coords[0], 16);
  }, [pontos, usuario, map]);
  return null;
}

export function MapaPontos({ pontos, pequeno, mostrarLocalizacao = true, raio }: { pontos: PontoPublico[]; pequeno?: boolean; mostrarLocalizacao?: boolean; raio?: number }) {
  const [usuario, setUsuario] = useState<[number, number] | null>(null);
  const [msg, setMsg] = useState<string | null>(null);

  const localizar = () => {
    if (!navigator.geolocation) return setMsg('Seu navegador não permite obter a localização.');
    setMsg('Obtendo sua localização…');
    navigator.geolocation.getCurrentPosition(
      (pos) => { setUsuario([pos.coords.latitude, pos.coords.longitude]); setMsg(null); },
      () => setMsg('Não foi possível obter sua localização. Verifique a permissão do navegador.'),
      { enableHighAccuracy: true, timeout: 15000 },
    );
  };

  return (
    <div>
      {mostrarLocalizacao && (
        <div className="linha" style={{ marginBottom: 10 }}>
          <button type="button" className="botao botao-secundario botao-pequeno" onClick={localizar}>Mostrar minha localização</button>
          <span className="texto-suave" style={{ fontSize: '0.85rem' }}>Sua localização é usada apenas no seu navegador e não é armazenada.</span>
          {msg && <span role="status" style={{ fontSize: '0.85rem' }}>{msg}</span>}
        </div>
      )}
      <MapContainer center={CENTRO_VASSOURAS} zoom={14} className={`mapa ${pequeno ? 'mapa-pequeno' : ''}`} scrollWheelZoom={false}>
        <TileLayer attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>' url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
        <Enquadrar pontos={pontos} usuario={usuario} />
        {pontos.map((p) => (
          <Marker key={p.id} position={[Number(p.latitude), Number(p.longitude)]} icon={p.status === 'ATIVO' ? ICONE_ATIVO : p.status === 'MANUTENCAO' ? ICONE_MANUT : ICONE_INATIVO}>
            <Popup>
              <strong>{p.nome}</strong>
              <div>{p.endereco} — {p.bairro?.nome}</div>
              <div>Situação: {rotulo(p.status)}</div>
              {p.horarioFuncionamento && <div>Horário: {p.horarioFuncionamento}</div>}
              <div style={{ marginTop: 4 }}>Aceita: {p.materiais.map((m) => m.nome).join(', ') || '—'}</div>
              <Link to={`/pontos/${p.id}`}>Ver detalhes</Link>
            </Popup>
          </Marker>
        ))}
        {raio && pontos.length === 1 && <Circle center={[Number(pontos[0].latitude), Number(pontos[0].longitude)]} radius={raio} pathOptions={{ color: '#1f7a52' }} />}
        {usuario && <Marker position={usuario} icon={ICONE_USUARIO}><Popup>Você está aqui</Popup></Marker>}
      </MapContainer>
    </div>
  );
}
