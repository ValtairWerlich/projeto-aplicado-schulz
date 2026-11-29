import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utilitário de higienização, normalização e integridade (AV 01 / AV 04).
 */
class SaneamentoMetrologico {
    private static final Pattern PADRAO_NUMERO = Pattern.compile("[-+]?\\d+(?:[.,]\\d+)?");
    private static final Pattern PADRAO_DATA_BR = Pattern.compile("^\\d{2}/\\d{2}/\\d{4}$");
    private static final Pattern PADRAO_DATA_ISO = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");

    public static String limparTexto(String valor, String fallback) {
        if (valor == null) {
            return fallback;
        }
        String limpo = valor.replaceAll("[\\t\\r\\n]+", " ")
                            .replaceAll("\\s{2,}", " ")
                            .trim();
        if (limpo.isEmpty() || limpo.equalsIgnoreCase("nan") || limpo.equalsIgnoreCase("null")) {
            return fallback;
        }
        return limpo;
    }

    public static boolean isNuloOuNaN(String valor) {
        if (valor == null) {
            return true;
        }
        String t = valor.trim();
        return t.isEmpty() || t.equalsIgnoreCase("nan") || t.equalsIgnoreCase("null") || t.equals("-");
    }

    public static Double parseNumeroSeguro(String valorBruto) {
        if (isNuloOuNaN(valorBruto)) {
            return null;
        }
        String normalizado = valorBruto.trim();
        // Caso tenha vírgula como decimal e ponto como milhar (ex.: 1.234,56) ou apenas vírgula (ex.: 0,050)
        if (normalizado.contains(",") && normalizado.contains(".")) {
            normalizado = normalizado.replace(".", "").replace(",", ".");
        } else if (normalizado.contains(",")) {
            normalizado = normalizado.replace(",", ".");
        }

        Matcher m = PADRAO_NUMERO.matcher(normalizado);
        if (!m.find()) {
            return null;
        }
        try {
            double v = Double.parseDouble(m.group().replace(",", "."));
            if (Double.isNaN(v) || Double.isInfinite(v)) {
                return null;
            }
            return v;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Normaliza datas em DD/MM/AAAA ou AAAA-MM-DD para AAAA-MM-DD.
     * Bloqueia "00/00/0000" ou datas inválidas.
     */
    public static String normalizarDataIso(String dataBruta) {
        String limpa = limparTexto(dataBruta, "");
        if (limpa.isEmpty() || limpa.equals("00/00/0000")) {
            throw new IllegalArgumentException("Data de calibração ausente ou inválida (00/00/0000).");
        }

        LocalDate data;
        try {
            if (PADRAO_DATA_BR.matcher(limpa).matches()) {
                data = LocalDate.parse(limpa, DateTimeFormatter.ofPattern("dd/MM/uuuu"));
            } else if (PADRAO_DATA_ISO.matcher(limpa).matches()) {
                data = LocalDate.parse(limpa, DateTimeFormatter.ISO_LOCAL_DATE);
            } else {
                throw new IllegalArgumentException("Formato de data não suportado: " + limpa);
            }
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data cronologicamente inválida: " + limpa, e);
        }

        if (data.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Data de calibração não pode ser futura: " + data);
        }
        return data.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    public static String gerarHashMd5(String... partes) {
        String base = String.join("|", partes).toUpperCase(Locale.ROOT).trim();
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(base.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo MD5 indisponível.", e);
        }
    }
}

/**
 * Entidade: Item / Instrumento Calibrado (tb_item_calibrado).
 */
class ItemCalibrado {
    private int idItem;
    private String cdInstrumento;
    private String nmDenominacao;
    private String nmFabricante;
    private double vlrNominalGeral;
    private String dsLocalizacao;

    public ItemCalibrado(String cdInstrumento, String nmDenominacao, String nmFabricante,
                         double vlrNominalGeral, String dsLocalizacao) {
        this.cdInstrumento = SaneamentoMetrologico.limparTexto(cdInstrumento, "SEM-TAG");
        this.nmDenominacao = SaneamentoMetrologico.limparTexto(nmDenominacao, "Dispositivo de Controle");
        this.nmFabricante = SaneamentoMetrologico.limparTexto(nmFabricante, "Não consta");
        this.vlrNominalGeral = vlrNominalGeral;
        this.dsLocalizacao = SaneamentoMetrologico.limparTexto(dsLocalizacao, "Metrologia");
    }

    public ItemCalibrado(int idItem, String cdInstrumento, String nmDenominacao, String nmFabricante,
                         double vlrNominalGeral, String dsLocalizacao) {
        this(cdInstrumento, nmDenominacao, nmFabricante, vlrNominalGeral, dsLocalizacao);
        this.idItem = idItem;
    }

    public int getIdItem() { return idItem; }
    public void setIdItem(int idItem) { this.idItem = idItem; }
    public String getCdInstrumento() { return cdInstrumento; }
    public String getNmDenominacao() { return nmDenominacao; }
    public String getNmFabricante() { return nmFabricante; }
    public double getVlrNominalGeral() { return vlrNominalGeral; }
    public String getDsLocalizacao() { return dsLocalizacao; }
}

/**
 * Entidade: Certificado de Calibração (tb_certificado_calibracao).
 */
class CertificadoCalibracao {
    private int idCertificado;
    private String nrCertificado;
    private String nrOs;
    private String dtCalibracao;
    private String dtValidade;
    private String nmTecnico;
    private String nmSolicitante;
    private double vlrTemperaturaAmbiente;
    private String stCertificado;
    private String dsObservacoes;

    public CertificadoCalibracao(String nrCertificado, String nrOs, String dtCalibracao, String dtValidade,
                                  String nmTecnico, String nmSolicitante, double vlrTemperaturaAmbiente,
                                  String stCertificado, String dsObservacoes) {
        this.nrCertificado = SaneamentoMetrologico.limparTexto(nrCertificado, "");
        this.nrOs = SaneamentoMetrologico.limparTexto(nrOs, "");
        this.dtCalibracao = SaneamentoMetrologico.normalizarDataIso(dtCalibracao);
        this.dtValidade = (dtValidade == null || dtValidade.isBlank() || dtValidade.equals("00/00/0000"))
                ? null : SaneamentoMetrologico.normalizarDataIso(dtValidade);
        this.nmTecnico = SaneamentoMetrologico.limparTexto(nmTecnico, "Metrologista Responsável");
        this.nmSolicitante = SaneamentoMetrologico.limparTexto(nmSolicitante, "Metrologia");
        this.vlrTemperaturaAmbiente = vlrTemperaturaAmbiente;
        this.stCertificado = SaneamentoMetrologico.limparTexto(stCertificado, "EMITIDO");
        this.dsObservacoes = SaneamentoMetrologico.limparTexto(dsObservacoes, "");

        if (this.nrCertificado.isEmpty() || this.nrOs.isEmpty()) {
            throw new IllegalArgumentException("Número do certificado e número da OS são obrigatórios.");
        }
    }

    public int getIdCertificado() { return idCertificado; }
    public void setIdCertificado(int idCertificado) { this.idCertificado = idCertificado; }
    public String getNrCertificado() { return nrCertificado; }
    public String getNrOs() { return nrOs; }
    public String getDtCalibracao() { return dtCalibracao; }
    public String getDtValidade() { return dtValidade; }
    public String getNmTecnico() { return nmTecnico; }
    public String getNmSolicitante() { return nmSolicitante; }
    public double getVlrTemperaturaAmbiente() { return vlrTemperaturaAmbiente; }
    public String getStCertificado() { return stCertificado; }
    public String getDsObservacoes() { return dsObservacoes; }
}

/**
 * Entidade e regra de avaliação metrológica: Resultado de Medição (tb_resultado_medicao).
 */
class ResultadoMedicao {
    private int idResultado;
    private int idCertificado;
    private int idItem;
    private String cdInstrumentoRef;
    private String nrOsRef;
    private String nmParametro;
    private double vlrNominal;
    private double tolSuperior;
    private double tolInferior;
    private double vlrMedida1;
    private Double vlrMedida2;
    private double vlrMedia;
    private double vlrDesvioPadrao;
    private double vlrErro;
    private double vlrIncertezaExp;
    private double vlrFatorK;
    private String strStatusAvaliacao;
    private String hashDuplicidade;

    public ResultadoMedicao(int idCertificado, int idItem, String nrOsRef, String cdInstrumentoRef,
                            String nmParametro, double vlrNominal, double tolSuperior, double tolInferior,
                            double vlrMedida1, Double vlrMedida2, double vlrIncertezaExp, double vlrFatorK) {
        validarFinito("vlrNominal", vlrNominal);
        validarFinito("tolSuperior", tolSuperior);
        validarFinito("tolInferior", tolInferior);
        validarFinito("vlrMedida1", vlrMedida1);
        validarFinito("vlrIncertezaExp", vlrIncertezaExp);
        validarFinito("vlrFatorK", vlrFatorK);
        if (vlrMedida2 != null) {
            validarFinito("vlrMedida2", vlrMedida2);
        }

        this.idCertificado = idCertificado;
        this.idItem = idItem;
        this.nrOsRef = SaneamentoMetrologico.limparTexto(nrOsRef, "");
        this.cdInstrumentoRef = SaneamentoMetrologico.limparTexto(cdInstrumentoRef, "");
        this.nmParametro = SaneamentoMetrologico.limparTexto(nmParametro, "");
        if (this.nmParametro.isEmpty()) {
            throw new IllegalArgumentException("Parâmetro avaliado não pode ser vazio.");
        }

        this.vlrNominal = vlrNominal;
        this.tolSuperior = tolSuperior;
        this.tolInferior = tolInferior;
        this.vlrMedida1 = vlrMedida1;
        this.vlrMedida2 = vlrMedida2;
        this.vlrIncertezaExp = vlrIncertezaExp;
        this.vlrFatorK = vlrFatorK;

        calcularEstatisticasEValidar();
    }

    private void validarFinito(String campo, double valor) {
        if (Double.isNaN(valor) || Double.isInfinite(valor)) {
            throw new IllegalArgumentException("Valor inválido ou NaN no campo: " + campo);
        }
    }

    public final void calcularEstatisticasEValidar() {
        double soma;
        double desvio = 0.0;

        if (vlrMedida2 != null) {
            soma = vlrMedida1 + vlrMedida2;
            this.vlrMedia = Math.round((soma / 2.0) * 100000.0) / 100000.0;
            double d1 = vlrMedida1 - vlrMedia;
            double d2 = vlrMedida2 - vlrMedia;
            desvio = Math.sqrt((d1 * d1 + d2 * d2) / 2.0);
        } else {
            this.vlrMedia = Math.round(vlrMedida1 * 100000.0) / 100000.0;
        }

        this.vlrDesvioPadrao = Math.round(desvio * 10000000.0) / 10000000.0;
        this.vlrErro = Math.round((this.vlrMedia - this.vlrNominal) * 100000.0) / 100000.0;

        // Suporta tolerâncias informadas como desvio relativo (ex.: +0.050 / -0.010) ou limite absoluto
        double limiteInferior = (tolInferior < 0) ? (vlrNominal + tolInferior) : (vlrNominal - Math.abs(tolInferior));
        double limiteSuperior = vlrNominal + Math.abs(tolSuperior);

        if (this.vlrMedia >= limiteInferior && this.vlrMedia <= limiteSuperior) {
            this.strStatusAvaliacao = "APROVADO";
        } else {
            this.strStatusAvaliacao = "REPROVADO";
        }

        String m2Str = (vlrMedida2 == null) ? "NULL" : String.format(Locale.US, "%.5f", vlrMedida2);
        this.hashDuplicidade = SaneamentoMetrologico.gerarHashMd5(
                nrOsRef,
                cdInstrumentoRef,
                nmParametro,
                String.format(Locale.US, "%.5f", vlrMedida1),
                m2Str
        );
    }

    public int getIdResultado() { return idResultado; }
    public void setIdResultado(int idResultado) { this.idResultado = idResultado; }
    public int getIdCertificado() { return idCertificado; }
    public int getIdItem() { return idItem; }
    public String getNmParametro() { return nmParametro; }
    public double getVlrNominal() { return vlrNominal; }
    public double getTolSuperior() { return tolSuperior; }
    public double getTolInferior() { return tolInferior; }
    public double getVlrMedida1() { return vlrMedida1; }
    public Double getVlrMedida2() { return vlrMedida2; }
    public double getVlrMedia() { return vlrMedia; }
    public double getVlrDesvioPadrao() { return vlrDesvioPadrao; }
    public double getVlrErro() { return vlrErro; }
    public double getVlrIncertezaExp() { return vlrIncertezaExp; }
    public double getVlrFatorK() { return vlrFatorK; }
    public String getStrStatusAvaliacao() { return strStatusAvaliacao; }
    public String getHashDuplicidade() { return hashDuplicidade; }
}

/**
 * Camada de acesso a dados (DAO) unificada para SQLite (AV 02 / AV 03 / AV 04).
 */
class BancoDadosDAO {
    private final String urlConexao;

    public BancoDadosDAO(String caminhoBanco) {
        this.urlConexao = "jdbc:sqlite:" + caminhoBanco;
    }

    public Connection conectar() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver SQLite JDBC não encontrado no classpath.", e);
        }
        Connection conn = DriverManager.getConnection(urlConexao);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    public void inicializarTabelas() throws SQLException {
        String sqlItem = """
            CREATE TABLE IF NOT EXISTS tb_item_calibrado (
                id_item INTEGER PRIMARY KEY AUTOINCREMENT,
                cd_instrumento TEXT NOT NULL UNIQUE,
                nm_denominacao TEXT NOT NULL,
                nm_fabricante TEXT NOT NULL DEFAULT 'Não consta',
                vlr_nominal_geral REAL NOT NULL DEFAULT 0.0,
                ds_localizacao TEXT DEFAULT 'Metrologia'
            );
        """;


        

        String sqlCertificado = """
            CREATE TABLE IF NOT EXISTS tb_certificado_calibracao (
                id_certificado INTEGER PRIMARY KEY AUTOINCREMENT,
                nr_certificado TEXT NOT NULL UNIQUE,
                nr_os TEXT NOT NULL,
                dt_calibracao TEXT NOT NULL,
                dt_validade TEXT,
                nm_tecnico TEXT NOT NULL,
                nm_solicitante TEXT NOT NULL,
                vlr_temperatura_ambiente REAL DEFAULT 20.0,
                st_certificado TEXT NOT NULL DEFAULT 'EMITIDO' CHECK (st_certificado IN ('PENDENTE', 'EMITIDO', 'BLOQUEADO')),
                ds_observacoes TEXT
            );
        """;

        String sqlResultado = """
            CREATE TABLE IF NOT EXISTS tb_resultado_medicao (
                id_resultado INTEGER PRIMARY KEY AUTOINCREMENT,
                id_certificado INTEGER NOT NULL,
                id_item INTEGER NOT NULL,
                nm_parametro TEXT NOT NULL,
                vlr_nominal REAL NOT NULL,
                tol_superior REAL NOT NULL,
                tol_inferior REAL NOT NULL,
                vlr_medida_1 REAL NOT NULL,
                vlr_medida_2 REAL,
                vlr_media REAL NOT NULL,
                vlr_desvio_padrao REAL NOT NULL DEFAULT 0.0,
                vlr_erro REAL NOT NULL,
                vlr_incerteza_exp REAL NOT NULL DEFAULT 0.002,
                vlr_fator_k REAL NOT NULL DEFAULT 2.0,
                str_status_avaliacao TEXT NOT NULL CHECK (str_status_avaliacao IN ('APROVADO', 'REPROVADO')),
                hash_duplicidade TEXT NOT NULL UNIQUE,
                FOREIGN KEY (id_certificado) REFERENCES tb_certificado_calibracao (id_certificado) ON DELETE CASCADE ON UPDATE CASCADE,
                FOREIGN KEY (id_item) REFERENCES tb_item_calibrado (id_item) ON DELETE RESTRICT ON UPDATE CASCADE
            );
        """;

        String sqlQuarentena = """
            CREATE TABLE IF NOT EXISTS tb_quarentena_importacao (
                id_quarentena INTEGER PRIMARY KEY AUTOINCREMENT,
                nr_os TEXT,
                cd_instrumento TEXT,
                nm_parametro TEXT,
                motivo_rejeicao TEXT NOT NULL,
                dado_bruto TEXT,
                dt_registro TEXT NOT NULL DEFAULT (datetime('now', 'localtime'))
            );
        """;

        try (Connection conn = conectar(); Statement stmt = conn.createStatement()) {
            stmt.execute(sqlItem);
            stmt.execute(sqlCertificado);
            stmt.execute(sqlResultado);
            stmt.execute(sqlQuarentena);
        }
    }

    public int salvarOuBuscarItem(ItemCalibrado item) throws SQLException {
        String selectSql = "SELECT id_item FROM tb_item_calibrado WHERE cd_instrumento = ?";
        try (Connection conn = conectar(); PreparedStatement ps = conn.prepareStatement(selectSql)) {
            ps.setString(1, item.getCdInstrumento());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int id = rs.getInt("id_item");
                    item.setIdItem(id);
                    return id;
                }
            }
        }

        String insertSql = """
            INSERT INTO tb_item_calibrado (cd_instrumento, nm_denominacao, nm_fabricante, vlr_nominal_geral, ds_localizacao)
            VALUES (?, ?, ?, ?, ?)
        """;
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, item.getCdInstrumento());
            ps.setString(2, item.getNmDenominacao());
            ps.setString(3, item.getNmFabricante());
            ps.setDouble(4, item.getVlrNominalGeral());
            ps.setString(5, item.getDsLocalizacao());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    item.setIdItem(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public int salvarOuBuscarCertificado(CertificadoCalibracao cert) throws SQLException {
        String selectSql = "SELECT id_certificado FROM tb_certificado_calibracao WHERE nr_certificado = ?";
        try (Connection conn = conectar(); PreparedStatement ps = conn.prepareStatement(selectSql)) {
            ps.setString(1, cert.getNrCertificado());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int id = rs.getInt("id_certificado");
                    cert.setIdCertificado(id);
                    return id;
                }
            }
        }

