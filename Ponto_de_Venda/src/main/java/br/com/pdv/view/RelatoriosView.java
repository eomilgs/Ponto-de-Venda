package br.com.pdv.view;

import br.com.pdv.model.ResumoVendas;
import br.com.pdv.model.VendaRelatorio;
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
    private final Label faturamento = new Label("Faturamento: —");
    private final Label descontos = new Label("Descontos: —");
    private final Label ticket = new Label("Ticket médio: —");
    private final Label lucro = new Label("Lucro estimado: —");
    private final Label status = new Label("Selecione um período e atualize.");
    private final TableView<VendaRelatorio> tabela = new TableView<>();
    private ResumoVendas resumoAtual;
    private List<VendaRelatorio> vendasAtuais = List.of();
    private static final NumberFormat MOEDA = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));

    public RelatoriosView() {
        periodo.getItems().addAll("Diário", "Mensal", "Anual"); periodo.setValue("Diário");
        periodo.setOnAction(e -> atualizar()); data.setOnAction(e -> atualizar());
        HBox filtros = new HBox(10, new Label("Período:"), periodo, new Label("Data de referência:"), data, consultar, exportar);
        filtros.setPadding(new Insets(16)); filtros.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        consultar.setOnAction(e -> atualizar()); exportar.setOnAction(e -> exportarPdf());
        exportar.setDisable(true);
        VBox resumo = new VBox(8, new Label("Resumo do período"), new HBox(24, vendas, faturamento, descontos), new HBox(24, ticket, lucro));
        resumo.setPadding(new Insets(0, 16, 12, 16));
        configurarTabela();
        setTop(new VBox(filtros, resumo)); setCenter(tabela);
        BorderPane.setMargin(tabela, new Insets(0, 16, 8, 16));
        status.setPadding(new Insets(8, 16, 12, 16)); setBottom(status);
        atualizar();
    }

    private void configurarTabela() {
        tabela.setPlaceholder(new Label("Nenhuma venda finalizada neste período."));
        tabela.getColumns().add(coluna("Venda", v -> "#" + v.id(), 80));
        tabela.getColumns().add(coluna("Data e hora", v -> v.dataHora().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), 170));
        tabela.getColumns().add(coluna("Pagamento", VendaRelatorio::pagamento, 150));
        tabela.getColumns().add(coluna("Total", v -> MOEDA.format(v.total()), 150));
        tabela.getColumns().add(coluna("Lucro estimado", v -> MOEDA.format(v.lucroEstimado()), 170));
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }
    private TableColumn<VendaRelatorio, String> coluna(String titulo, java.util.function.Function<VendaRelatorio,String> valor, double largura) {
        TableColumn<VendaRelatorio,String> c = new TableColumn<>(titulo); c.setPrefWidth(largura);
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
            @SuppressWarnings("unchecked") List<VendaRelatorio> lista = (List<VendaRelatorio>) tarefa.getValue()[1];
            vendasAtuais = lista; tabela.getItems().setAll(lista);
            vendas.setText("Vendas: " + resumoAtual.quantidadeVendas()); faturamento.setText("Faturamento: " + MOEDA.format(resumoAtual.faturamento()));
            descontos.setText("Descontos: " + MOEDA.format(resumoAtual.descontos())); ticket.setText("Ticket médio: " + MOEDA.format(resumoAtual.ticketMedio()));
            lucro.setText("Lucro estimado: " + MOEDA.format(resumoAtual.lucroEstimado()));
            status.setText("Período: " + de.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " a " + ate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + " · " + lista.size() + " venda(s)");
            exportar.setDisable(false); consultar.setDisable(false);
        });
        tarefa.setOnFailed(e -> { status.setText("Não foi possível carregar: " + tarefa.getException().getMessage()); consultar.setDisable(false); });
        Thread thread = new Thread(tarefa, "pdv-relatorio"); thread.setDaemon(true); thread.start();
    }
    private void exportarPdf() {
        if (resumoAtual == null) return;
        FileChooser chooser = new FileChooser(); chooser.setTitle("Salvar relatório de vendas");
        chooser.setInitialFileName("relatorio-vendas-" + inicio() + ".pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF", "*.pdf"));
        File arquivo = chooser.showSaveDialog(getScene().getWindow()); if (arquivo == null) return;
        try { service.exportarPdf(resumoAtual, vendasAtuais, arquivo.toPath()); status.setText("PDF salvo em: " + arquivo.getAbsolutePath()); }
        catch (Exception ex) { new Alert(Alert.AlertType.ERROR, "Falha ao gerar PDF: " + ex.getMessage(), ButtonType.OK).showAndWait(); }
    }
}
