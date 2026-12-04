package br.com.pdv.service;

import br.com.pdv.dao.RelatorioDAO;
import br.com.pdv.model.MovimentoRelatorio;
import br.com.pdv.model.ResumoVendas;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class RelatorioService {
    private final RelatorioDAO dao = new RelatorioDAO();
    private static final NumberFormat MOEDA = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public ResumoVendas resumir(java.time.LocalDate inicio, java.time.LocalDate fim) throws SQLException {
        return dao.resumir(inicio, fim);
    }
    public List<MovimentoRelatorio> listar(java.time.LocalDate inicio, java.time.LocalDate fim) throws SQLException {
        return dao.listar(inicio, fim);
    }

    public void exportarPdf(ResumoVendas resumo, List<MovimentoRelatorio> movimentos, Path destino) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            int indice = 0;
            do {
                PDPage page = new PDPage(); doc.addPage(page);
                try (PDPageContentStream out = new PDPageContentStream(doc, page)) {
                    int y = 755;
                    if (indice == 0) {
                        escrever(out, bold, 18, 50, y, "Relatorio de vendas e devolucoes"); y -= 28;
                        escrever(out, regular, 11, 50, y, "Periodo: " + DATA.format(resumo.inicio()) + " a " + DATA.format(resumo.fim())); y -= 24;
                        escrever(out, regular, 11, 50, y, "Vendas: " + resumo.quantidadeVendas() + "  Bruto: " + MOEDA.format(resumo.faturamentoBruto())); y -= 18;
                        escrever(out, regular, 11, 50, y, "Devolucoes: " + resumo.quantidadeDevolucoes() + "  Reembolsado: " + MOEDA.format(resumo.totalDevolvido())); y -= 18;
                        escrever(out, regular, 11, 50, y, "Faturamento liquido: " + MOEDA.format(resumo.faturamentoLiquido()) + "  Descontos: " + MOEDA.format(resumo.descontos())); y -= 18;
                        escrever(out, regular, 11, 50, y, "Ticket medio das vendas: " + MOEDA.format(resumo.ticketMedio()) + "  Lucro estimado: " + MOEDA.format(resumo.lucroEstimado())); y -= 28;
                    } else {
                        escrever(out, bold, 14, 50, y, "Relatorio de vendas e devolucoes - continuacao");
                        y -= 25;
                    }
                    escrever(out, bold, 9, 50, y, "Tipo/ID       Data/hora             Forma       Impacto          Lucro"); y -= 16;
                    int linhasNaPagina = 0;
                    while (indice < movimentos.size()) {
                        MovimentoRelatorio movimento = movimentos.get(indice);
                        List<String> detalhes = quebrarTexto("Produtos e quantidades: " +
                                (movimento.itens() == null || movimento.itens().isBlank() ? "—" : movimento.itens()), 105);
                        if ("DEVOLUCAO".equals(movimento.tipo()) && movimento.motivo() != null && !movimento.motivo().isBlank()) {
                            detalhes.addAll(quebrarTexto("Motivo: " + movimento.motivo(), 105));
                        }
                        int alturaNecessaria = 14 + detalhes.size() * 10 + 4;
                        if (y - alturaNecessaria < 55 && linhasNaPagina > 0) break;
                        escrever(out, regular, 8, 50, y, String.format(Locale.ROOT, "%-13s %-20s %-10s %-16s %s",
                                movimento.tipo() + " #" + movimento.id(), DATA_HORA.format(movimento.dataHora()),
                                movimento.pagamento(), MOEDA.format(movimento.valorImpacto()), MOEDA.format(movimento.lucroImpacto())));
                        y -= 13;
                        for (String detalhe : detalhes) {
                            escrever(out, regular, 8, 66, y, detalhe);
                            y -= 10;
                        }
                        y -= 4;
                        indice++;
                        linhasNaPagina++;
                        if (y < 75) break;
                    }
                }
            }
            while (indice < movimentos.size());
            doc.save(destino.toFile());
        }
    }

    private List<String> quebrarTexto(String texto, int limite) {
        List<String> linhas = new java.util.ArrayList<>();
        StringBuilder linha = new StringBuilder();
        for (String palavra : texto.replaceAll("\\s+", " ").trim().split(" ")) {
            while (palavra.length() > limite) {
                if (!linha.isEmpty()) { linhas.add(linha.toString()); linha.setLength(0); }
                linhas.add(palavra.substring(0, limite));
                palavra = palavra.substring(limite);
            }
            if (!linha.isEmpty() && linha.length() + palavra.length() + 1 > limite) {
                linhas.add(linha.toString()); linha.setLength(0);
            }
            if (!linha.isEmpty()) linha.append(' ');
            linha.append(palavra);
        }
        if (!linha.isEmpty()) linhas.add(linha.toString());
        return linhas;
    }

    private void escrever(PDPageContentStream out, PDType1Font font, int tamanho, int x, int y, String texto) throws IOException {
        String seguro = java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('\u00a0', ' ');
        out.beginText(); out.setFont(font, tamanho); out.newLineAtOffset(x, y); out.showText(seguro); out.endText();
    }
}