        String insertSql = """
            INSERT INTO tb_certificado_calibracao (
                nr_certificado, nr_os, dt_calibracao, dt_validade,
                nm_tecnico, nm_solicitante, vlr_temperatura_ambiente, st_certificado, ds_observacoes
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (Connection conn = conectar();
             PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cert.getNrCertificado());
            ps.setString(2, cert.getNrOs());
            ps.setString(3, cert.getDtCalibracao());
            ps.setString(4, cert.getDtValidade());
            ps.setString(5, cert.getNmTecnico());
            ps.setString(6, cert.getNmSolicitante());
            ps.setDouble(7, cert.getVlrTemperaturaAmbiente());
            ps.setString(8, cert.getStCertificado());
            ps.setString(9, cert.getDsObservacoes());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    cert.setIdCertificado(id);
                    return id;
                }
            }
        }
        return -1;
    }

    /**
     * Insere medição ignorando duplicatas exatas pelo hash composto.
     * Retorna true se inserida, false se ignorada por duplicidade.
     */
    public boolean inserirResultadoSemDuplicar(ResultadoMedicao res) throws SQLException {
        String sql = """
            INSERT OR IGNORE INTO tb_resultado_medicao (
                id_certificado, id_item, nm_parametro, vlr_nominal,
                tol_superior, tol_inferior, vlr_medida_1, vlr_medida_2,
                vlr_media, vlr_desvio_padrao, vlr_erro, vlr_incerteza_exp,
                vlr_fator_k, str_status_avaliacao, hash_duplicidade
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (Connection conn = conectar(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, res.getIdCertificado());
            ps.setInt(2, res.getIdItem());
            ps.setString(3, res.getNmParametro());
            ps.setDouble(4, res.getVlrNominal());
            ps.setDouble(5, res.getTolSuperior());
            ps.setDouble(6, res.getTolInferior());
            ps.setDouble(7, res.getVlrMedida1());
            if (res.getVlrMedida2() != null) {
                ps.setDouble(8, res.getVlrMedida2());
            } else {
                ps.setNull(8, java.sql.Types.REAL);
            }
            ps.setDouble(9, res.getVlrMedia());
            ps.setDouble(10, res.getVlrDesvioPadrao());
            ps.setDouble(11, res.getVlrErro());
            ps.setDouble(12, res.getVlrIncertezaExp());
            ps.setDouble(13, res.getVlrFatorK());
            ps.setString(14, res.getStrStatusAvaliacao());
            ps.setString(15, res.getHashDuplicidade());

            return ps.executeUpdate() > 0;
        }
    }

