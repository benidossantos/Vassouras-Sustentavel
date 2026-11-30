package br.vassouras.sustentavel.servico;

import com.lowagie.text.Document;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Exportação de relatórios em CSV (UTF-8 com BOM, separador ';'), XLSX e PDF. */
@Service
public class ExportacaoService {
    public enum Formato { CSV, XLSX, PDF }

    public record Arquivo(byte[] conteudo, String nome, String contentType) {}

    public Arquivo exportar(RelatorioService.Relatorio r, Formato formato, String nomeBase) {
        String carimbo = LocalDateTime.now(PontuacaoService.FUSO).format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"));
        return switch (formato) {
            case CSV -> new Arquivo(csv(r.colunas(), r.linhas()), nomeBase + "-" + carimbo + ".csv", "text/csv; charset=UTF-8");
            case XLSX -> new Arquivo(xlsx(r), nomeBase + "-" + carimbo + ".xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            case PDF -> new Arquivo(pdf(r), nomeBase + "-" + carimbo + ".pdf", "application/pdf");
        };
    }

    /** Neutraliza fórmulas (CSV/Excel injection) em textos exportados. */
    public static String seguro(Object v) {
        if (v == null) return "";
        String s = v instanceof BigDecimal b ? b.stripTrailingZeros().toPlainString() : String.valueOf(v);
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0 && !(v instanceof Number)) return "'" + s;
        return s;
    }

    public byte[] csv(List<String> colunas, List<List<Object>> linhas) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            out.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
            try (CSVPrinter p = new CSVPrinter(new OutputStreamWriter(out, StandardCharsets.UTF_8),
                    CSVFormat.DEFAULT.builder().setDelimiter(';').setHeader(colunas.toArray(String[]::new)).get())) {
                for (List<Object> l : linhas) p.printRecord(l.stream().map(ExportacaoService::seguro).toList());
            }
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar CSV", e);
        }
    }

    public byte[] xlsx(RelatorioService.Relatorio r) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet s = wb.createSheet("Relatório");
            CellStyle cab = wb.createCellStyle();
            Font f = wb.createFont();
            f.setBold(true);
            f.setColor(IndexedColors.WHITE.getIndex());
            cab.setFont(f);
            cab.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
            cab.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            int linha = 0;
            Row t = s.createRow(linha++);
            t.createCell(0).setCellValue("Vassouras Sustentável - " + r.titulo());
            if (r.observacao() != null) s.createRow(linha++).createCell(0).setCellValue(r.observacao());
            linha++;
            Row h = s.createRow(linha++);
            for (int i = 0; i < r.colunas().size(); i++) {
                Cell c = h.createCell(i);
                c.setCellValue(r.colunas().get(i));
                c.setCellStyle(cab);
            }
            for (List<Object> l : r.linhas()) {
                Row row = s.createRow(linha++);
                for (int i = 0; i < l.size(); i++) {
                    Object v = l.get(i);
                    Cell c = row.createCell(i);
                    if (v instanceof Number n) c.setCellValue(n.doubleValue());
                    else c.setCellValue(seguro(v));
                }
            }
            for (int i = 0; i < r.colunas().size(); i++) s.autoSizeColumn(i);
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar XLSX", e);
        }
    }

    public byte[] pdf(RelatorioService.Relatorio r) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(r.colunas().size() > 6 ? PageSize.A4.rotate() : PageSize.A4, 28, 28, 28, 28);
            PdfWriter.getInstance(doc, out);
            doc.open();
            Color verde = new Color(0x1f, 0x5c, 0x3a);
            doc.add(new Paragraph("Vassouras Sustentável", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, verde)));
            doc.add(new Paragraph(r.titulo(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12)));
            doc.add(new Paragraph("Gerado em " + LocalDateTime.now(PontuacaoService.FUSO).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")),
                    FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY)));
            if (r.observacao() != null) doc.add(new Paragraph(r.observacao(), FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8)));
            doc.add(new Paragraph(" "));
            PdfPTable tabela = new PdfPTable(r.colunas().size());
            tabela.setWidthPercentage(100);
            tabela.setHeaderRows(1);
            com.lowagie.text.Font fc = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
            com.lowagie.text.Font fd = FontFactory.getFont(FontFactory.HELVETICA, 7);
            for (String c : r.colunas()) {
                PdfPCell cell = new PdfPCell(new Phrase(c, fc));
                cell.setBackgroundColor(verde);
                cell.setPadding(4);
                tabela.addCell(cell);
            }
            int limite = Math.min(r.linhas().size(), 5000);
            for (int i = 0; i < limite; i++) {
                for (Object v : r.linhas().get(i)) {
                    PdfPCell cell = new PdfPCell(new Phrase(seguro(v), fd));
                    cell.setPadding(3);
                    if (i % 2 == 1) cell.setBackgroundColor(new Color(0xf1, 0xf6, 0xf0));
                    tabela.addCell(cell);
                }
            }
            if (r.linhas().isEmpty()) {
                PdfPCell vazio = new PdfPCell(new Phrase("Nenhum registro encontrado para os filtros informados.", fd));
                vazio.setColspan(r.colunas().size());
                tabela.addCell(vazio);
            }
            doc.add(tabela);
            if (r.linhas().size() > limite) doc.add(new Paragraph("Exibidas " + limite + " de " + r.linhas().size() + " linhas. Utilize CSV ou XLSX para o conjunto completo.", fd));
            doc.add(new Paragraph("Total de registros: " + r.linhas().size(), fd));
            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao gerar PDF", e);
        }
    }
}
