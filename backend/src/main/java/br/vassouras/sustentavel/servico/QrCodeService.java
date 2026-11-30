package br.vassouras.sustentavel.servico;

import br.vassouras.sustentavel.config.AppProperties;
import br.vassouras.sustentavel.dominio.PontoEntrega;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.Map;

/** Geração do QR Code identificador do ponto. O conteúdo é uma URL do frontend com o identificador opaco do ponto. */
@Service
public class QrCodeService {
    private final AppProperties props;

    public QrCodeService(AppProperties props) {
        this.props = props;
    }

    public String conteudo(PontoEntrega p) {
        return props.getFrontendUrl() + "/registrar-entrega?pev=" + p.getQrToken();
    }

    public byte[] png(PontoEntrega p, int tamanho) {
        try {
            BitMatrix m = new QRCodeWriter().encode(conteudo(p), BarcodeFormat.QR_CODE, tamanho, tamanho,
                    Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 2));
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(m, "PNG", out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar QR Code", e);
        }
    }
}
