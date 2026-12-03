package br.com.pdv.service;

import br.com.pdv.dao.CaixaDAO;
import br.com.pdv.model.Caixa;
import br.com.pdv.model.ResumoCaixa;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class CaixaService {
    private final CaixaDAO dao = new CaixaDAO();

    public Caixa caixaAberto() throws SQLException { return dao.caixaAberto(); }

    public boolean abrir(double saldoInicial) throws SQLException {
        if (!Double.isFinite(saldoInicial) || saldoInicial < 0) throw new IllegalArgumentException("O saldo inicial deve ser um valor não negativo.");
        return dao.abrir(saldoInicial);
    }

    public boolean movimentar(Caixa caixa, String tipo, double valor, String motivo) throws SQLException {
        if (caixa == null) throw new IllegalStateException("Abra o caixa antes de registrar movimentações.");
        if (!"ENTRADA".equals(tipo) && !"RETIRADA".equals(tipo)) throw new IllegalArgumentException("Tipo de movimentação inválido.");
        if (!Double.isFinite(valor) || valor <= 0) throw new IllegalArgumentException("Informe um valor maior que zero.");
        if (motivo == null || motivo.isBlank()) throw new IllegalArgumentException("Informe o motivo da movimentação.");
        return dao.movimentar(caixa.id(), tipo, valor, motivo.trim());
    }

    public ResumoCaixa resumir(Caixa caixa) throws SQLException {
        if (caixa == null) throw new IllegalStateException("Não há caixa aberto.");
        return dao.resumir(caixa.id(), caixa.saldoInicial());
    }

    public boolean fechar(Caixa caixa, double valorContado, String observacao) throws SQLException {
        if (caixa == null) throw new IllegalStateException("Não há caixa aberto.");
        if (!Double.isFinite(valorContado) || valorContado < 0) throw new IllegalArgumentException("O valor contado deve ser não negativo.");
        ResumoCaixa resumo = resumir(caixa);
        String nota = (observacao == null || observacao.isBlank() ? "" : observacao.trim() + " | ")
                + "Esperado: " + String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.2f", resumo.dinheiroEsperado())
                + "; diferença: " + String.format(java.util.Locale.forLanguageTag("pt-BR"), "%.2f", valorContado - resumo.dinheiroEsperado());
        return dao.fechar(caixa.id(), valorContado, nota);
    }

    public void exportarFechamentoPdf(Caixa caixa, ResumoCaixa resumo,
                                      double valorContado, Path destino) throws IOException {
        NumberFormat moeda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
        DateTimeFormatter data = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage(); doc.addPage(page);
            try (PDPageContentStream out = new PDPageContentStream(doc, page)) {
                int y = 750;
                escrever(out, bold, 18, 50, y, "Fechamento de caixa #" + caixa.id()); y -= 32;
                escrever(out, regular, 11, 50, y, "Aberto em: " + caixa.abertoEm()); y -= 18;
                escrever(out, regular, 11, 50, y, "Relatorio gerado em: " + data.format(LocalDateTime.now())); y -= 30;
                escrever(out, bold, 13, 50, y, "Vendas por forma de pagamento"); y -= 22;
                for (String forma : new String[]{"DINHEIRO", "PIX", "DEBITO", "CREDITO"}) {
                    escrever(out, regular, 11, 60, y, forma + ": " + moeda.format(resumo.vendasPorForma().getOrDefault(forma, 0.0))); y -= 18;
                }
                y -= 12;
                escrever(out, regular, 11, 50, y, "Saldo inicial: " + moeda.format(caixa.saldoInicial())); y -= 18;
                escrever(out, regular, 11, 50, y, "Entradas: " + moeda.format(resumo.entradas())); y -= 18;
                escrever(out, regular, 11, 50, y, "Retiradas: " + moeda.format(resumo.retiradas())); y -= 18;
                escrever(out, bold, 12, 50, y, "Dinheiro esperado: " + moeda.format(resumo.dinheiroEsperado())); y -= 22;
                escrever(out, regular, 11, 50, y, "Dinheiro contado: " + moeda.format(valorContado)); y -= 18;
                escrever(out, bold, 12, 50, y, "Diferenca: " + moeda.format(valorContado - resumo.dinheiroEsperado()));
            }
            doc.save(destino.toFile());
        }
    }

    private void escrever(PDPageContentStream out, PDType1Font font, int tamanho,
                          int x, int y, String texto) throws IOException {
        String seguro = java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('\u00a0', ' ');
        out.beginText(); out.setFont(font, tamanho); out.newLineAtOffset(x, y); out.showText(seguro); out.endText();
    }
}
