package br.com.pdv.view;

import br.com.pdv.model.Caixa;
import br.com.pdv.model.ResumoCaixa;
import br.com.pdv.service.CaixaService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.Locale;

public class CaixaView extends BorderPane {
    private final CaixaService service = new CaixaService();
    private final NumberFormat moeda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
    private final Label situacao = new Label();
    private final Label abertura = new Label();
    private final Label dinheiro = new Label();
    private final Label pix = new Label();
    private final Label debito = new Label();
    private final Label credito = new Label();
    private final Label entradas = new Label();
    private final Label retiradas = new Label();
    private final Label esperado = new Label();
    private final Button abrir = new Button("Abrir caixa");
    private final Button movimentar = new Button("Registrar entrada/retirada");
    private final Button fechar = new Button("Fechar caixa");

    public CaixaView() {
        setPadding(new Insets(24));
        setStyle("-fx-background-color:#f4f7f2;");
        Label titulo = new Label("Abertura e fechamento de caixa");
        titulo.setStyle("-fx-font-size:24px;-fx-font-weight:bold;-fx-text-fill:#203027;");
        Label subtitulo = new Label("Acompanhe o movimento e confira o dinheiro antes de encerrar o expediente.");
        VBox cabecalho = new VBox(6, titulo, subtitulo);
        abrir.setOnAction(e -> abrirCaixa());
        movimentar.setOnAction(e -> registrarMovimentacao());
        fechar.setOnAction(e -> fecharCaixa());
        abrir.setStyle(botao()); movimentar.setStyle(botao()); fechar.setStyle(botao());
        HBox acoes = new HBox(10, abrir, movimentar, fechar); acoes.setAlignment(Pos.CENTER_LEFT);

        VBox estado = cartao("Situação", situacao, "Abertura", abertura);
        VBox caixaDinheiro = cartao("Dinheiro", dinheiro, "Valor esperado em caixa", esperado);
        VBox meios = cartao("PIX", pix, "Débito", debito, "Crédito", credito);
        VBox movimentacoes = cartao("Entradas registradas", entradas, "Retiradas registradas", retiradas);
        HBox cards = new HBox(14, estado, caixaDinheiro, meios, movimentacoes);
        for (var node : cards.getChildren()) HBox.setHgrow(node, Priority.ALWAYS);
        Label orientacao = new Label("O fechamento registra o valor contado e a diferença em relação ao dinheiro esperado (saldo inicial + vendas em dinheiro + entradas − retiradas). Os valores de PIX, débito e crédito são exibidos para conferência.");
        orientacao.setWrapText(true); orientacao.setMaxWidth(900); orientacao.setStyle("-fx-text-fill:#647267;");
        setTop(new VBox(18, cabecalho, acoes));
        BorderPane.setMargin(getTop(), new Insets(0, 0, 22, 0));
        setCenter(new VBox(14, cards, orientacao));
        atualizar();
    }

    private VBox cartao(String titulo1, Label valor1, String titulo2, Label valor2) {
        valor1.setStyle("-fx-font-size:18px;-fx-font-weight:bold;-fx-text-fill:#26362b;");
        valor2.setStyle("-fx-font-size:18px;-fx-font-weight:bold;-fx-text-fill:#26362b;");
        Label t1 = new Label(titulo1); t1.setStyle("-fx-text-fill:#738076;");
        Label t2 = new Label(titulo2); t2.setStyle("-fx-text-fill:#738076;");
        VBox box = new VBox(8, t1, valor1, t2, valor2);
        box.setPadding(new Insets(16)); box.setStyle("-fx-background-color:white;-fx-background-radius:10;-fx-border-color:#e3e9df;-fx-border-radius:10;");
        box.setMinWidth(170); return box;
    }

    private VBox cartao(String titulo1, Label valor1, String titulo2, Label valor2, String titulo3, Label valor3) {
        for (Label label : new Label[]{valor1, valor2, valor3}) label.setStyle("-fx-font-size:18px;-fx-font-weight:bold;-fx-text-fill:#26362b;");
        VBox box = new VBox(8, new Label(titulo1), valor1, new Label(titulo2), valor2, new Label(titulo3), valor3);
        box.setPadding(new Insets(16)); box.setStyle("-fx-background-color:white;-fx-background-radius:10;-fx-border-color:#e3e9df;-fx-border-radius:10;");
        box.setMinWidth(170); return box;
    }

    private String botao() { return "-fx-background-color:#c5f35d;-fx-text-fill:#182317;-fx-font-weight:bold;-fx-background-radius:7;-fx-padding:10 16;"; }

