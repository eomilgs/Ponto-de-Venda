
package br.com.pdv.view;

import br.com.pdv.dao.ProdutoDAO;
import br.com.pdv.model.Produto;
import br.com.pdv.model.ItemVenda;
import br.com.pdv.model.Venda;
import br.com.pdv.model.Pagamento;
import br.com.pdv.service.VendaService;
import br.com.pdv.service.CaixaService;
import br.com.pdv.model.Caixa;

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
import java.util.ArrayList;
import java.util.Locale;

public class VendasView extends BorderPane {

    private final ProdutoDAO produtoDAO = new ProdutoDAO();
    private final VendaService vendaService = new VendaService();
    private final CaixaService caixaService = new CaixaService();

    private final ObservableList<ItemVenda> itens =
            FXCollections.observableArrayList();

    private final FlowPane painelProdutos = new FlowPane(12, 12);
    private final TableView<ItemVenda> tabelaCarrinho = new TableView<>();

    private final TextField busca = new TextField();
    private final TextField campoDesconto = new TextField("0");
    private final TextField campoRecebido = new TextField();
    private final TextField campoParcelas = new TextField("1");
    private final VBox camposPagamento = new VBox(8);
    private List<Pagamento> pagamentosDivididos;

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

        TableColumn<ItemVenda, Void> colunaAcoes = new TableColumn<>("Ações");
        colunaAcoes.setPrefWidth(112);
        colunaAcoes.setCellFactory(coluna -> new TableCell<>() {
            private final Button diminuir = new Button("−");
            private final Button aumentar = new Button("+");
            private final Button remover = new Button("×");
            private final HBox controles = new HBox(4, diminuir, aumentar, remover);
            {
                diminuir.setOnAction(e -> alterarQuantidade(getTableRow().getItem(), -1));
                aumentar.setOnAction(e -> alterarQuantidade(getTableRow().getItem(), 1));
                remover.setOnAction(e -> removerItem(getTableRow().getItem()));
                remover.setStyle("-fx-text-fill:#8b2525;-fx-background-color:#f4dada;");
            }
            @Override protected void updateItem(Void valor, boolean vazio) {
                super.updateItem(valor, vazio);
                setGraphic(vazio ? null : controles);
            }
        });

        tabelaCarrinho.getColumns().setAll(
                colunaNome,
                colunaQuantidade,
                colunaPreco,
                colunaSubtotal,
                colunaAcoes
        );

