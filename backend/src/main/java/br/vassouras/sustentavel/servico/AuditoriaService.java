package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.Requisicao;
import br.vassouras.sustentavel.dominio.Auditoria;
import br.vassouras.sustentavel.repositorio.AuditoriaRepository;
import br.vassouras.sustentavel.seguranca.UsuarioAutenticado;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Registro de auditoria das operações administrativas. Nunca grava CPF, senhas ou tokens. */
@Service
public class AuditoriaService {
    private final AuditoriaRepository repo;

    public AuditoriaService(AuditoriaRepository repo) {
        this.repo = repo;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(String acao, String entidade, Object entidadeId, String detalhes) {
        Auditoria a = new Auditoria();
        a.setUsuarioId(UsuarioAutenticado.idOuNulo());
        a.setUsuarioEmail(UsuarioAutenticado.email());
        a.setAcao(acao);
        a.setEntidade(entidade);
        a.setEntidadeId(entidadeId == null ? null : String.valueOf(entidadeId));
        a.setDetalhes(detalhes == null ? null : (detalhes.length() > 4000 ? detalhes.substring(0, 4000) : detalhes));
        a.setIpOrigem(Requisicao.ip());
        repo.save(a);
    }
}
