package br.vassouras.sustentavel.importacao;

import br.vassouras.sustentavel.comum.NegocioException;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.*;

import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Leitura de CSV (detecção de separador ; ou ,) e XLSX (primeira planilha). */
public final class LeitorPlanilha {
    public static final int MAX_LINHAS = 20000;

    private LeitorPlanilha() {}

    public record Planilha(List<String> colunas, List<Map<String, String>> linhas) {}

    public static Planilha ler(String nomeArquivo, byte[] dados) {
        String nome = nomeArquivo == null ? "" : nomeArquivo.toLowerCase(Locale.ROOT);
        if (nome.endsWith(".xlsx")) return xlsx(dados);
        if (nome.endsWith(".csv") || nome.endsWith(".txt")) return csv(dados);
        throw new NegocioException("FORMATO", "Formato não suportado. Envie um arquivo .csv ou .xlsx.");
    }

    static Planilha csv(byte[] dados) {
        String texto = new String(dados, StandardCharsets.UTF_8);
        if (texto.startsWith("﻿")) texto = texto.substring(1);
        String primeira = texto.lines().findFirst().orElse("");
        char sep = primeira.chars().filter(c -> c == ';').count() >= primeira.chars().filter(c -> c == ',').count() ? ';' : ',';
        try (Reader r = new java.io.StringReader(texto);
             CSVParser p = CSVFormat.DEFAULT.builder().setDelimiter(sep).setHeader().setSkipHeaderRecord(true).setIgnoreEmptyLines(true).setTrim(true).get().parse(r)) {
            List<String> colunas = p.getHeaderNames().stream().map(String::trim).toList();
            List<Map<String, String>> linhas = new ArrayList<>();
            for (CSVRecord rec : p) {
                if (linhas.size() >= MAX_LINHAS) throw new NegocioException("ARQUIVO_GRANDE", "O arquivo excede " + MAX_LINHAS + " linhas.");
                Map<String, String> l = new LinkedHashMap<>();
                for (int i = 0; i < colunas.size(); i++) l.put(colunas.get(i), i < rec.size() ? rec.get(i).trim() : "");
                if (l.values().stream().allMatch(String::isEmpty)) continue;
                linhas.add(l);
            }
            return new Planilha(colunas, linhas);
        } catch (NegocioException e) {
            throw e;
        } catch (Exception e) {
            throw new NegocioException("ARQUIVO_INVALIDO", "Não foi possível ler o CSV: verifique o formato e a codificação (UTF-8).");
        }
    }

    static Planilha xlsx(byte[] dados) {
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(dados))) {
            Sheet s = wb.getSheetAt(0);
            DataFormatter fmt = new DataFormatter(new Locale("pt", "BR"));
            Row cab = s.getRow(s.getFirstRowNum());
            if (cab == null) throw new NegocioException("ARQUIVO_VAZIO", "A planilha está vazia.");
            List<String> colunas = new ArrayList<>();
            for (int i = 0; i < cab.getLastCellNum(); i++) colunas.add(fmt.formatCellValue(cab.getCell(i)).trim());
            List<Map<String, String>> linhas = new ArrayList<>();
            for (int r = s.getFirstRowNum() + 1; r <= s.getLastRowNum(); r++) {
                Row row = s.getRow(r);
                if (row == null) continue;
                if (linhas.size() >= MAX_LINHAS) throw new NegocioException("ARQUIVO_GRANDE", "O arquivo excede " + MAX_LINHAS + " linhas.");
                Map<String, String> l = new LinkedHashMap<>();
                for (int i = 0; i < colunas.size(); i++) l.put(colunas.get(i), valor(row.getCell(i), fmt));
                if (l.values().stream().allMatch(String::isEmpty)) continue;
                linhas.add(l);
            }
            return new Planilha(colunas, linhas);
        } catch (NegocioException e) {
            throw e;
        } catch (Exception e) {
            throw new NegocioException("ARQUIVO_INVALIDO", "Não foi possível ler o XLSX.");
        }
    }

    private static String valor(Cell c, DataFormatter fmt) {
        if (c == null) return "";
        CellType t = c.getCellType() == CellType.FORMULA ? c.getCachedFormulaResultType() : c.getCellType();
        if (t == CellType.NUMERIC) {
            if (DateUtil.isCellDateFormatted(c)) {
                var d = c.getLocalDateTimeCellValue();
                return d.getYear() <= 1900 ? d.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")) : d.toLocalDate().toString();
            }
            return BigDecimal.valueOf(c.getNumericCellValue()).stripTrailingZeros().toPlainString();
        }
        if (t == CellType.BOOLEAN) return c.getBooleanCellValue() ? "SIM" : "NAO";
        return fmt.formatCellValue(c).trim();
    }
}