    private void atualizar() {
        try {
            Caixa caixa = service.caixaAberto();
            boolean aberto = caixa != null;
            abrir.setDisable(aberto); movimentar.setDisable(!aberto); fechar.setDisable(!aberto);
            if (!aberto) {
                situacao.setText("Fechado"); abertura.setText("—");
                dinheiro.setText(moeda.format(0)); pix.setText(moeda.format(0)); debito.setText(moeda.format(0)); credito.setText(moeda.format(0));
                entradas.setText(moeda.format(0)); retiradas.setText(moeda.format(0)); esperado.setText(moeda.format(0));
                return;
            }
            situacao.setText("Aberto · caixa #" + caixa.id()); abertura.setText(caixa.abertoEm() + " · inicial " + moeda.format(caixa.saldoInicial()));
            ResumoCaixa r = service.resumir(caixa);
            dinheiro.setText(moeda.format(r.vendasPorForma().getOrDefault("DINHEIRO", 0.0)));
            pix.setText(moeda.format(r.vendasPorForma().getOrDefault("PIX", 0.0)));
            debito.setText(moeda.format(r.vendasPorForma().getOrDefault("DEBITO", 0.0)));
            credito.setText(moeda.format(r.vendasPorForma().getOrDefault("CREDITO", 0.0)));
            entradas.setText(moeda.format(r.entradas())); retiradas.setText(moeda.format(r.retiradas())); esperado.setText(moeda.format(r.dinheiroEsperado()));
        } catch (SQLException ex) { erro("Não foi possível consultar o caixa: " + ex.getMessage()); }
    }

    private void abrirCaixa() {
        TextInputDialog d = new TextInputDialog("0,00"); d.setTitle("Abrir caixa"); d.setHeaderText("Informe o saldo inicial em dinheiro"); d.setContentText("Valor inicial (R$):");
        d.showAndWait().ifPresent(valor -> { try { if (!service.abrir(parse(valor))) erro("Já existe um caixa aberto."); else atualizar(); } catch (Exception ex) { erro(ex.getMessage()); } });
    }

    private void registrarMovimentacao() {
        Caixa caixa;
        try { caixa = service.caixaAberto(); } catch (SQLException ex) { erro(ex.getMessage()); return; }
        if (caixa == null) return;
        Dialog<ButtonType> d = new Dialog<>(); d.setTitle("Movimentação de caixa"); d.setHeaderText("Registre uma entrada ou retirada de dinheiro");
        ButtonType salvar = new ButtonType("Registrar", ButtonBar.ButtonData.OK_DONE); d.getDialogPane().getButtonTypes().addAll(salvar, ButtonType.CANCEL);
        ComboBox<String> tipo = new ComboBox<>(); tipo.getItems().addAll("ENTRADA", "RETIRADA"); tipo.setValue("ENTRADA");
        TextField valor = new TextField(); valor.setPromptText("0,00"); TextField motivo = new TextField(); motivo.setPromptText("Motivo obrigatório");
        GridPane g = new GridPane(); g.setHgap(10); g.setVgap(10); g.addRow(0, new Label("Tipo"), tipo); g.addRow(1, new Label("Valor"), valor); g.addRow(2, new Label("Motivo"), motivo); d.getDialogPane().setContent(g);
        d.showAndWait().filter(salvar::equals).ifPresent(bt -> { try { if (!service.movimentar(caixa, tipo.getValue(), parse(valor.getText()), motivo.getText())) erro("O caixa foi fechado antes do registro."); atualizar(); } catch (Exception ex) { erro(ex.getMessage()); } });
    }

    private void fecharCaixa() {
        Caixa caixa;
        ResumoCaixa resumo;
        try { caixa = service.caixaAberto(); if (caixa == null) return; resumo = service.resumir(caixa); }
        catch (SQLException ex) { erro(ex.getMessage()); return; }
        TextInputDialog d = new TextInputDialog(moeda.format(resumo.dinheiroEsperado()).replace("R$", "").trim());
        d.setTitle("Fechar caixa"); d.setHeaderText("Esperado: " + moeda.format(resumo.dinheiroEsperado()) + " · conte o dinheiro e informe o valor encontrado"); d.setContentText("Valor contado (R$): ");
        d.showAndWait().ifPresent(valor -> { try { double contado = parse(valor); if (!service.fechar(caixa, contado, "")) erro("Não foi possível fechar este caixa."); else { Alert a = new Alert(Alert.AlertType.INFORMATION, "Caixa fechado. Esperado: " + moeda.format(resumo.dinheiroEsperado()) + " · contado: " + moeda.format(contado) + " · diferença: " + moeda.format(contado - resumo.dinheiroEsperado()), ButtonType.OK); a.setHeaderText("Fechamento registrado"); a.showAndWait(); salvarRelatorioFechamento(caixa, resumo, contado); atualizar(); } } catch (Exception ex) { erro(ex.getMessage()); } });
    }

    private void salvarRelatorioFechamento(Caixa caixa, ResumoCaixa resumo, double contado) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Salvar fechamento do caixa");
        chooser.setInitialFileName("fechamento-caixa-" + caixa.id() + ".pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF", "*.pdf"));
        File arquivo = chooser.showSaveDialog(getScene().getWindow());
        if (arquivo == null) return;
        try {
            service.exportarFechamentoPdf(caixa, resumo, contado, arquivo.toPath());
            new Alert(Alert.AlertType.INFORMATION, "Relatório salvo em: " + arquivo.getAbsolutePath(), ButtonType.OK).showAndWait();
        } catch (IOException ex) { erro("Não foi possível gerar o PDF: " + ex.getMessage()); }
    }

    private double parse(String valor) {
        String v = valor.trim().replace("R$", "").replace(" ", "");
        if (v.contains(",")) v = v.replace(".", "").replace(',', '.');
        double n = Double.parseDouble(v);
        if (!Double.isFinite(n)) throw new IllegalArgumentException("Informe um valor válido.");
        return n;
    }

    private void erro(String mensagem) { new Alert(Alert.AlertType.ERROR, mensagem, ButtonType.OK).showAndWait(); }
}
