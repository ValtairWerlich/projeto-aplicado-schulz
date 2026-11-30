import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

    class GeradorCertificadoSchulz extends JFrame {

    private static final String DB_PATH = "calibracao_schulz_mvp.db";
    private final BancoDadosDAO dao;

    private JTextField txtArquivoEntrada;
    private JTextField txtNrCertificado;
    private JTextField txtNrOs;
    private JTextField txtDataCalibracao;
    private JTextField txtValidadeDias;
    private JTextField txtTagInstrumento;
    private JTextField txtDenominacao;
    private JTextField txtFabricante;
    private JTextField txtSolicitante;
    private JComboBox<String> cmbSignatario;
    private JTextField txtFiltroConsulta;

    private DefaultTableModel modeloTabela;
    private JLabel lblStatusGeral;
    private JTextArea txtLogOperacao;

    public GeradorCertificadoSchulz() {
        this.dao = new BancoDadosDAO(DB_PATH);
        try {
            this.dao.inicializarTabelas();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(
                    null,
                    "Erro critico ao inicializar o banco SQLite: " + e.getMessage(),
                    "Erro de Banco de Dados",
                    JOptionPane.ERROR_MESSAGE
            );
        }
        configurarJanela();
        carregarResultadosDoBanco("");
    }

    private void configurarJanela() {
        setTitle("Schulz S.A. - Sistema de Calibracao e Emissao de Certificados (MVP)");
        setSize(1080, 720);
        setMinimumSize(new Dimension(960, 640));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel painelPrincipal = new JPanel(new BorderLayout(10, 10));
        painelPrincipal.setBorder(new EmptyBorder(12, 12, 12, 12));
        painelPrincipal.setBackground(new Color(245, 247, 250));

        painelPrincipal.add(criarCabecalho(), BorderLayout.NORTH);

        JPanel painelCentro = new JPanel(new BorderLayout(10, 10));
        painelCentro.setOpaque(false);
        painelCentro.add(criarPainelIngestao(), BorderLayout.NORTH);
        painelCentro.add(criarPainelResultados(), BorderLayout.CENTER);

        painelPrincipal.add(painelCentro, BorderLayout.CENTER);
        painelPrincipal.add(criarPainelInferior(), BorderLayout.SOUTH);

        setContentPane(painelPrincipal);
    }

    private JPanel criarCabecalho() {
        JPanel painelTopo = new JPanel(new BorderLayout());
        painelTopo.setBackground(new Color(22, 48, 82));
        painelTopo.setBorder(new EmptyBorder(10, 14, 10, 14));

        JLabel lblTitulo = new JLabel("SCHULZ S.A. | LABORATORIO DE METROLOGIA - EMISSOR DE CERTIFICADOS");
        lblTitulo.setForeground(Color.WHITE);
        lblTitulo.setFont(new Font("Segoe UI", Font.BOLD, 15));

        JLabel lblSubtitulo = new JLabel("Ingestao ETL Higienizada | Persistencia SQLite | Validacao ISO 9001 / IATF 16949");
        lblSubtitulo.setForeground(new Color(200, 215, 235));
        lblSubtitulo.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        painelTopo.add(lblTitulo, BorderLayout.NORTH);
        painelTopo.add(lblSubtitulo, BorderLayout.SOUTH);
        return painelTopo;
    }

    private JPanel criarPainelIngestao() {
        JPanel painel = new JPanel(new GridBagLayout());
        painel.setBackground(Color.WHITE);
        painel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("1. Ingestao e Saneamento de Planilha / Log Calypso (CSV / TXT)"),
                new EmptyBorder(6, 8, 8, 8)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 5, 4, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        txtArquivoEntrada = new JTextField();
        txtArquivoEntrada.setEditable(false);
        JButton btnSelecionar = new JButton("Selecionar Planilha...");
        JButton btnGerarExemplo = new JButton("Gerar Planilha Teste");

        txtNrCertificado = new JTextField("00091/2026");
        txtNrOs = new JTextField("OS-2026-091");
        txtDataCalibracao = new JTextField(LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        txtValidadeDias = new JTextField("365");

        txtTagInstrumento = new JTextField("703.1208");
        txtDenominacao = new JTextField("Dispositivo de controle");
        txtFabricante = new JTextField("Nao consta");
        txtSolicitante = new JTextField("Usinagem I");

        cmbSignatario = new JComboBox<>(new String[]{
                "Jose Alcides Rosa Junior",
                "Joao Carlos Gomes de Oliveira",
                "Carlos Eduardo Silva"
        });

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        painel.add(new JLabel("Arquivo Bruto:"), gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 4;
        gbc.weightx = 1.0;
        painel.add(txtArquivoEntrada, gbc);

        gbc.gridx = 5;
        gbc.gridwidth = 1;
        gbc.weightx = 0;
        painel.add(btnSelecionar, gbc);

        gbc.gridx = 6;
        painel.add(btnGerarExemplo, gbc);

        gbc.gridy = 1;
        gbc.gridwidth = 1;
        gbc.gridx = 0;
        painel.add(new JLabel("Certificado N:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.25;
        painel.add(txtNrCertificado, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        painel.add(new JLabel("Ordem Servico (OS):"), gbc);

        gbc.gridx = 3;
        gbc.weightx = 0.25;
        painel.add(txtNrOs, gbc);

        gbc.gridx = 4;
        gbc.weightx = 0;
        painel.add(new JLabel("Data Ensaio:"), gbc);

        gbc.gridx = 5;
        gbc.weightx = 0.25;
        painel.add(txtDataCalibracao, gbc);

        gbc.gridx = 6;
        gbc.weightx = 0.25;
        JPanel pVal = new JPanel(new BorderLayout(4, 0));
        pVal.setOpaque(false);
        pVal.add(new JLabel("Validade (dias):"), BorderLayout.WEST);
        pVal.add(txtValidadeDias, BorderLayout.CENTER);
        painel.add(pVal, gbc);

        gbc.gridy = 2;
        gbc.gridx = 0;
        gbc.weightx = 0;
        painel.add(new JLabel("TAG / Codigo:"), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.25;
        painel.add(txtTagInstrumento, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        painel.add(new JLabel("Denominacao:"), gbc);

        gbc.gridx = 3;
        gbc.weightx = 0.25;
        painel.add(txtDenominacao, gbc);

        gbc.gridx = 4;
        gbc.weightx = 0;
        painel.add(new JLabel("Solicitante:"), gbc);

        gbc.gridx = 5;
        gbc.weightx = 0.25;
        painel.add(txtSolicitante, gbc);

        gbc.gridx = 6;
        gbc.weightx = 0.25;
        painel.add(cmbSignatario, gbc);

        JPanel painelBotoes = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        painelBotoes.setOpaque(false);

        JButton btnProcessar = new JButton("Importar, Sanear e Salvar no SQLite");
        btnProcessar.setBackground(new Color(22, 92, 168));
        btnProcessar.setForeground(Color.WHITE);
        btnProcessar.setFont(new Font("Segoe UI", Font.BOLD, 12));

        JButton btnEmitir = new JButton("Emitir Certificado Oficial (.TXT / .HTML)");
        btnEmitir.setBackground(new Color(24, 125, 72));
        btnEmitir.setForeground(Color.WHITE);
        btnEmitir.setFont(new Font("Segoe UI", Font.BOLD, 12));

        painelBotoes.add(btnProcessar);
        painelBotoes.add(btnEmitir);

        gbc.gridy = 3;
        gbc.gridx = 0;
        gbc.gridwidth = 7;
        painel.add(painelBotoes, gbc);

        btnSelecionar.addActionListener(e -> selecionarArquivo());
        btnGerarExemplo.addActionListener(e -> gerarArquivoExemploSchulz());
        btnProcessar.addActionListener(e -> executarPipelineETL());
        btnEmitir.addActionListener(e -> emitirCertificadoConsolidado());

        return painel;
    }

    private JPanel criarPainelResultados() {
        JPanel painel = new JPanel(new BorderLayout(6, 6));
        painel.setBackground(Color.WHITE);
        painel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("2. Resultados Consolidados no Banco SQLite (Consulta Relacional JOIN)"),
                new EmptyBorder(6, 8, 8, 8)
        ));

        JPanel barraBusca = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        barraBusca.setOpaque(false);
        txtFiltroConsulta = new JTextField(24);
        JButton btnBuscar = new JButton("Filtrar (Certificado / OS / TAG)");
        JButton btnLimparFiltro = new JButton("Mostrar Todos");

        barraBusca.add(new JLabel("Filtro:"));
        barraBusca.add(txtFiltroConsulta);
        barraBusca.add(btnBuscar);
        barraBusca.add(btnLimparFiltro);

        String[] colunas = {
                "Certificado", "OS", "Data", "TAG", "Parametro",
                "Nominal", "Tol. -", "Tol. +", "Media Obtida", "Erro", "Incerteza (U)", "Status"
        };
        modeloTabela = new DefaultTableModel(colunas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable tabela = new JTable(modeloTabela);
        tabela.setRowHeight(24);
        tabela.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabela.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        btnBuscar.addActionListener(e -> carregarResultadosDoBanco(txtFiltroConsulta.getText()));
        btnLimparFiltro.addActionListener(e -> {
            txtFiltroConsulta.setText("");
            carregarResultadosDoBanco("");
        });

        painel.add(barraBusca, BorderLayout.NORTH);
        painel.add(new JScrollPane(tabela), BorderLayout.CENTER);
        return painel;
    }

    private JPanel criarPainelInferior() {
        JPanel painelInferior = new JPanel(new BorderLayout(6, 6));
        painelInferior.setOpaque(false);

        lblStatusGeral = new JLabel("STATUS DO CERTIFICADO: AGUARDANDO PROCESSAMENTO");
        lblStatusGeral.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblStatusGeral.setOpaque(true);
        lblStatusGeral.setBackground(new Color(230, 234, 240));
        lblStatusGeral.setForeground(new Color(40, 50, 65));
        lblStatusGeral.setBorder(new EmptyBorder(8, 12, 8, 12));

        txtLogOperacao = new JTextArea(5, 80);
        txtLogOperacao.setEditable(false);
        txtLogOperacao.setFont(new Font("Consolas", Font.PLAIN, 12));
        txtLogOperacao.setBackground(new Color(252, 253, 255));
        JScrollPane scrollLog = new JScrollPane(txtLogOperacao);
        scrollLog.setBorder(BorderFactory.createTitledBorder("Log de Execucao ETL & Auditoria"));

        painelInferior.add(lblStatusGeral, BorderLayout.NORTH);
        painelInferior.add(scrollLog, BorderLayout.CENTER);
        return painelInferior;
    }

    private void selecionarArquivo() {
        JFileChooser chooser = new JFileChooser(new File("."));
        chooser.setDialogTitle("Selecione a Planilha ou Log Calypso (CSV / TXT)");
        chooser.setFileFilter(new FileNameExtensionFilter("Arquivos de Dados (*.csv, *.txt)", "csv", "txt"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            txtArquivoEntrada.setText(chooser.getSelectedFile().getAbsolutePath());
            registrarLog("Arquivo selecionado: " + chooser.getSelectedFile().getName());
        }
    }

    private void gerarArquivoExemploSchulz() {
        File arquivo = new File("entrada_calypso_teste_schulz.csv");
        List<String> linhas = Arrays.asList(
                "Characteristic;Nominal;Upper Tol;Lower Tol;Actual;MEAS 2;Incerteza",
                "PLANICIDADE_REF;0,000;0,050;0,000;0,002;0,002;0.002,mm k=2.23",
                "ENTRE_CENTROS_REF;0,000;0,040;0,000;0,027;0,027;0.002,mm k=2.23",
                "62P_DIAMETRO_1;6,075;0,010;-0,010;6,079;6,079;0.002,mm k=2.23",
                ";;;;;;",
                "LINHA_FANTASMA;;;;NaN;;",
                "62P_POSICAO_1;0,000;0,100;0,000;0,430;0,430;0.002,mm k=2.23",
                "PLANICIDADE_REF;0,000;0,050;0,000;0,002;0,002;0.002,mm k=2.23",
                "106P_DIAMETRO_1;6,345;0,010;-0,010;6,346;6,346;0.002,mm k=2.23",
                "ANGULO_CORROMPIDO;90,000;0,500;-0,500;NaN;NaN;NaN"
        );
        try {
            Files.write(arquivo.toPath(), linhas, StandardCharsets.UTF_8);
            txtArquivoEntrada.setText(arquivo.getAbsolutePath());
            registrarLog("[TESTE] Planilha de exemplo gerada com sucesso: " + arquivo.getAbsolutePath());
            JOptionPane.showMessageDialog(
                    this,
                    "Arquivo de teste gerado com anomalias simuladas (NaN, linhas vazias e duplicadas):\n" + arquivo.getName(),
                    "Arquivo de Teste Pronto",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IOException e) {
            JOptionPane.showMessageDialog(
                    this,
                    "Erro ao gerar arquivo de teste: " + e.getMessage(),
                    "Erro de E/S",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private String resolverDataCalibracaoIso(String dataBruta) {
        try {
            return SaneamentoMetrologico.normalizarDataIso(dataBruta);
        } catch (IllegalArgumentException ex) {
            String novaData = JOptionPane.showInputDialog(
                    this,
                    "Data invalida detectada (" + dataBruta + ").\nInforme a data real do ensaio (DD/MM/AAAA):",
                    LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
            );
            if (novaData == null) {
                return null;
            }
            txtDataCalibracao.setText(novaData);
            try {
                return SaneamentoMetrologico.normalizarDataIso(novaData);
            } catch (IllegalArgumentException ex2) {
                JOptionPane.showMessageDialog(
                        this,
                        "Data ainda invalida: " + ex2.getMessage(),
                        "Bloqueio Temporal (RN-01)",
                        JOptionPane.ERROR_MESSAGE
                );
                return null;
            }
        }
    }

    private void executarPipelineETL() {
        String caminho = txtArquivoEntrada.getText().trim();
        if (caminho.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Selecione uma planilha de entrada ou clique em 'Gerar Planilha Teste'.",
                    "Arquivo Obrigatorio",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        long inicioMs = System.currentTimeMillis();
        String nrCert = SaneamentoMetrologico.limparTexto(txtNrCertificado.getText(), "");
        String nrOs = SaneamentoMetrologico.limparTexto(txtNrOs.getText(), "");
        String tag = SaneamentoMetrologico.limparTexto(txtTagInstrumento.getText(), "");
        String denom = SaneamentoMetrologico.limparTexto(txtDenominacao.getText(), "Dispositivo de Controle");
        String fab = SaneamentoMetrologico.limparTexto(txtFabricante.getText(), "Nao consta");
        String solicitante = SaneamentoMetrologico.limparTexto(txtSolicitante.getText(), "Metrologia");
        String tecnico = Objects.toString(cmbSignatario.getSelectedItem(), "Metrologista");

        String dataIso = resolverDataCalibracaoIso(txtDataCalibracao.getText());
        if (dataIso == null) {
            return;
        }

        int diasValidade = 365;
        try {
            diasValidade = Integer.parseInt(txtValidadeDias.getText().trim());
        } catch (NumberFormatException ignored) {
        }
        String dataValidadeIso = LocalDate.parse(dataIso).plusDays(diasValidade).toString();

        int inseridos = 0;
        int duplicadosIgnorados = 0;
        int descartadosOuQuarentena = 0;

        try {
            ItemCalibrado item = new ItemCalibrado(tag, denom, fab, 0.0, solicitante);
            int idItem = dao.salvarOuBuscarItem(item);

            CertificadoCalibracao cert = new CertificadoCalibracao(
                    nrCert, nrOs, dataIso, dataValidadeIso,
                    tecnico, solicitante, 20.0, "EMITIDO",
                    "Importado via MVP AV 04 em " + LocalDateTime.now()
            );
            int idCert = dao.salvarOuBuscarCertificado(cert);

            List<String> linhas = Files.readAllLines(Path.of(caminho), StandardCharsets.UTF_8);
            if (linhas.isEmpty()) {
                throw new IllegalArgumentException("O arquivo selecionado esta vazio.");
            }

            String cabecalho = linhas.get(0);
            String delimitador = cabecalho.contains(";") ? ";" : ",";
            Map<String, Integer> mapaColunas = mapearCabecalho(cabecalho.split(delimitador, -1));

            int idxParam = encontrarIndice(mapaColunas, "parametro", "parâmetro", "characteristic", "cota");
            int idxNom = encontrarIndice(mapaColunas, "nominal", "vlr_nominal", "valor nominal");
            int idxTolSup = encontrarIndice(mapaColunas, "upper tol", "tol+", "tol. +", "tol_superior", "sup");
            int idxTolInf = encontrarIndice(mapaColunas, "lower tol", "tol-", "tol. -", "tol_inferior", "inf");
            int idxMed1 = encontrarIndice(mapaColunas, "actual", "meas 1", "medida 1", "vlr_medida_1", "obtido");
            int idxMed2 = encontrarIndice(mapaColunas, "meas 2", "medida 2", "vlr_medida_2");
            int idxInc = encontrarIndice(mapaColunas, "incerteza", "u", "vlr_incerteza_exp");

            if (idxParam < 0 || idxNom < 0 || idxMed1 < 0) {
                throw new IllegalArgumentException(
                        "Cabecalho incompativel. Colunas obrigatorias nao localizadas (Parametro, Nominal, Medida 1/Actual)."
                );
            }

            for (int i = 1; i < linhas.size(); i++) {
                String linhaBruta = linhas.get(i);
                if (linhaBruta == null || linhaBruta.trim().isEmpty()) {
                    descartadosOuQuarentena++;
                    continue;
                }

                String[] cols = linhaBruta.split(delimitador, -1);
                String rawParam = obterCelula(cols, idxParam);
                String rawMed1 = obterCelula(cols, idxMed1);

                if (SaneamentoMetrologico.isNuloOuNaN(rawParam) || SaneamentoMetrologico.isNuloOuNaN(rawMed1)) {
                    descartadosOuQuarentena++;
                    if (!SaneamentoMetrologico.isNuloOuNaN(rawParam)) {
                        dao.registrarQuarentena(nrOs, tag, rawParam,
                                "Medida 1 ausente ou NaN (Regra 1 / RN-02)", linhaBruta);
                    }
                    continue;
                }

                Double nominal = SaneamentoMetrologico.parseNumeroSeguro(obterCelula(cols, idxNom));
                Double med1 = SaneamentoMetrologico.parseNumeroSeguro(rawMed1);
                Double tolSup = (idxTolSup >= 0) ? SaneamentoMetrologico.parseNumeroSeguro(obterCelula(cols, idxTolSup)) : 0.050;
                Double tolInf = (idxTolInf >= 0) ? SaneamentoMetrologico.parseNumeroSeguro(obterCelula(cols, idxTolInf)) : -0.050;
                Double med2 = (idxMed2 >= 0) ? SaneamentoMetrologico.parseNumeroSeguro(obterCelula(cols, idxMed2)) : null;

                String rawInc = (idxInc >= 0) ? obterCelula(cols, idxInc) : "0.002";
                if (rawInc != null && rawInc.trim().equalsIgnoreCase("nan")) {
                    descartadosOuQuarentena++;
                    dao.registrarQuarentena(nrOs, tag, rawParam,
                            "Erro Critico: Incerteza Indeterminada (NaN) - RN-02", linhaBruta);
                    continue;
                }

                Double incerteza = SaneamentoMetrologico.parseNumeroSeguro(rawInc);
                if (incerteza == null) {
                    incerteza = 0.002;
                }

                if (nominal == null || med1 == null || tolSup == null || tolInf == null) {
                    descartadosOuQuarentena++;
                    dao.registrarQuarentena(nrOs, tag, rawParam,
                            "Falha na conversao numerica de nominal/tolerancia/medida", linhaBruta);
                    continue;
                }

                ResultadoMedicao resultado = new ResultadoMedicao(
                        idCert, idItem, nrOs, tag, rawParam,
                        nominal, tolSup, tolInf, med1, med2, incerteza, 2.23
                );

                if (dao.inserirResultadoSemDuplicar(resultado)) {
                    inseridos++;
                } else {
                    duplicadosIgnorados++;
                }
            }

            long duracaoMs = System.currentTimeMillis() - inicioMs;
            carregarResultadosDoBanco(nrCert);

            registrarLog(String.format(
                    "[ETL CONCLUIDO em %d ms] Inseridos: %d | Duplicatas bloqueadas (MD5): %d | Linhas descartadas/quarentena: %d",
                    duracaoMs, inseridos, duplicadosIgnorados, descartadosOuQuarentena
            ));
        } catch (Exception ex) {
            registrarLog("[ERRO ETL] " + ex.getMessage());
            JOptionPane.showMessageDialog(
                    this,
                    "Falha no processamento ETL:\n" + ex.getMessage(),
                    "Erro de Ingestao",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void carregarResultadosDoBanco(String filtro) {
        modeloTabela.setRowCount(0);
        String sql = """
            SELECT
                c.nr_certificado,
                c.nr_os,
                c.dt_calibracao,
                i.cd_instrumento,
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

        boolean temFiltro = filtro != null && !filtro.isBlank();
        if (temFiltro) {
            sql += " WHERE c.nr_certificado LIKE ? OR c.nr_os LIKE ? OR i.cd_instrumento LIKE ?";
        }
        sql += " ORDER BY r.id_resultado ASC";

        int total = 0;
        int reprovados = 0;

        try (Connection conn = dao.conectar(); PreparedStatement ps = conn.prepareStatement(sql)) {
            if (temFiltro) {
                String p = "%" + filtro.trim() + "%";
                ps.setString(1, p);
                ps.setString(2, p);
                ps.setString(3, p);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String status = rs.getString("str_status_avaliacao");
                    total++;
                    if ("REPROVADO".equalsIgnoreCase(status)) {
                        reprovados++;
                    }
                    modeloTabela.addRow(new Object[]{
                            rs.getString("nr_certificado"),
                            rs.getString("nr_os"),
                            rs.getString("dt_calibracao"),
                            rs.getString("cd_instrumento"),
                            rs.getString("nm_parametro"),
                            String.format(Locale.US, "%.3f", rs.getDouble("vlr_nominal")),
                            String.format(Locale.US, "%.3f", rs.getDouble("tol_inferior")),
                            String.format(Locale.US, "%.3f", rs.getDouble("tol_superior")),
                            String.format(Locale.US, "%.3f", rs.getDouble("vlr_media")),
                            String.format(Locale.US, "%+.4f", rs.getDouble("vlr_erro")),
                            String.format(Locale.US, "+/-%.3f", rs.getDouble("vlr_incerteza_exp")),
                            status
                    });
                }
            }
            atualizarBannerStatus(total, reprovados);
        } catch (SQLException e) {
            registrarLog("[ERRO CONSULTA] " + e.getMessage());
        }
    }

    private void atualizarBannerStatus(int total, int reprovados) {
        if (total == 0) {
            lblStatusGeral.setText("STATUS DO CERTIFICADO: NENHUM REGISTRO ENCONTRADO");
            lblStatusGeral.setBackground(new Color(230, 234, 240));
            lblStatusGeral.setForeground(new Color(40, 50, 65));
        } else if (reprovados > 0) {
            lblStatusGeral.setText(String.format(
                    "RESULTADO CONSOLIDADO: REPROVADO (%d de %d parametros fora da tolerancia)", reprovados, total));
            lblStatusGeral.setBackground(new Color(253, 232, 232));
            lblStatusGeral.setForeground(new Color(165, 29, 42));
        } else {
            lblStatusGeral.setText(String.format(
                    "RESULTADO CONSOLIDADO: APROVADO (%d parametros dentro das tolerancias especificadas)", total));
            lblStatusGeral.setBackground(new Color(224, 247, 233));
            lblStatusGeral.setForeground(new Color(18, 110, 58));
        }
    }

    private void emitirCertificadoConsolidado() {
        String nrCert = SaneamentoMetrologico.limparTexto(txtNrCertificado.getText(), "");
        if (nrCert.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Informe o numero do certificado para emissao.",
                    "Campo Obrigatorio",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        String sql = """
            SELECT
                c.nr_certificado, c.nr_os, c.dt_calibracao, c.dt_validade,
                c.nm_tecnico, c.nm_solicitante, c.vlr_temperatura_ambiente,
                i.cd_instrumento, i.nm_denominacao, i.nm_fabricante,
                r.nm_parametro, r.vlr_nominal, r.tol_inferior, r.tol_superior,
                r.vlr_media, r.vlr_erro, r.vlr_incerteza_exp, r.str_status_avaliacao
            FROM tb_resultado_medicao r
            INNER JOIN tb_certificado_calibracao c ON r.id_certificado = c.id_certificado
            INNER JOIN tb_item_calibrado i ON r.id_item = i.id_item
            WHERE c.nr_certificado = ?
            ORDER BY r.id_resultado ASC
        """;

        try (Connection conn = dao.conectar(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nrCert);
            try (ResultSet rs = ps.executeQuery()) {
                List<String> linhasTabelaTxt = new ArrayList<>();
                List<String> linhasTabelaHtml = new ArrayList<>();

                String os = "", dtCal = "", dtVal = "", tec = "", sol = "", tag = "", denom = "", fab = "";
                double temp = 20.0;
                int total = 0;
                int reprovados = 0;

                while (rs.next()) {
                    if (total == 0) {
                        os = rs.getString("nr_os");
                        dtCal = rs.getString("dt_calibracao");
                        dtVal = Objects.toString(rs.getString("dt_validade"), "N/A");
                        tec = rs.getString("nm_tecnico");
                        sol = rs.getString("nm_solicitante");
                        temp = rs.getDouble("vlr_temperatura_ambiente");
                        tag = rs.getString("cd_instrumento");
                        denom = rs.getString("nm_denominacao");
                        fab = rs.getString("nm_fabricante");
                    }
                    total++;
                    String status = rs.getString("str_status_avaliacao");
                    if ("REPROVADO".equalsIgnoreCase(status)) {
                        reprovados++;
                    }

                    String param = rs.getString("nm_parametro");
                    double nom = rs.getDouble("vlr_nominal");
                    double tInf = rs.getDouble("tol_inferior");
                    double tSup = rs.getDouble("tol_superior");
                    double med = rs.getDouble("vlr_media");
                    double erro = rs.getDouble("vlr_erro");
                    double inc = rs.getDouble("vlr_incerteza_exp");

                    linhasTabelaTxt.add(String.format(
                            Locale.US,
                            "%-22s | %8.3f | %+7.3f | %+7.3f | %8.3f | %+8.4f | +/-%.3f | %s",
                            param, nom, tSup, tInf, med, erro, inc, status
                    ));

                    String corStatus = "REPROVADO".equalsIgnoreCase(status) ? "#b91c1c" : "#15803d";
                    linhasTabelaHtml.add(String.format(
                            Locale.US,
                            "<tr><td>%s</td><td>%.3f</td><td>%+.3f</td><td>%+.3f</td><td>%.3f</td><td>%+.4f</td><td>+/-%.3f</td>" +
                                    "<td style='font-weight:bold;color:%s;'>%s</td></tr>",
                            param, nom, tSup, tInf, med, erro, inc, corStatus, status
                    ));
                }

                if (total == 0) {
                    JOptionPane.showMessageDialog(
                            this,
                            "Nenhuma medicao encontrada no SQLite para o certificado " + nrCert + ".",
                            "Certificado Sem Dados",
                            JOptionPane.WARNING_MESSAGE
                    );
                    return;
                }

                String statusFinal = (reprovados > 0)
                        ? "REPROVADO (" + reprovados + " cota(s) fora da tolerancia)"
                        : "APROVADO (Conforme especificacoes metrologicas)";

                String nomeBase = "Certificado_" + nrCert.replace("/", "-");
                File arqTxt = new File(nomeBase + ".txt");
                File arqHtml = new File(nomeBase + ".html");

                salvarCertificadoTxt(arqTxt, nrCert, sol, os, denom, tag, fab, dtCal, dtVal, temp, linhasTabelaTxt, statusFinal, tec);
                salvarCertificadoHtml(arqHtml, nrCert, sol, os, dtCal, dtVal, denom, tag, fab, linhasTabelaHtml, statusFinal, tec);

                registrarLog("[EMITIDO] Certificado gerado: " + arqTxt.getName() + " e " + arqHtml.getName() + " -> " + statusFinal);
                JOptionPane.showMessageDialog(
                        this,
                        "Certificado emitido com sucesso!\n\nArquivos gerados:\n- " + arqTxt.getAbsolutePath() +
                                "\n- " + arqHtml.getAbsolutePath() + "\n\nParecer: " + statusFinal,
                        "Emissao Concluida",
                        JOptionPane.INFORMATION_MESSAGE
                );
            }
        } catch (Exception e) {
            registrarLog("[ERRO EMISSAO] " + e.getMessage());
            JOptionPane.showMessageDialog(
                    this,
                    "Erro ao emitir certificado:\n" + e.getMessage(),
                    "Erro",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void salvarCertificadoTxt(File arqTxt, String nrCert, String sol, String os, String denom,
                                      String tag, String fab, String dtCal, String dtVal, double temp,
                                      List<String> linhasTabelaTxt, String statusFinal, String tec) throws IOException {
        StringBuilder sbTxt = new StringBuilder();
        sbTxt.append("=========================================================================================\n");
        sbTxt.append("SCHULZ S.A. - LABORATORIO DE METROLOGIA | CERTIFICADO DE CALIBRACAO N ").append(nrCert).append("\n");
        sbTxt.append("=========================================================================================\n");
        sbTxt.append("Solicitante: ").append(sol).append(" | Ordem de Servico (OS): ").append(os).append("\n");
        sbTxt.append("Instrumento: ").append(denom).append(" | Codigo/TAG: ").append(tag).append(" | Fabricante: ").append(fab).append("\n");
        sbTxt.append("Data Calibracao: ").append(dtCal).append(" | Validade: ").append(dtVal)
                .append(" | Temp. Ref.: ").append(temp).append(" C\n");
        sbTxt.append("Padrao Utilizado: MMC Carl Zeiss 500.011 | Procedimento: ITL-0026 (Rev. 2) | EA-4/02\n");
        sbTxt.append("-----------------------------------------------------------------------------------------\n");
        sbTxt.append("Parametro Avaliado     |  Nominal |  Tol. + |  Tol. - |   Obtido |     Erro |   U (mm) | Status\n");
        sbTxt.append("-----------------------------------------------------------------------------------------\n");
        for (String l : linhasTabelaTxt) {
            sbTxt.append(l).append("\n");
        }
        sbTxt.append("-----------------------------------------------------------------------------------------\n");
        sbTxt.append("PARECER TECNICO FINAL: ").append(statusFinal).append("\n");
        sbTxt.append("Signatario Autorizado: ").append(tec).append("\n");
        sbTxt.append("Emitido eletronicamente em: ").append(LocalDateTime.now()).append("\n");
        sbTxt.append("=========================================================================================\n");
        Files.writeString(arqTxt.toPath(), sbTxt.toString(), StandardCharsets.UTF_8);
    }

    private void salvarCertificadoHtml(File arqHtml, String nrCert, String sol, String os, String dtCal,
                                       String dtVal, String denom, String tag, String fab,
                                       List<String> linhasTabelaHtml, String statusFinal, String tec) throws IOException {
        String html = """
            <!DOCTYPE html>
            <html lang="pt-BR">
            <head><meta charset="UTF-8"><title>Certificado %s</title>
            <style>
                body { font-family: Arial, sans-serif; margin: 28px; color: #1f2937; }
                .header { border-bottom: 3px solid #163052; padding-bottom: 10px; margin-bottom: 16px; }
                h1 { margin: 0; color: #163052; font-size: 20px; }
                .box { background: #f8fafc; border: 1px solid #cbd5e1; padding: 10px 14px; margin-bottom: 14px; font-size: 13px; }
                table { width: 100%%; border-collapse: collapse; font-size: 12px; margin-top: 8px; }
                th, td { border: 1px solid #cbd5e1; padding: 6px 8px; text-align: center; }
                th { background: #163052; color: #fff; }
                td:first-child { text-align: left; font-weight: bold; }
                .parecer { margin-top: 16px; padding: 12px; font-weight: bold; border: 1px solid #94a3b8; background: #f1f5f9; }
            </style></head>
            <body>
                <div class="header">
                    <h1>SCHULZ S.A. - CERTIFICADO DE CALIBRACAO N %s</h1>
                    <div>Laboratorio de Metrologia | Joinville/SC | Conformidade ISO 9001 / IATF 16949</div>
                </div>
                <div class="box">
                    <strong>Solicitante:</strong> %s &nbsp;|&nbsp; <strong>OS:</strong> %s &nbsp;|&nbsp;
                    <strong>Data Calibracao:</strong> %s &nbsp;|&nbsp; <strong>Validade:</strong> %s<br>
                    <strong>Instrumento:</strong> %s &nbsp;|&nbsp; <strong>TAG:</strong> %s &nbsp;|&nbsp; <strong>Fabricante:</strong> %s<br>
                    <strong>Padrao:</strong> MMC Carl Zeiss 500.011 &nbsp;|&nbsp; <strong>Procedimento:</strong> ITL-0026 (Rev. 2)
                </div>
                <table>
                    <thead>
                        <tr><th>Parametro</th><th>Nominal</th><th>Tol. +</th><th>Tol. -</th><th>Obtido</th><th>Erro</th><th>Incerteza (U)</th><th>Avaliacao</th></tr>
                    </thead>
                    <tbody>%s</tbody>
                </table>
                <div class="parecer">PARECER FINAL: %s<br>Signatario Autorizado: %s</div>
            </body></html>
            """.formatted(
                nrCert, nrCert, sol, os, dtCal, dtVal, denom, tag, fab,
                String.join("\n", linhasTabelaHtml), statusFinal, tec
        );
        Files.writeString(arqHtml.toPath(), html, StandardCharsets.UTF_8);
    }

    private Map<String, Integer> mapearCabecalho(String[] colunas) {
        Map<String, Integer> mapa = new HashMap<>();
        for (int i = 0; i < colunas.length; i++) {
            String chave = colunas[i].trim().toLowerCase(Locale.ROOT);
            mapa.put(chave, i);
        }
        return mapa;
    }

    private int encontrarIndice(Map<String, Integer> mapa, String... candidatos) {
        for (String cand : candidatos) {
            if (mapa.containsKey(cand)) {
                return mapa.get(cand);
            }
        }
        return -1;
    }

    private String obterCelula(String[] colunas, int indice) {
        if (indice < 0 || indice >= colunas.length) {
            return "";
        }
        return colunas[indice];
    }

    private void registrarLog(String mensagem) {
        String hora = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        txtLogOperacao.append("[" + hora + "] " + mensagem + "\n");
        txtLogOperacao.setCaretPosition(txtLogOperacao.getDocument().getLength());
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        SwingUtilities.invokeLater(() -> new GeradorCertificadoSchulz().setVisible(true));
    }
}