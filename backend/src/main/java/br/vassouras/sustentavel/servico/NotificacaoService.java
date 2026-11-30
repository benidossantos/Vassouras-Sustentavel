package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.NaoEncontradoException;
import br.vassouras.sustentavel.comum.Pagina;
import br.vassouras.sustentavel.dominio.Notificacao;
import br.vassouras.sustentavel.dominio.Usuario;
import br.vassouras.sustentavel.dto.CidadaoDtos.NotificacaoDto;
import br.vassouras.sustentavel.repositorio.NotificacaoRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificacaoService {
    private final NotificacaoRepository repo;

    public NotificacaoService(NotificacaoRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public void notificar(Usuario usuario, String titulo, String mensagem, String link) {
        Notificacao n = new Notificacao();
        n.setUsuario(usuario);
        n.setTitulo(titulo);
        n.setMensagem(mensagem.length() > 1000 ? mensagem.substring(0, 1000) : mensagem);
        n.setLink(link);
        repo.save(n);
    }

    @Transactional(readOnly = true)
    public Pagina<NotificacaoDto> listar(Long usuarioId, int pagina, int tamanho) {
        return Pagina.de(repo.findByUsuarioIdOrderByCriadoEmDesc(usuarioId, PageRequest.of(pagina, Math.min(tamanho, 50))), NotificacaoDto::de);
    }

    @Transactional(readOnly = true)
    public long naoLidas(Long usuarioId) {
        return repo.countByUsuarioIdAndLidaFalse(usuarioId);
    }

    @Transactional
    public void marcarLida(Long usuarioId, Long id) {
        Notificacao n = repo.findById(id).filter(x -> x.getUsuario().getId().equals(usuarioId))
                .orElseThrow(() -> new NaoEncontradoException("Notificação não encontrada"));
        n.setLida(true);
    }

    @Transactional
    public void marcarTodas(Long usuarioId) {
        repo.marcarTodasLidas(usuarioId);
    }
}
