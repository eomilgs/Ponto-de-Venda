
package br.com.pdv.view;

import br.com.pdv.dao.ProdutoDAO;
import br.com.pdv.model.Produto;
import br.com.pdv.model.ItemVenda;
import br.com.pdv.model.Venda;
import br.com.pdv.model.Pagamento;
import br.com.pdv.service.VendaService;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class VendasView extends BorderPane {

    private final ProdutoDAO produtoDAO = new ProdutoDAO();
    private final VendaService vendaService = new VendaService();

    private final ObservableList<ItemVenda> itens =
            FXCollections.observableArrayList();

    private final FlowPane painelProdutos = new FlowPane(12, 12);
    private final TableView<ItemVenda> tabelaCarrinho = new TableView<>();

    private final TextField busca = new TextField();
    private final TextField campoDesconto = new TextField("0");
    private final TextField campoRecebido = new TextField();
    private final TextField campoParcelas = new TextField("1");
    private final VBox camposPagamento = new VBox(8);

    private final ComboBox<String> formaPagamento = new ComboBox<>();

    private final Label labelSubtotal = new Label("R$ 0,00");
    private final Label labelTotal = new Label("R$ 0,00");
    private final Label labelTroco = new Label("R$ 0,00");
    private final Label status = new Label(" ");

    private final NumberFormat moeda =
            NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));

    public VendasView() {

        setStyle("-fx-background-color: #f4f7f2;");

        Label titulo = new Label("Vendas");
        titulo.setFont(Font.font("System", FontWeight.BOLD, 25));
        titulo.setStyle("-fx-text-fill:#203027;");

        Label subtitulo = new Label(
                "Selecione os produtos, monte o carrinho e finalize a venda."
        );
        subtitulo.setStyle("-fx-text-fill:#6c786e;");

        VBox cabecalho = new VBox(5, titulo, subtitulo);
        cabecalho.setPadding(new Insets(24, 24, 12, 24));

        setTop(cabecalho);

        configurarProdutos();
        configurarCarrinho();
        configurarPagamento();

        carregarProdutos();

        busca.textProperty().addListener((obs, antigo, novo) ->
                carregarProdutos()
        );
    }

    private void configurarProdutos() {

        busca.setPromptText("Buscar produto por nome ou código...");
        busca.setPrefHeight(40);

        painelProdutos.setPadding(new Insets(12));

        ScrollPane scroll = new ScrollPane(painelProdutos);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #f4f7f2; -fx-background-color: transparent;");

        VBox esquerda = new VBox(12);
        esquerda.setPadding(new Insets(12, 12, 12, 24));

        Label titulo = new Label("Produtos disponíveis");
        titulo.setFont(Font.font("System", FontWeight.BOLD, 17));

        esquerda.getChildren().addAll(titulo, busca, scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        configurarCarrinho();

        VBox direita = criarPainelCarrinho();

        HBox principal = new HBox(16, esquerda, direita);
        HBox.setHgrow(esquerda, Priority.ALWAYS);

        esquerda.setPrefWidth(650);
        direita.setPrefWidth(430);

        principal.setPadding(new Insets(0, 24, 24, 0));

        setCenter(principal);
    }

    private void carregarProdutos() {

        painelProdutos.getChildren().clear();

        try {

            List<Produto> produtos =
                    produtoDAO.pesquisar(busca.getText(), "");

            for (Produto produto : produtos) {

                if (!produto.isAtivo()) {
                    continue;
                }

                painelProdutos.getChildren().add(
                        criarCartaoProduto(produto)
                );
            }

            if (painelProdutos.getChildren().isEmpty()) {
                painelProdutos.getChildren().add(
                        new Label("Nenhum produto encontrado.")
                );
            }

        } catch (SQLException e) {

            mostrarErro("Erro ao carregar produtos: " + e.getMessage());
        }
    }

    private VBox criarCartaoProduto(Produto produto) {

        VBox cartao = new VBox(8);

        cartao.setPadding(new Insets(14));
        cartao.setPrefWidth(190);
        cartao.setStyle(
                "-fx-background-color:white;" +
                        "-fx-background-radius:10;" +
                        "-fx-border-color:#e3e9df;" +
                        "-fx-border-radius:10;"
        );

        Label nome = new Label(produto.getNome());
        nome.setWrapText(true);
        nome.setFont(Font.font("System", FontWeight.BOLD, 14));

        Label codigo = new Label("Código: " + produto.getCodigo());
        codigo.setStyle("-fx-text-fill:#718071;");

        Label preco = new Label(moeda.format(produto.getPreco()));
        preco.setFont(Font.font("System", FontWeight.BOLD, 16));
        preco.setStyle("-fx-text-fill:#334d24;");

        Label estoque = new Label(
                "Estoque: " + produto.getQuantidade()
        );

        Button adicionar = new Button("+ Adicionar");
        adicionar.setMaxWidth(Double.MAX_VALUE);
        adicionar.setStyle(botaoVerde());

        adicionar.setDisable(produto.getQuantidade() <= 0);

        adicionar.setOnAction(e -> adicionarProduto(produto));

        cartao.getChildren().addAll(
                nome, codigo, preco, estoque, adicionar
        );

        return cartao;
    }

    private void configurarCarrinho() {

        TableColumn<ItemVenda, String> colunaNome =
                new TableColumn<>("Produto");

        colunaNome.setCellValueFactory(
                new PropertyValueFactory<>("nomeProduto")
        );

        TableColumn<ItemVenda, Integer> colunaQuantidade =
                new TableColumn<>("Qtd.");

        colunaQuantidade.setCellValueFactory(
                new PropertyValueFactory<>("quantidade")
        );

        TableColumn<ItemVenda, Double> colunaPreco =
                new TableColumn<>("Preço");

        colunaPreco.setCellValueFactory(
                new PropertyValueFactory<>("precoUnitario")
        );

        TableColumn<ItemVenda, Double> colunaSubtotal =
                new TableColumn<>("Subtotal");

        colunaSubtotal.setCellValueFactory(
                new PropertyValueFactory<>("subtotal")
        );

        tabelaCarrinho.getColumns().setAll(
                colunaNome,
                colunaQuantidade,
                colunaPreco,
                colunaSubtotal
        );

        tabelaCarrinho.setItems(itens);
        tabelaCarrinho.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        tabelaCarrinho.setPlaceholder(
                new Label("Seu carrinho está vazio.")
        );
    }

    private VBox criarPainelCarrinho() {

        VBox painel = new VBox(12);

        painel.setPadding(new Insets(18));
        painel.setStyle(
                "-fx-background-color:white;" +
                        "-fx-background-radius:10;" +
                        "-fx-border-color:#e3e9df;" +
                        "-fx-border-radius:10;"
        );

        Label titulo = new Label("Carrinho");
        titulo.setFont(Font.font("System", FontWeight.BOLD, 18));

        Button aumentar = new Button("+ Quantidade");
        Button diminuir = new Button("- Quantidade");
        Button remover = new Button("Remover item");

        aumentar.setOnAction(e -> alterarQuantidade(1));
        diminuir.setOnAction(e -> alterarQuantidade(-1));
        remover.setOnAction(e -> removerItem());

        HBox botoes = new HBox(8, aumentar, diminuir, remover);

        aumentar.setStyle(botaoVerde());
        diminuir.setStyle(botaoVerde());
        remover.setStyle(
                "-fx-background-color:#f4dada;" +
                        "-fx-text-fill:#8b2525;" +
                        "-fx-background-radius:7;"
        );

        VBox.setVgrow(tabelaCarrinho, Priority.ALWAYS);

        painel.getChildren().addAll(
                titulo,
                tabelaCarrinho,
                botoes,
                new Separator(),
                labelTitulo("Subtotal"),
                labelSubtotal,
                labelTitulo("Desconto"),
                campoDesconto,
                labelTitulo("Total"),
                labelTotal,
                new Separator(),
                labelTitulo("Forma de pagamento"),
                formaPagamento,
                camposPagamento,
                status,
                criarBotaoFinalizar()
        );

        return painel;
    }

    private void configurarPagamento() {

        formaPagamento.setItems(
                FXCollections.observableArrayList(
                        "DINHEIRO",
                        "PIX",
                        "DEBITO",
                        "CREDITO"
                )
        );

        formaPagamento.setValue("DINHEIRO");
        formaPagamento.setMaxWidth(Double.MAX_VALUE);

        campoRecebido.setPromptText("Valor recebido");
        campoParcelas.setPromptText("Número de parcelas");
        campoParcelas.setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches("\\d{0,2}") ? change : null));

        campoDesconto.textProperty().addListener(
                (obs, antigo, novo) -> atualizarTotais()
        );

        campoRecebido.textProperty().addListener(
                (obs, antigo, novo) -> atualizarTotais()
        );

        formaPagamento.setOnAction(e -> atualizarCamposPagamento());
        atualizarCamposPagamento();
    }

    private void atualizarCamposPagamento() {
        camposPagamento.getChildren().clear();
        String forma = formaPagamento.getValue();

        if ("DINHEIRO".equals(forma)) {
            camposPagamento.getChildren().addAll(labelTitulo("Valor recebido"), campoRecebido,
                    labelTitulo("Troco"), labelTroco);
        } else if ("CREDITO".equals(forma)) {
            camposPagamento.getChildren().addAll(
                    labelTitulo("Quantidade de parcelas (1 a 24)"),
                    campoParcelas
            );
        }

        camposPagamento.setVisible(!camposPagamento.getChildren().isEmpty());
        camposPagamento.setManaged(!camposPagamento.getChildren().isEmpty());
        atualizarTotais();
    }

    private Label labelTitulo(String texto) {

        Label label = new Label(texto);
        label.setFont(Font.font("System", FontWeight.BOLD, 13));

        return label;
    }

    private Button criarBotaoFinalizar() {

        Button finalizar = new Button("FINALIZAR VENDA");

        finalizar.setMaxWidth(Double.MAX_VALUE);
        finalizar.setPrefHeight(45);
        finalizar.setStyle(botaoVerde());

        finalizar.setOnAction(e -> finalizarVenda());

        return finalizar;
    }

    private void adicionarProduto(Produto produto) {

        int quantidadeNoCarrinho = 0;

        for (ItemVenda item : itens) {
            if (item.getProdutoId() != null &&
                    item.getProdutoId() == produto.getId()) {
                quantidadeNoCarrinho += item.getQuantidade();
            }
        }

        if (quantidadeNoCarrinho >= produto.getQuantidade()) {
            mostrarErro("Estoque insuficiente para esse produto!");
            return;
        }

        for (ItemVenda item : itens) {

            if (item.getProdutoId() != null &&
                    item.getProdutoId() == produto.getId()) {

                item.setQuantidade(item.getQuantidade() + 1);

                tabelaCarrinho.refresh();
                atualizarTotais();
                return;
            }
        }

        ItemVenda item = new ItemVenda();

        item.setProdutoId(produto.getId());
        item.setNomeProduto(produto.getNome());
        item.setQuantidade(1);
        item.setPrecoUnitario(produto.getPreco());
        item.setCustoUnitario(produto.getPrecoCusto());

        itens.add(item);

        atualizarTotais();
    }

    private void alterarQuantidade(int variacao) {

        ItemVenda selecionado =
                tabelaCarrinho.getSelectionModel().getSelectedItem();

        if (selecionado == null) {
            mostrarErro("Selecione um produto do carrinho.");
            return;
        }

        int novaQuantidade = selecionado.getQuantidade() + variacao;

        if (novaQuantidade <= 0) {
            itens.remove(selecionado);
        } else {

            try {

                Produto produto = produtoDAO.listarAtivos()
                        .stream()
                        .filter(p -> p.getId() == selecionado.getProdutoId())
                        .findFirst()
                        .orElse(null);

                if (produto == null || novaQuantidade > produto.getQuantidade()) {
                    mostrarErro("Quantidade maior que o estoque disponível!");
                    return;
                }

                selecionado.setQuantidade(novaQuantidade);
            } catch (SQLException e) {
                mostrarErro("Erro ao consultar estoque: " + e.getMessage());
                return;
            }
        }

        tabelaCarrinho.refresh();
        atualizarTotais();
    }

    private void removerItem() {

        ItemVenda selecionado =
                tabelaCarrinho.getSelectionModel().getSelectedItem();

        if (selecionado == null) {
            mostrarErro("Selecione um produto do carrinho.");
            return;
        }

        itens.remove(selecionado);
        atualizarTotais();
    }

    private double calcularSubtotal() {

        double subtotal = 0;

        for (ItemVenda item : itens) {
            subtotal += item.getSubtotal();
        }

        return Math.round(subtotal * 100.0) / 100.0;
    }

    private double lerDesconto() {

        try {
            String valor = campoDesconto.getText().trim();

            if (valor.isEmpty()) {
                return 0;
            }

            return converterValor(valor);

        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private double converterValor(String valor) {

        return Double.parseDouble(
                valor.trim().replace(".", "").replace(",", ".")
        );
    }

    private double calcularTotal() {

        double desconto = lerDesconto();

        if (desconto < 0 || desconto > calcularSubtotal()) {
            return 0;
        }

        return Math.round(
                (calcularSubtotal() - desconto) * 100.0
        ) / 100.0;
    }

    private void atualizarTotais() {

        double subtotal = calcularSubtotal();
        double total = calcularTotal();

        labelSubtotal.setText(moeda.format(subtotal));
        labelTotal.setText(moeda.format(total));

        try {

            if ("DINHEIRO".equals(formaPagamento.getValue())) {

                double recebido = campoRecebido.getText().isBlank()
                        ? 0
                        : converterValor(campoRecebido.getText());

                labelTroco.setText(
                        moeda.format(Math.max(0, recebido - total))
                );

            } else {
                labelTroco.setText(moeda.format(0));
            }

        } catch (NumberFormatException e) {
            labelTroco.setText(moeda.format(0));
        }
    }

    private void finalizarVenda() {

        if (itens.isEmpty()) {
            mostrarErro("Adicione produtos ao carrinho.");
            return;
        }

        double desconto = lerDesconto();

        if (desconto < 0 || desconto > calcularSubtotal()) {
            mostrarErro("Informe um desconto válido.");
            return;
        }

        double total = calcularTotal();

        String forma = formaPagamento.getValue();

        if (forma == null) {
            mostrarErro("Selecione uma forma de pagamento.");
            return;
        }

        double recebido;
        int parcelas = 1;

        try {

            if ("DINHEIRO".equals(forma)) {

                recebido = converterValor(campoRecebido.getText());

            } else {

                recebido = total;
                if ("CREDITO".equals(forma)) {
                    parcelas = Integer.parseInt(campoParcelas.getText());
                    if (parcelas < 1 || parcelas > 24) {
                        throw new IllegalArgumentException("As parcelas devem estar entre 1 e 24.");
                    }
                }
            }

        } catch (Exception e) {
            mostrarErro("CREDITO".equals(forma)
                    ? "Informe de 1 a 24 parcelas."
                    : "Informe um valor recebido válido.");
            return;
        }

        Venda venda = new Venda();
        venda.setDesconto(desconto);

        Pagamento pagamento = new Pagamento();

        pagamento.setFormaPagamento(forma);
        pagamento.setValor(total);
        pagamento.setValorRecebido(recebido);
        pagamento.setParcelas(parcelas);

        boolean sucesso = vendaService.finalizarVenda(
                venda,
                List.copyOf(itens),
                pagamento
        );

        if (sucesso) {

            Alert alerta = new Alert(Alert.AlertType.INFORMATION);
            alerta.setTitle("Venda finalizada");
            alerta.setHeaderText("Venda realizada com sucesso!");
            alerta.setContentText(
                    "Total: " + moeda.format(total) +
                            "\nTroco: " + moeda.format(pagamento.getTroco())
            );
            alerta.showAndWait();

            itens.clear();
            campoDesconto.setText("0");
            campoRecebido.clear();
            campoParcelas.setText("1");
            status.setText("Venda finalizada com sucesso!");

            carregarProdutos();
            atualizarTotais();

        } else {

            mostrarErro("Não foi possível finalizar a venda. Confira os dados e o console.");
        }
    }

    private String botaoVerde() {

        return "-fx-background-color:#c5f35d;" +
                "-fx-text-fill:#182317;" +
                "-fx-font-weight:bold;" +
                "-fx-background-radius:7;" +
                "-fx-padding:9 12;";
    }

    private void mostrarErro(String mensagem) {

        Alert alerta = new Alert(Alert.AlertType.ERROR);
        alerta.setTitle("Atenção");
        alerta.setHeaderText(null);
        alerta.setContentText(mensagem);
        alerta.showAndWait();
    }
}
