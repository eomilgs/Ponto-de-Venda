package br.com.pdv.view;

import br.com.pdv.model.LinhaDevolucao;
import br.com.pdv.model.ResultadoDevolucao;
import br.com.pdv.model.Venda;
import br.com.pdv.service.DevolucaoService;
import br.com.pdv.service.CaixaService;
import br.com.pdv.model.Caixa;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class DevolucoesView extends BorderPane {
    private final DevolucaoService service = new DevolucaoService();
    private final CaixaService caixaService = new CaixaService();
    private final NumberFormat moeda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
    private final TextField campoVenda = new TextField();
    private final Button buscar = new Button("Buscar venda");
    private final Label resumo = new Label("Informe o número da venda para consultar os itens devolvíveis.");
    private final TableView<LinhaDevolucao> tabela = new TableView<>();
    private final TextArea motivo = new TextArea();
    private final ComboBox<String> formaReembolso = new ComboBox<>();
    private final Button registrar = new Button("Registrar devolução");
    private Venda vendaAtual;

    public DevolucoesView() {
        setPadding(new Insets(24));
        setStyle("-fx-background-color:#f4f7f2;");
        Label titulo = new Label("Devoluções");
        titulo.setStyle("-fx-font-size:24px;-fx-font-weight:bold;-fx-text-fill:#203027;");
        Label subtitulo = new Label("Informe o número da venda e clique em Buscar. Depois ajuste a quantidade a devolver na tabela; o botão será habilitado.");
        campoVenda.setPromptText("Número da venda"); campoVenda.setPrefWidth(180);
        campoVenda.setTextFormatter(new TextFormatter<>(change -> change.getControlNewText().matches("\\d{0,9}") ? change : null));
        buscar.setOnAction(e -> carregarVenda());
        HBox busca = new HBox(10, new Label("Venda #"), campoVenda, buscar); busca.setAlignment(Pos.CENTER_LEFT);
        VBox topo = new VBox(6, titulo, subtitulo, busca, resumo);
        topo.setPadding(new Insets(0, 0, 14, 0));
        configurarTabela();

        motivo.setPromptText("Motivo da devolução (obrigatório)"); motivo.setPrefRowCount(2); motivo.setWrapText(true);
        formaReembolso.getItems().addAll("DINHEIRO", "PIX", "DEBITO", "CREDITO"); formaReembolso.setValue("DINHEIRO");
        registrar.setStyle("-fx-background-color:#c5f35d;-fx-text-fill:#182317;-fx-font-weight:bold;-fx-background-radius:7;-fx-padding:10 16;");
        registrar.setOnAction(e -> registrarDevolucao()); registrar.setDisable(true);
        HBox fechamento = new HBox(12, new VBox(4, new Label("Motivo"), motivo), new VBox(4, new Label("Forma do reembolso"), formaReembolso), registrar);
        fechamento.setAlignment(Pos.BOTTOM_LEFT); HBox.setHgrow(fechamento.getChildren().get(0), Priority.ALWAYS);
        motivo.setMaxWidth(Double.MAX_VALUE); formaReembolso.setMaxWidth(Double.MAX_VALUE);
        BorderPane.setMargin(tabela, new Insets(0, 0, 14, 0));
        setTop(topo); setCenter(tabela); setBottom(fechamento);
        VBox.setVgrow(tabela, Priority.ALWAYS);
    }

    private void configurarTabela() {
        tabela.setEditable(true);
        tabela.setPlaceholder(new Label("Os itens da venda aparecerão aqui."));
        tabela.getColumns().add(colunaTexto("Produto", LinhaDevolucao::getNomeProduto, 260));
        tabela.getColumns().add(colunaNumero("Qtd. vendida", LinhaDevolucao::getQuantidadeVendida, 105));
        tabela.getColumns().add(colunaNumero("Já devolvida", LinhaDevolucao::getQuantidadeJaDevolvida, 105));
        tabela.getColumns().add(colunaNumero("Disponível", LinhaDevolucao::getQuantidadeDisponivel, 100));
        TableColumn<LinhaDevolucao, Integer> devolver = new TableColumn<>("Qtd. a devolver");
        devolver.setPrefWidth(150);
        devolver.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getQuantidadeDevolver()));
        devolver.setCellFactory(coluna -> new TableCell<>() {
            @Override protected void updateItem(Integer valor, boolean vazio) {
                super.updateItem(valor, vazio);
                if (vazio || getIndex() < 0 || getIndex() >= tabela.getItems().size()) {
                    setGraphic(null);
                    return;
                }
                LinhaDevolucao linha = tabela.getItems().get(getIndex());
                Spinner<Integer> quantidade = new Spinner<>(0, linha.getQuantidadeDisponivel(), linha.getQuantidadeDevolver());
                quantidade.setEditable(true);
                quantidade.setPrefWidth(115);
                quantidade.valueProperty().addListener((obs, anterior, nova) -> {
                    if (nova != null) {
                        linha.setQuantidadeDevolver(nova);
                        atualizarBotaoRegistrar();
                    }
                });
                setGraphic(quantidade);
            }
        });
        tabela.getColumns().add(devolver);
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
    }

    private TableColumn<LinhaDevolucao, String> colunaTexto(String titulo, java.util.function.Function<LinhaDevolucao,String> valor, double largura) {
        TableColumn<LinhaDevolucao,String> coluna = new TableColumn<>(titulo); coluna.setPrefWidth(largura);
        coluna.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(valor.apply(c.getValue()))); return coluna;
    }

    private TableColumn<LinhaDevolucao, Number> colunaNumero(String titulo, java.util.function.ToIntFunction<LinhaDevolucao> valor, double largura) {
        TableColumn<LinhaDevolucao,Number> coluna = new TableColumn<>(titulo); coluna.setPrefWidth(largura);
        coluna.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(valor.applyAsInt(c.getValue()))); return coluna;
    }

    private void carregarVenda() {
        try {
            if (campoVenda.getText().isBlank()) throw new IllegalArgumentException("Informe o número da venda.");
            int id = Integer.parseInt(campoVenda.getText());
            vendaAtual = service.buscarVenda(id);
            if (vendaAtual == null) throw new IllegalArgumentException("Venda não encontrada.");
            if (!"FINALIZADA".equals(vendaAtual.getStatus())) throw new IllegalArgumentException("Somente vendas finalizadas podem receber devoluções.");
            List<LinhaDevolucao> linhas = service.listarItens(id);
            tabela.setItems(FXCollections.observableArrayList(linhas));
            resumo.setText("Venda #" + id + " · " + vendaAtual.getDataHora() + " · total original " + moeda.format(vendaAtual.getTotal()) + " · pagamento " + vendaAtual.getFormaPagamento());
            atualizarBotaoRegistrar();
        } catch (SQLException | IllegalArgumentException ex) {
            vendaAtual = null; tabela.getItems().clear(); registrar.setDisable(true); erro(ex.getMessage());
        }
    }

    private void atualizarBotaoRegistrar() {
        registrar.setDisable(vendaAtual == null || tabela.getItems().stream().noneMatch(l -> l.getQuantidadeDevolver() > 0));
    }

    private void registrarDevolucao() {
        if (vendaAtual == null) return;
        try {
            List<LinhaDevolucao> linhas = tabela.getItems().stream().filter(l -> l.getQuantidadeDevolver() > 0).toList();
            Caixa caixa = caixaService.caixaAberto();
            if (caixa == null) throw new IllegalArgumentException("Abra um caixa antes de registrar o reembolso.");
            ResultadoDevolucao resultado = service.registrar(vendaAtual.getId(), caixa.id(), linhas, motivo.getText(), formaReembolso.getValue());
            Alert ok = new Alert(Alert.AlertType.INFORMATION,
                    "Devolução #" + resultado.id() + " registrada. Reembolso: " + moeda.format(resultado.valorReembolsado())
                            + " via " + resultado.formaReembolso() + ". O estoque foi atualizado.", ButtonType.OK);
            ok.setHeaderText("Devolução concluída"); ok.showAndWait();
            motivo.clear(); carregarVenda();
        } catch (SQLException | IllegalArgumentException ex) { erro("Não foi possível concluir a devolução: " + ex.getMessage()); }
    }

    private void erro(String mensagem) { new Alert(Alert.AlertType.ERROR, mensagem, ButtonType.OK).showAndWait(); }
}
