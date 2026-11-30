# Documentação Final do MVP e Manual do Usuário — Sistema de Calibração e Emissão de Certificados (Schulz S.A.)

**Disciplina:** Projeto Aplicado I  
**Avaliação:** AV 04 — Entrega Final Integrada (MVP Executável)  
**Organização Parceira:** Schulz S.A. — Laboratório de Metrologia (Joinville/SC)  
**Data de Entrega:** 30/11/2026  

---

## 1. Visão Geral e Arquitetura da Solução (AV 01 a AV 04)

O MVP desenvolvido unifica em uma única aplicação desktop para Windows (Java Swing + SQLite) todas as etapas projetadas ao longo do semestre para eliminar a transcrição manual de dados entre planilhas/logs da Máquina de Medição por Coordenadas (MMC Carl Zeiss / Calypso) e os certificados oficiais de calibração da Schulz S.A., assegurando conformidade com as normas **ISO 9001**, **IATF 16949** e **EA-4/02**.

### 1.1 Fluxo de Dados Ponta a Ponta

```text
+-------------------------------------------------------------------------+
| 1. ENTRADA BRUTA (AV 01 - ETL & Higienizacao)                           |
|    Planilhas CSV / Logs Calypso (delimitadores ';' ou ',', virgula      |
|    decimal, strings mistas "0.002,mm k=2.23", linhas vazias, NaN)       |
+------------------------------------+------------------------------------+
                                     |
                                     v
+-------------------------------------------------------------------------+
| 2. MOTOR DE SANEAMENTO & REGRAS DE NEGOCIO (AV 03 - POO)                |
|    - SaneamentoMetrologico: parse numerico seguro e normalizacao ISO    |
|    - Bloqueio temporal (RN-01): rejeita "00/00/0000" e datas futuras    |
|    - Quarentena (RN-02): isola registros com NaN ou nulos criticos      |
|    - Calculo metrologico (RN-04): media, erro e APROVADO / REPROVADO    |
+------------------------------------+------------------------------------+
                                     |
                                     v
+-------------------------------------------------------------------------+
| 3. PERSISTENCIA RELACIONAL & IDEMPOTENCIA (AV 02 - SQLite)              |
|    Banco: calibracao_schulz_mvp.db                                      |
|    - tb_item_calibrado | tb_certificado_calibracao                      |
|    - tb_resultado_medicao (deduplicacao por Hash MD5 composto)          |
|    - tb_quarentena_importacao (trilha de auditoria de anomalias)        |
+------------------------------------+------------------------------------+
                                     |
                                     v
+-------------------------------------------------------------------------+
| 4. EMISSAO OFICIAL & DISTRIBUICAO (AV 04 - Executavel Windows)          |
|    - Consulta relacional (INNER JOIN) na grade interativa               |
|    - Geracao automatica de Certificado_<numero>.txt e .html             |
|    - Pacote autocontido (dist_executavel) com lancador sem console      |
+-------------------------------------------------------------------------+
```

### 1.2 Estrutura de Arquivos do Repositório