        tabelaCarrinho.setItems(itens);
        tabelaCarrinho.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );
        tabelaCarrinho.setPrefHeight(210);
        tabelaCarrinho.setMinHeight(155);

        tabelaCarrinho.setPlaceholder(
                new Label("Seu carrinho está vazio.")
        );
    }

    private VBox criarPainelCarrinho() {

        VBox painel = new VBox(8);

        painel.setPadding(new Insets(12));
        painel.setStyle(
                "-fx-background-color:white;" +
                        "-fx-background-radius:10;" +
                        "-fx-border-color:#e3e9df;" +
                        "-fx-border-radius:10;"
        );

        Label titulo = new Label("Carrinho");
        titulo.setFont(Font.font("System", FontWeight.BOLD, 18));

        VBox.setVgrow(tabelaCarrinho, Priority.ALWAYS);

        HBox linhaFormaPagamento = linhaCampo("Forma de pagamento", formaPagamento);

        painel.getChildren().addAll(
                titulo,
                tabelaCarrinho,
                new Separator(),
                linhaResumo("Subtotal", labelSubtotal),
                linhaCampo("Desconto", campoDesconto),
                linhaResumo("Total", labelTotal),
                new Separator(),
                linhaFormaPagamento,
                camposPagamento,
                status,
                criarBotaoFinalizar()
        );

        return painel;
    }

    private HBox linhaResumo(String titulo, Label valor) {
        Label rotulo = labelTitulo(titulo);
        HBox linha = new HBox(10, rotulo, valor);
        linha.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(rotulo, Priority.ALWAYS);
        if ("Total".equals(titulo)) valor.setFont(Font.font("System", FontWeight.BOLD, 17));
        return linha;
    }

    private HBox linhaCampo(String titulo, Control controle) {
        Label rotulo = labelTitulo(titulo);
        rotulo.setMinWidth(135);
        HBox linha = new HBox(10, rotulo, controle);
        linha.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox.setHgrow(controle, Priority.ALWAYS);
        return linha;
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

        if (pagamentosDivididos != null) {
            String resumo = pagamentosDivididos.stream()
                    .map(p -> p.getFormaPagamento() + " " + moeda.format(p.getValor()))
                    .reduce((a, b) -> a + " + " + b).orElse("");
            Label divisao = new Label("Dividido: " + resumo);
            divisao.setWrapText(true);
            Button editar = new Button("Editar divisão");
            editar.setOnAction(e -> abrirDivisaoPagamento());
            Button unico = new Button("Usar pagamento único");
            unico.setOnAction(e -> { pagamentosDivididos = null; atualizarCamposPagamento(); });
            camposPagamento.getChildren().addAll(divisao, editar, unico);
        } else if ("DINHEIRO".equals(forma)) {
            camposPagamento.getChildren().addAll(
                    linhaCampo("Valor recebido", campoRecebido),
                    linhaResumo("Troco", labelTroco)
            );
        } else if ("CREDITO".equals(forma)) {
            camposPagamento.getChildren().add(
                    linhaCampo("Parcelas (1 a 24)", campoParcelas)
            );
        }

        if (pagamentosDivididos == null) {
            Button dividir = new Button("Dividir pagamento entre formas");
            dividir.setOnAction(e -> abrirDivisaoPagamento());
            camposPagamento.getChildren().add(dividir);
        }

        camposPagamento.setVisible(!camposPagamento.getChildren().isEmpty());
        camposPagamento.setManaged(!camposPagamento.getChildren().isEmpty());
        atualizarTotais();
    }

    private void abrirDivisaoPagamento() {
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Pagamento dividido");
        dialogo.setHeaderText("Distribua o total entre duas ou mais formas. Em pagamento dividido, informe o valor exato por forma; não há troco.");
        ButtonType salvar = new ButtonType("Aplicar divisão", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(salvar, ButtonType.CANCEL);
        GridPane grade = new GridPane(); grade.setHgap(8); grade.setVgap(8);
        grade.addRow(0, new Label("Forma"), new Label("Valor (R$)"), new Label("Parcelas no crédito"));
        List<ComboBox<String>> formas = new ArrayList<>();
        List<TextField> valores = new ArrayList<>();
        List<TextField> parcelamentos = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            ComboBox<String> forma = new ComboBox<>(); forma.getItems().addAll("DINHEIRO", "PIX", "DEBITO", "CREDITO"); forma.setPromptText("Selecione");
            TextField valor = new TextField(); valor.setPromptText("0,00");
            TextField parcelas = new TextField("1"); parcelas.setPrefWidth(80); parcelas.setDisable(true);
            forma.setOnAction(e -> parcelas.setDisable(!"CREDITO".equals(forma.getValue())));
            formas.add(forma); valores.add(valor); parcelamentos.add(parcelas);
            grade.addRow(i + 1, forma, valor, parcelas);
        }
        Label totalAlvo = new Label("Total da venda: " + moeda.format(calcularTotal()));
        grade.add(totalAlvo, 0, 5, 3, 1); dialogo.getDialogPane().setContent(grade);
        dialogo.showAndWait().filter(salvar::equals).ifPresent(bt -> {
            try {
                List<Pagamento> novos = new ArrayList<>();
                java.util.Set<String> usados = new java.util.HashSet<>();
                double soma = 0;
                for (int i = 0; i < formas.size(); i++) {
                    String forma = formas.get(i).getValue();
                    if (forma == null) continue;
                    if (!usados.add(forma)) throw new IllegalArgumentException("Use cada forma de pagamento uma vez na divisão.");
                    double valor = converterValor(valores.get(i).getText());
                    if (!Double.isFinite(valor) || valor <= 0) throw new IllegalArgumentException("Cada valor da divisão deve ser maior que zero.");
                    int parcelas = "CREDITO".equals(forma) ? Integer.parseInt(parcelamentos.get(i).getText()) : 1;
                    if (parcelas < 1 || parcelas > 24) throw new IllegalArgumentException("As parcelas do crédito devem estar entre 1 e 24.");
                    Pagamento p = new Pagamento(); p.setFormaPagamento(forma); p.setValor(valor); p.setValorRecebido(valor); p.setParcelas(parcelas);
                    novos.add(p); soma += valor;
                }
                if (novos.size() < 2) throw new IllegalArgumentException("Selecione pelo menos duas formas de pagamento.");
                if (Math.round(soma * 100) != Math.round(calcularTotal() * 100)) throw new IllegalArgumentException("A soma dos pagamentos precisa ser igual ao total da venda (" + moeda.format(calcularTotal()) + ").");
                pagamentosDivididos = novos;
                atualizarCamposPagamento();
            } catch (Exception ex) { mostrarErro("Divisão não aplicada: " + ex.getMessage()); }
        });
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

    private void alterarQuantidade(ItemVenda selecionado, int variacao) {
        if (selecionado == null) return;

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

    private void removerItem(ItemVenda selecionado) {
        if (selecionado == null) return;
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

        List<Pagamento> pagamentos;
        if (pagamentosDivididos != null) {
            pagamentos = List.copyOf(pagamentosDivididos);
            double soma = pagamentos.stream().mapToDouble(Pagamento::getValor).sum();
            if (Math.round(soma * 100) != Math.round(total * 100)) {
                mostrarErro("A divisão foi feita para outro total. Atualize a divisão antes de finalizar.");
                return;
            }
        } else {
            String forma = formaPagamento.getValue();
            if (forma == null) {
                mostrarErro("Selecione uma forma de pagamento.");
                return;
            }
            try {
                double recebido = "DINHEIRO".equals(forma) ? converterValor(campoRecebido.getText()) : total;
                int parcelas = "CREDITO".equals(forma) ? Integer.parseInt(campoParcelas.getText()) : 1;
                if (parcelas < 1 || parcelas > 24) throw new IllegalArgumentException("As parcelas devem estar entre 1 e 24.");
                Pagamento pagamento = new Pagamento();
                pagamento.setFormaPagamento(forma); pagamento.setValor(total);
                pagamento.setValorRecebido(recebido); pagamento.setParcelas(parcelas);
                pagamentos = List.of(pagamento);
            } catch (Exception e) {
                mostrarErro("Informe um recebimento válido e, no crédito, de 1 a 24 parcelas.");
                return;
            }
        }

        Caixa caixaAberto;
        try {
            caixaAberto = caixaService.caixaAberto();
        } catch (SQLException e) {
            mostrarErro("Não foi possível consultar o caixa: " + e.getMessage());
            return;
        }
        if (caixaAberto == null) {
            mostrarErro("Abra o caixa antes de registrar uma venda.");
            return;
        }

        Venda venda = new Venda();
        venda.setCaixaId(caixaAberto.id());
        venda.setDesconto(desconto);

        boolean sucesso = vendaService.finalizarVenda(
                venda,
                List.copyOf(itens),
                pagamentos
        );

        if (sucesso) {

            Alert alerta = new Alert(Alert.AlertType.INFORMATION);
            alerta.setTitle("Venda finalizada");
            alerta.setHeaderText("Venda realizada com sucesso!");
            alerta.setContentText(
                    "Venda nº " + venda.getId() +
                            "\nTotal: " + moeda.format(total) +
                            "\nTroco: " + moeda.format(pagamentos.stream().mapToDouble(Pagamento::getTroco).sum())
            );
            alerta.showAndWait();

            itens.clear();
            campoDesconto.setText("0");
            campoRecebido.clear();
            campoParcelas.setText("1");
            pagamentosDivididos = null;
            atualizarCamposPagamento();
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
