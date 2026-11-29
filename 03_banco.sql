-- ====================================================================
-- SCRIPT DDL DE CRIAÇÃO DAS TABELAS - SCHULZ S.A. METROLOGIA (AV 04)
-- BANCO DE DADOS: SQLite
-- ====================================================================

PRAGMA foreign_keys = ON;

-- 1. TABELA: tb_item_calibrado (Instrumentos e Dispositivos)
CREATE TABLE IF NOT EXISTS tb_item_calibrado (
    id_item INTEGER PRIMARY KEY AUTOINCREMENT,
    cd_instrumento TEXT NOT NULL UNIQUE,
    nm_denominacao TEXT NOT NULL,
    nm_fabricante TEXT NOT NULL DEFAULT 'Não consta',
    vlr_nominal_geral REAL NOT NULL DEFAULT 0.0,
    ds_localizacao TEXT DEFAULT 'Metrologia'
);

-- 2. TABELA: tb_certificado_calibracao (Cabeçalho e Rastreabilidade)
CREATE TABLE IF NOT EXISTS tb_certificado_calibracao (
    id_certificado INTEGER PRIMARY KEY AUTOINCREMENT,
    nr_certificado TEXT NOT NULL UNIQUE,
    nr_os TEXT NOT NULL,
    dt_calibracao TEXT NOT NULL, -- Padrão ISO: AAAA-MM-DD
    dt_validade TEXT,
    nm_tecnico TEXT NOT NULL,
    nm_solicitante TEXT NOT NULL,
    vlr_temperatura_ambiente REAL DEFAULT 20.0,
    st_certificado TEXT NOT NULL DEFAULT 'EMITIDO' CHECK (st_certificado IN ('PENDENTE', 'EMITIDO', 'BLOQUEADO')),
    ds_observacoes TEXT
);

-- 3. TABELA: tb_resultado_medicao (Cotas, Estatística e Status)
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

-- 4. TABELA: tb_quarentena_importacao (Auditoria de Linhas/Lotes Rejeitados)
CREATE TABLE IF NOT EXISTS tb_quarentena_importacao (
    id_quarentena INTEGER PRIMARY KEY AUTOINCREMENT,
    nr_os TEXT,
    cd_instrumento TEXT,
    nm_parametro TEXT,
    motivo_rejeicao TEXT NOT NULL,
    dado_bruto TEXT,
    dt_registro TEXT NOT NULL DEFAULT (datetime('now', 'localtime'))
);

CREATE INDEX IF NOT EXISTS idx_certificado_os ON tb_certificado_calibracao(nr_os);
CREATE INDEX IF NOT EXISTS idx_item_tag ON tb_item_calibrado(cd_instrumento);
CREATE INDEX IF NOT EXISTS idx_resultado_certificado ON tb_resultado_medicao(id_certificado);
CREATE INDEX IF NOT EXISTS idx_quarentena_os ON tb_quarentena_importacao(nr_os);