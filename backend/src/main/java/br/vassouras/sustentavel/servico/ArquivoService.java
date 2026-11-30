package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.comum.CriptografiaService;
import br.vassouras.sustentavel.comum.NaoEncontradoException;
import br.vassouras.sustentavel.comum.NegocioException;
import br.vassouras.sustentavel.config.AppProperties;
import br.vassouras.sustentavel.dominio.Anexo;
import br.vassouras.sustentavel.dominio.Usuario;
import br.vassouras.sustentavel.repositorio.AnexoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.UUID;

/**
 * Armazenamento de anexos fora da pasta pública, com validação de tamanho, tipo declarado e assinatura real
 * do arquivo (magic bytes). O nome original nunca é usado no sistema de arquivos.
 */
@Service
public class ArquivoService {
    private static final Map<String, String> EXTENSOES = Map.of("image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp");
    private final AppProperties props;
    private final AnexoRepository anexos;

    public ArquivoService(AppProperties props, AnexoRepository anexos) {
        this.props = props;
        this.anexos = anexos;
    }

    public static String detectarTipo(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return "image/jpeg";
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return "image/png";
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') return "image/webp";
        return null;
    }

    @Transactional
    public Anexo salvar(MultipartFile arquivo, String entidade, Long entidadeId, Usuario autor, boolean publico) {
        if (arquivo == null || arquivo.isEmpty()) throw new NegocioException("ARQUIVO_VAZIO", "Arquivo vazio.");
        if (arquivo.getSize() > props.getUploads().getTamanhoMaximoBytes()) throw new NegocioException("ARQUIVO_GRANDE", "O arquivo excede o limite de " + (props.getUploads().getTamanhoMaximoBytes() / 1024 / 1024) + " MB.");
        if (anexos.countByEntidadeAndEntidadeId(entidade, entidadeId) >= 5) throw new NegocioException("LIMITE_ANEXOS", "Limite de 5 anexos atingido.");
        try {
            byte[] dados = arquivo.getBytes();
            String tipoReal = detectarTipo(dados);
            if (tipoReal == null || !props.getUploads().getTiposPermitidos().contains(tipoReal)) {
                throw new NegocioException("TIPO_ARQUIVO", "Formato não permitido. Envie imagens JPG, PNG ou WEBP.");
            }
            String nome = UUID.randomUUID().toString().replace("-", "") + EXTENSOES.get(tipoReal);
            Path dir = Path.of(props.getUploads().getDiretorio()).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Files.write(dir.resolve(nome), dados, StandardOpenOption.CREATE_NEW);
            Anexo a = new Anexo();
            a.setEntidade(entidade);
            a.setEntidadeId(entidadeId);
            String original = arquivo.getOriginalFilename() == null ? "arquivo" : arquivo.getOriginalFilename().replaceAll("[^\\w.\\- ]", "_");
            a.setNomeOriginal(original.length() > 200 ? original.substring(0, 200) : original);
            a.setNomeArmazenado(nome);
            a.setContentType(tipoReal);
            a.setTamanhoBytes(dados.length);
            a.setSha256(CriptografiaService.sha256(dados));
            a.setPublico(publico);
            a.setEnviadoPor(autor);
            return anexos.save(a);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao armazenar arquivo", e);
        }
    }

    public byte[] ler(Anexo a) {
        try {
            Path dir = Path.of(props.getUploads().getDiretorio()).toAbsolutePath().normalize();
            Path p = dir.resolve(a.getNomeArmazenado()).normalize();
            if (!p.startsWith(dir)) throw new NaoEncontradoException("Arquivo não encontrado");
            return Files.readAllBytes(p);
        } catch (IOException e) {
            throw new NaoEncontradoException("Arquivo não encontrado");
        }
    }

    @Transactional(readOnly = true)
    public Anexo buscar(Long id) {
        return anexos.findById(id).orElseThrow(() -> new NaoEncontradoException("Arquivo não encontrado"));
    }
}
