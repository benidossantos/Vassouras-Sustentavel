package br.vassouras.sustentavel.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "app")
@Getter @Setter
public class AppProperties {
    private String frontendUrl = "http://localhost:5173";
    private List<String> corsOrigins = new ArrayList<>(List.of("http://localhost:5173"));
    private Jwt jwt = new Jwt();
    private Cripto cripto = new Cripto();
    private Uploads uploads = new Uploads();
    private Antifraude antifraude = new Antifraude();
    private Mail mail = new Mail();
    private Demo demo = new Demo();
    private Backup backup = new Backup();
    private Login login = new Login();

    @Getter @Setter
    public static class Jwt {
        /** Segredo HMAC com no mínimo 32 bytes */
        private String segredo;
        private long acessoMinutos = 30;
        private long refreshDias = 7;
        private String emissor = "vassouras-sustentavel";
    }

    @Getter @Setter
    public static class Cripto {
        /** Chave AES-256 em Base64 (32 bytes) usada para cifrar o CPF */
        private String chaveCpf;
        /** Chave HMAC usada para gerar o hash pesquisável do CPF */
        private String chaveHash;
    }

    @Getter @Setter
    public static class Uploads {
        private String diretorio = "./data/uploads";
        private long tamanhoMaximoBytes = 5 * 1024 * 1024;
        private List<String> tiposPermitidos = new ArrayList<>(List.of("image/jpeg", "image/png", "image/webp"));
    }

    @Getter @Setter
    public static class Antifraude {
        private int maxEntregasPorDia = 5;
        private int intervaloMinimoMesmoPontoMinutos = 60;
        private double precisaoMaximaMetros = 150;
        private double velocidadeMaximaKmh = 120;
        private int suspeitasParaBloqueio = 3;
        private int janelaSuspeitasDias = 7;
        private int horasBloqueio = 24;
        private double quantidadeMaximaPorItem = 500;
    }

    @Getter @Setter
    public static class Mail {
        private boolean habilitado = false;
        private String remetente = "nao-responda@vassouras-sustentavel.local";
    }

    @Getter @Setter
    public static class Demo {
        private boolean habilitado = false;
    }

    @Getter @Setter
    public static class Backup {
        private String pgDump = "pg_dump";
        private String diretorio = "./data/backups";
        private String host = "localhost";
        private int porta = 5432;
        private String banco = "vassouras";
        private String usuario = "vassouras";
        private String senha = "";
    }

    @Getter @Setter
    public static class Login {
        private int maxTentativas = 5;
        private int minutosBloqueio = 15;
    }
}
