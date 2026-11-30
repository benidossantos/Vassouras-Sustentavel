package br.vassouras.sustentavel.comum;

import br.vassouras.sustentavel.config.AppProperties;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Proteção de dados pessoais: o CPF é armazenado cifrado (AES-256-GCM) e acompanhado de um
 * hash HMAC-SHA256 usado para garantir unicidade sem expor o valor original.
 */
@Service
public class CriptografiaService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final SecretKeySpec chaveAes;
    private final SecretKeySpec chaveHmac;

    public CriptografiaService(AppProperties props) {
        byte[] aes = Base64.getDecoder().decode(props.getCripto().getChaveCpf());
        if (aes.length != 32) throw new IllegalStateException("app.cripto.chave-cpf deve ter 32 bytes em Base64");
        byte[] hmac = props.getCripto().getChaveHash().getBytes(StandardCharsets.UTF_8);
        if (hmac.length < 32) throw new IllegalStateException("app.cripto.chave-hash deve ter ao menos 32 caracteres");
        this.chaveAes = new SecretKeySpec(aes, "AES");
        this.chaveHmac = new SecretKeySpec(hmac, "HmacSHA256");
    }

    public String cifrar(String texto) {
        try {
            byte[] iv = new byte[12];
            RANDOM.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, chaveAes, new GCMParameterSpec(128, iv));
            byte[] cifrado = c.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + cifrado.length).put(iv).put(cifrado).array());
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao cifrar dado", e);
        }
    }

    public String decifrar(String base64) {
        try {
            byte[] dados = Base64.getDecoder().decode(base64);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, chaveAes, new GCMParameterSpec(128, dados, 0, 12));
            return new String(c.doFinal(dados, 12, dados.length - 12), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao decifrar dado", e);
        }
    }

    public String hmac(String texto) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(chaveHmac);
            return HexFormat.of().formatHex(mac.doFinal(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar hash", e);
        }
    }

    public static String sha256(byte[] dados) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(dados));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static String sha256(String texto) {
        return sha256(texto.getBytes(StandardCharsets.UTF_8));
    }

    public static String tokenAleatorio() {
        byte[] b = new byte[32];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
}
