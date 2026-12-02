import type { Material } from '../api/tipos';

type Props = {
  materiais: Material[];
  ativoId?: string;
  onSelecionar: (m: Material | null) => void;
};

export function ChipsMateriais({ materiais, ativoId, onSelecionar }: Props) {
  return (
    <div className="chips" role="group" aria-label="Materiais">
      {materiais.map((m) => {
        const ativo = String(m.id) === ativoId;
        return (
          <button key={m.id} type="button" aria-pressed={ativo} onClick={() => onSelecionar(ativo ? null : m)}>
            {m.nome}
          </button>
        );
      })}
    </div>
  );
}