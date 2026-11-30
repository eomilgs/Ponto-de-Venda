package br.com.pdv.service;

import br.com.pdv.dao.RelatorioDAO;
import br.com.pdv.model.ResumoVendas;
import br.com.pdv.model.VendaRelatorio;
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
    public List<VendaRelatorio> listar(java.time.LocalDate inicio, java.time.LocalDate fim) throws SQLException {
        return dao.listar(inicio, fim);
    }

    public void exportarPdf(ResumoVendas resumo, List<VendaRelatorio> vendas, Path destino) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            int indice = 0;
            do {
                PDPage page = new PDPage(); doc.addPage(page);
                try (PDPageContentStream out = new PDPageContentStream(doc, page)) {
                    int y = 755;
                    if (indice == 0) {
                        escrever(out, bold, 18, 50, y, "Relatorio de vendas"); y -= 28;
                        escrever(out, regular, 11, 50, y, "Periodo: " + DATA.format(resumo.inicio()) + " a " + DATA.format(resumo.fim())); y -= 24;
                        escrever(out, regular, 11, 50, y, "Vendas: " + resumo.quantidadeVendas() + "    Faturamento: " + MOEDA.format(resumo.faturamento())); y -= 18;
                        escrever(out, regular, 11, 50, y, "Descontos: " + MOEDA.format(resumo.descontos()) + "    Ticket medio: " + MOEDA.format(resumo.ticketMedio())); y -= 18;
                        escrever(out, regular, 11, 50, y, "Lucro estimado: " + MOEDA.format(resumo.lucroEstimado())); y -= 28;
                    } else escrever(out, bold, 14, 50, y, "Relatorio de vendas - continuacao");
                    escrever(out, bold, 10, 50, y, "Venda     Data/hora             Pagamento          Total             Lucro estimado"); y -= 16;
                    int limite = indice == 0 ? 48 : 50;
                    for (int linha = 0; linha < limite && indice < vendas.size(); linha++, indice++, y -= 14) {
                        VendaRelatorio venda = vendas.get(indice);
                        escrever(out, regular, 9, 50, y, String.format(Locale.ROOT, "#%-7d %-20s %-17s %-16s %s", venda.id(), DATA_HORA.format(venda.dataHora()), venda.pagamento(), MOEDA.format(venda.total()), MOEDA.format(venda.lucroEstimado())));
                    }
                }
            }
            while (indice < vendas.size());
            doc.save(destino.toFile());
        }
    }
    private void escrever(PDPageContentStream out, PDType1Font font, int tamanho, int x, int y, String texto) throws IOException {
        String seguro = java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('\u00a0', ' ');
        out.beginText(); out.setFont(font, tamanho); out.newLineAtOffset(x, y); out.showText(seguro); out.endText();
    }
}