    public void registrarQuarentena(String nrOs, String cdInstrumento, String nmParametro,
                                   String motivo, String dadoBruto) throws SQLException {
        String sql = """
            INSERT INTO tb_quarentena_importacao (nr_os, cd_instrumento, nm_parametro, motivo_rejeicao, dado_bruto)
            VALUES (?, ?, ?, ?, ?)
        """;
        try (Connection conn = conectar(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, SaneamentoMetrologico.limparTexto(nrOs, "N/A"));
            ps.setString(2, SaneamentoMetrologico.limparTexto(cdInstrumento, "N/A"));
            ps.setString(3, SaneamentoMetrologico.limparTexto(nmParametro, "N/A"));
            ps.setString(4, SaneamentoMetrologico.limparTexto(motivo, "Falha de validação"));
            ps.setString(5, dadoBruto);
            ps.executeUpdate();
        }
    }

    public List<String> consultarCertificadosJoin(String filtroCertificadoOuOs) throws SQLException {
        List<String> saida = new ArrayList<>();
        String baseSql = """
            SELECT
                c.nr_certificado,
                c.nr_os,
                c.dt_calibracao,
                c.nm_tecnico,
                c.nm_solicitante,
                i.cd_instrumento,
                i.nm_denominacao,
                r.nm_parametro,
                r.vlr_nominal,
                r.tol_inferior,
                r.tol_superior,
                r.vlr_media,
                r.vlr_erro,
                r.vlr_incerteza_exp,
                r.str_status_avaliacao
            FROM tb_resultado_medicao r
            INNER JOIN tb_certificado_calibracao c ON r.id_certificado = c.id_certificado
            INNER JOIN tb_item_calibrado i ON r.id_item = i.id_item
        """;

        boolean temFiltro = filtroCertificadoOuOs != null && !filtroCertificadoOuOs.isBlank();
        String sql = temFiltro
                ? baseSql + " WHERE c.nr_certificado LIKE ? OR c.nr_os LIKE ? OR i.cd_instrumento LIKE ? ORDER BY r.id_resultado ASC"
                : baseSql + " ORDER BY r.id_resultado ASC";

        try (Connection conn = conectar(); PreparedStatement ps = conn.prepareStatement(sql)) {
            if (temFiltro) {
                String p = "%" + filtroCertificadoOuOs.trim() + "%";
                ps.setString(1, p);
                ps.setString(2, p);
                ps.setString(3, p);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    saida.add(String.format(
                            "Certificado: %s | OS: %s | Data: %s | TAG: %s (%s)%n" +
                            "  Solicitante: %s | Técnico: %s%n" +
                            "  Parâmetro: %-22s | Nominal: %.4f | Média: %.5f | Erro: %+.5f | U: ±%.5f | [%s]",
                            rs.getString("nr_certificado"),
                            rs.getString("nr_os"),
                            rs.getString("dt_calibracao"),
                            rs.getString("cd_instrumento"),
                            rs.getString("nm_denominacao"),
                            rs.getString("nm_solicitante"),
                            rs.getString("nm_tecnico"),
                            rs.getString("nm_parametro"),
                            rs.getDouble("vlr_nominal"),
                            rs.getDouble("vlr_media"),
                            rs.getDouble("vlr_erro"),
                            rs.getDouble("vlr_incerteza_exp"),
                            rs.getString("str_status_avaliacao")
                    ));
                }
            }
        }
        return saida;
    }
}