| Arquivo | Etapa | Descrição Técnica |
| :--- | :---: | :--- |
| `01_estrutura.md` | AV 01 | Diagnóstico operacional, requisitos funcionais/não funcionais e regras de higienização. |
| `02_dicionario.md` | AV 02 | Modelo conceitual e dicionário de dados normalizado na 3ª Forma Normal (3FN). |
| `03_banco.sql` | AV 02 | Script DDL SQLite com chaves primárias, estrangeiras, índices e restrições `UNIQUE`. |
| `04_classes.java` | AV 03 | Classes de domínio (`ItemCalibrado`, `CertificadoCalibracao`, `ResultadoMedicao`), `SaneamentoMetrologico` e camada `BancoDadosDAO`. |
| `07_gerador_certificado.java` | AV 04 | Interface gráfica Java Swing, pipeline de ingestão ETL, consulta relacional e emissor `.TXT` / `.HTML`. |
| `build_executavel.bat` | AV 04 | Script automatizado de compilação UTF-8, gestão de classpath (`lib\`) e empacotamento para Windows. |
| `08_mvp_final_manual.md` | AV 04 | Documentação final consolidada, guia de build, manual do usuário e plano de validação. |

---

## 2. Guia Técnico de Build e Empacotamento (Windows)

### 2.1 Pré-requisitos de Ambiente

* **Sistema Operacional:** Windows 10 ou Windows 11 (x64).
* **Java Development Kit (JDK):** Versão 17 ou superior (testado com JDK 27) configurada na variável de ambiente `PATH` (tanto `java` quanto `javac` devem pertencer à mesma versão).
* **Bibliotecas na pasta `lib\`:**
  * `sqlite-jdbc-3.46.1.0.jar` (driver oficial JDBC para SQLite).
  * `slf4j-api-2.0.16.jar` (ou `slf4j-api-1.7.36.jar`, exigida pelo driver SQLite em tempo de execução).

### 2.2 Passo a Passo para Gerar o Executável

1. Abra o Prompt de Comando (`cmd`) na pasta raiz do projeto (`projeto-aplicado-schulz`).
2. Execute o script de build:
   ```bat
   build_executavel.bat
   ```
3. O script executa automaticamente quatro etapas:
   * **`[1/4]`** Localiza todas as bibliotecas `.jar` dentro de `lib\` e monta o `Class-Path` do manifesto.
   * **`[2/4]`** Compila `04_classes.java` e `07_gerador_certificado.java` com codificação `UTF-8`.
   * **`[3/4]`** Gera `dist_executavel\Schulz_Calibracao.jar`, copia as dependências para `dist_executavel\lib\` e inclui o `03_banco.sql`.
   * **`[4/4]`** Cria o lançador silencioso `dist_executavel\Iniciar_Schulz_Calibracao.vbs` (e gera a imagem executável via `jpackage`, quando disponível no JDK).

### 2.3 Como Iniciar a Aplicação

* **Modo Operador (sem janela de terminal):** abra a pasta `dist_executavel` e dê duplo clique em **`Iniciar_Schulz_Calibracao.vbs`** (ou no executável gerado pelo `jpackage`).
* **Modo Diagnóstico (via terminal):**
  ```bat
  cd dist_executavel
  java -jar Schulz_Calibracao.jar
  ```

---

## 3. Manual Operacional do Técnico de Metrologia

### 3.1 Tela Principal

A interface do sistema é dividida em três blocos operacionais:

1. **Painel 1 — Ingestão e Saneamento de Planilha / Log Calypso:** seleção do arquivo bruto (`.csv` ou `.txt`) e preenchimento dos metadados do certificado (`Certificado Nº`, `OS`, `Data Ensaio`, `Validade`, `TAG`, `Denominação`, `Solicitante` e `Signatário`).
2. **Painel 2 — Resultados Consolidados no Banco SQLite:** tabela relacional (`JOIN`) com busca dinâmica por número de certificado, OS ou código/TAG do instrumento.
3. **Painel 3 — Parecer Consolidado e Log de Auditoria:** barra de status colorida (`APROVADO` em verde / `REPROVADO` em vermelho) e console com métricas de tempo de execução, inserções, bloqueios de duplicidade e descartes.

### 3.2 Fluxo de Trabalho Passo a Passo

1. **Carregar Dados de Medição:**
   * Clique em **`Selecionar Planilha...`** para escolher o arquivo exportado pela MMC Calypso ou planilha de bancada.
   * *(Opcional para homologação)* Clique em **`Gerar Planilha Teste`** para criar automaticamente o arquivo `entrada_calypso_teste_schulz.csv` contendo casos reais e anomalias simuladas (`NaN`, linhas em branco e duplicadas).
2. **Conferir Metadados da Calibração:**
   * Preencha o número do certificado (ex.: `00091/2026`), a Ordem de Serviço (`OS-2026-091`), a data do ensaio (`DD/MM/AAAA`), o prazo de validade em dias (`365`), a TAG do dispositivo (`703.1208`), a denominação, o setor solicitante e o signatário técnico responsável.
3. **Importar, Sanear e Persistir no SQLite:**
   * Clique em **`Importar, Sanear e Salvar no SQLite`**.
   * Caso a data informada seja inválida (`00/00/0000`) ou futura, o sistema exibirá um alerta exigindo a correção antes de prosseguir.
   * Ao término, verifique no **Log de Execução ETL** a quantidade de parâmetros inseridos, duplicatas bloqueadas e linhas enviadas para quarentena.
4. **Consultar e Validar Resultados:**
   * Utilize o campo **`Filtro`** para localizar certificados anteriores por número, OS ou TAG.
   * Confira na coluna **`Status`** o parecer individual de cada cota e, na barra inferior, o parecer consolidado do certificado.
5. **Emitir Certificado Oficial:**
   * Clique em **`Emitir Certificado Oficial (.TXT / .HTML)`**.
   * O sistema gerará dois arquivos prontos para arquivamento e impressão na pasta da aplicação:
     * `Certificado_<numero>.txt` (relatório tabular para integração e arquivo texto).
     * `Certificado_<numero>.html` (layout formatado para visualização em navegador e impressão/PDF).

---

## 4. Plano de Testes e Evidências de Validação

A tabela abaixo sintetiza os cenários executados para homologação do MVP antes da entrega final:

| ID | Cenário de Teste | Entrada / Ação Executada | Resultado Esperado e Verificado | Status |
| :--- | :--- | :--- | :--- | :---: |
| **CT-01** | Ingestão com ruídos e strings mistas | Importação de `entrada_calypso_teste_schulz.csv` contendo vírgula decimal (`0,002`) e texto na incerteza (`0.002,mm k=2.23`). | Conversão numérica concluída sem exceções; valores armazenados corretamente em `tb_resultado_medicao`. | **APROVADO** |
| **CT-02** | Tratamento de `NaN` e linhas fantasmas | Linhas vazias (`;;;;;;`) e medições com `NaN` (`LINHA_FANTASMA`, `ANGULO_CORROMPIDO`). | Linhas vazias descartadas silenciosamente; registros com `NaN` isolados em `tb_quarentena_importacao` sem abortar o lote. | **APROVADO** |
| **CT-03** | Bloqueio de duplicidade (Idempotência) | Reimportação consecutiva do mesmo arquivo para o mesmo certificado e OS. | O cálculo de hash MD5 composto bloqueia reinserções e registra no log `Duplicatas bloqueadas (MD5)`. | **APROVADO** |
| **CT-04** | Validação temporal rigorosa (RN-01) | Tentativa de processar certificado com data `00/00/0000` ou data posterior à data atual. | Sistema bloqueia a gravação e solicita correção imediata da data real do ensaio. | **APROVADO** |
| **CT-05** | Parecer metrológico `REPROVADO` | Cota `62P_POSICAO_1` com nominal `0,000`, tolerância `+0,100` e valor obtido `0,430` (erro `+0,4300`). | Linha marcada como `REPROVADO` e barra inferior alterada para `RESULTADO CONSOLIDADO: REPROVADO`. | **APROVADO** |
| **CT-06** | Parecer metrológico `APROVADO` | Lote em que todas as cotas apresentam desvio dentro dos limites `tol_inferior` e `tol_superior`. | Todas as linhas marcadas como `APROVADO` e barra inferior exibida em verde (`APROVADO`). | **APROVADO** |
| **CT-07** | Emissão de certificado e persistência | Clique em `Emitir Certificado Oficial` seguido de reinicialização do aplicativo. | Arquivos `.txt` e `.html` gerados com todos os parâmetros; dados mantidos no arquivo `calibracao_schulz_mvp.db`. | **APROVADO** |

---

## 5. Conclusões e Próximos Passos

O MVP atingiu o objetivo proposto para o **Projeto Aplicado I**: substituir o fluxo manual fragmentado por uma ferramenta executável autônoma que garante rastreabilidade metrológica, integridade referencial em banco SQLite e emissão padronizada de certificados em poucos segundos.

### Evoluções Futuras Sugeridas (Pós-MVP)

* **Leitura nativa de planilhas `.xlsx`:** incorporar biblioteca Apache POI para leitura direta de pastas de trabalho Excel sem necessidade de exportação prévia para `.csv`.
* **Assinatura digital e exportação direta em PDF:** integrar gerador PDF nativo (OpenPDF/iText) com carimbo de data/hora e controle de perfil de acesso por signatário.
* **Sincronização em rede corporativa:** permitir apontamento configurável do banco de dados para compartilhamento entre estações do laboratório de metrologia.