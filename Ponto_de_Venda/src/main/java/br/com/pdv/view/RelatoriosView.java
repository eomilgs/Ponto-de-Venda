package br.com.pdv.view;

import br.com.pdv.model.ResumoVendas;
import br.com.pdv.model.MovimentoRelatorio;
import br.com.pdv.service.RelatorioService;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class RelatoriosView extends BorderPane {
    private final RelatorioService service = new RelatorioService();
    private final ComboBox<String> periodo = new ComboBox<>();
    private final DatePicker data = new DatePicker(LocalDate.now());
    private final Button consultar = new Button("Atualizar relatório");
    private final Button exportar = new Button("Exportar PDF");
    private final Label vendas = new Label("Vendas: —");
    private final Label faturamentoBruto = new Label("Vendas brutas: —");
    private final Label devolucoes = new Label("Devoluções: —");
    private final Label faturamentoLiquido = new Label("Faturamento líquido: —");
    private final Label descontos = new Label("Descontos: —");
    private final Label ticket = new Label("Ticket médio: —");
    private final Label lucro = new Label("Lucro estimado: —");
    private final Label status = new Label("Selecione um período e atualize.");
    private final TableView<MovimentoRelatorio> tabela = new TableView<>();
    private ResumoVendas resumoAtual;
    private List<MovimentoRelatorio> movimentosAtuais = List.of();
    private static final NumberFormat MOEDA = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));

    public RelatoriosView() {
        periodo.getItems().addAll("Diário", "Mensal", "Anual"); periodo.setValue("Diário");
        periodo.setOnAction(e -> atualizar()); data.setOnAction(e -> atualizar());
        HBox filtros = new HBox(10, new Label("Período:"), periodo, new Label("Data de referência:"), data, consultar, exportar);
        filtros.setPadding(new Insets(16)); filtros.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        consultar.setOnAction(e -> atualizar()); exportar.setOnAction(e -> exportarPdf());
        exportar.setDisable(true);
        VBox resumo = new VBox(8, new Label("Resumo do período"),
                new HBox(24, vendas, faturamentoBruto, devolucoes, faturamentoLiquido),
                new HBox(24, descontos, ticket, lucro));
        resumo.setPadding(new Insets(0, 16, 12, 16));
        configurarTabela();
        setTop(new VBox(filtros, resumo)); setCenter(tabela);
        BorderPane.setMargin(tabela, new Insets(0, 16, 8, 16));
        status.setPadding(new Insets(8, 16, 12, 16)); setBottom(status);
        atualizar();
    }

    private void configurarTabela() {
        tabela.setPlaceholder(new Label("Nenhuma venda ou devolução neste período."));
        tabela.getColumns().add(coluna("Tipo / nº", m -> m.tipo().equals("VENDA") ? "Venda #" + m.id() : "Devolução #" + m.id(), 130));
        tabela.getColumns().add(coluna("Data e hora", m -> m.dataHora().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")), 190));
        tabela.getColumns().add(coluna("Forma", MovimentoRelatorio::pagamento, 115));
        tabela.getColumns().add(coluna("Produtos e quantidades", MovimentoRelatorio::itens, 300));
        tabela.getColumns().add(coluna("Motivo da devolução", m -> m.motivo() == null || m.motivo().isBlank() ? "—" : m.motivo(), 220));
        tabela.getColumns().add(coluna("Impacto no faturamento", m -> MOEDA.format(m.valorImpacto()), 180));
        tabela.getColumns().add(coluna("Impacto no lucro", m -> MOEDA.format(m.lucroImpacto()), 160));
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }
    private TableColumn<MovimentoRelatorio, String> coluna(String titulo, java.util.function.Function<MovimentoRelatorio,String> valor, double largura) {
        TableColumn<MovimentoRelatorio,String> c = new TableColumn<>(titulo); c.setPrefWidth(largura);
        c.setCellValueFactory(cell -> new javafx.beans.property.SimpleStringProperty(valor.apply(cell.getValue()))); return c;
    }
    private LocalDate inicio() {
        LocalDate d = data.getValue() == null ? LocalDate.now() : data.getValue();
        return switch (periodo.getValue()) { case "Mensal" -> d.withDayOfMonth(1); case "Anual" -> d.withDayOfYear(1); default -> d; };
    }
    private LocalDate fim() {
        LocalDate d = data.getValue() == null ? LocalDate.now() : data.getValue();
        return switch (periodo.getValue()) { case "Mensal" -> d.withDayOfMonth(d.lengthOfMonth()); case "Anual" -> d.withDayOfYear(d.lengthOfYear()); default -> d; };
    }
    private void atualizar() {
        consultar.setDisable(true); exportar.setDisable(true); status.setText("Carregando relatório…");
        LocalDate de = inicio(), ate = fim();
        Task<Object[]> tarefa = new Task<>() {
            @Override protected Object[] call() throws SQLException { return new Object[]{service.resumir(de, ate), service.listar(de, ate)}; }
        };
        tarefa.setOnSucceeded(e -> {
            resumoAtual = (ResumoVendas)tarefa.getValue()[0];
            @SuppressWarnings("unchecked") List<MovimentoRelatorio> lista = (List<MovimentoRelatorio>) tarefa.getValue()[1];
            movimentosAtuais = lista; tabela.getItems().setAll(lista);
            vendas.setText("Vendas: " + resumoAtual.quantidadeVendas());
            faturamentoBruto.setText("Vendas brutas: " + MOEDA.format(resumoAtual.faturamentoBruto()));
            devolucoes.setText("Devoluções (" + resumoAtual.quantidadeDevolucoes() + "): −" + MOEDA.format(resumoAtual.totalDevolvido()));
            faturamentoLiquido.setText("Faturamento líquido: " + MOEDA.format(resumoAtual.faturamentoLiquido()));
            descontos.setText("Descontos: " + MOEDA.format(resumoAtual.descontos())); ticket.setText("Ticket médio: " + MOEDA.format(resumoAtual.ticketMedio()));
            lucro.setText("Lucro estimado: " + MOEDA.format(resumoAtual.lucroEstimado()));
            status.setText("Período: " + de.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " a " + ate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " · " + lista.size() + " lançamento(s), por data/hora do movimento");
            exportar.setDisable(false); consultar.setDisable(false);
        });
        tarefa.setOnFailed(e -> { status.setText("Não foi possível carregar: " + tarefa.getException().getMessage()); consultar.setDisable(false); });
        Thread thread = new Thread(tarefa, "pdv-relatorio"); thread.setDaemon(true); thread.start();
    }
    private void exportarPdf() {
        if (resumoAtual == null) return;
        FileChooser chooser = new FileChooser(); chooser.setTitle("Salvar relatório de vendas");
        chooser.setInitialFileName("relatorio-vendas-devolucoes-" + inicio() + ".pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF", "*.pdf"));
        File arquivo = chooser.showSaveDialog(getScene().getWindow()); if (arquivo == null) return;
        try { service.exportarPdf(resumoAtual, movimentosAtuais, arquivo.toPath()); status.setText("PDF salvo em: " + arquivo.getAbsolutePath()); }
        catch (Exception ex) { new Alert(Alert.AlertType.ERROR, "Falha ao gerar PDF: " + ex.getMessage(), ButtonType.OK).showAndWait(); }
    }
}
