package br.com.pdv.view;

import br.com.pdv.dao.ProdutoDAO;
import br.com.pdv.model.Produto;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.util.*;
import java.util.function.UnaryOperator;
import javafx.stage.FileChooser;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class ProdutosView extends BorderPane {
    private final ProdutoDAO dao = new ProdutoDAO();
    private final VBox content = new VBox(16);
    private final TextField busca = new TextField();
    private final ComboBox<String> categoriaFiltro = new ComboBox<>();
    private final TableView<Produto> tabela = new TableView<>();
    private final NumberFormat moeda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
    private final Label status = new Label(" ");
    private final Label contagem = new Label();
    private final Label totalCadastrados = new Label("—");
    private final Label totalDisponiveis = new Label("—");
    private final Label totalCategorias = new Label("—");
    private String estilo = "-fx-background-color: white; -fx-border-color: #e3e9df; -fx-border-radius: 8; -fx-background-radius: 8;";

    public ProdutosView() {
        setStyle("-fx-background-color: #f4f7f2;");
        Label titulo = new Label("Produtos"); titulo.setFont(Font.font("System", FontWeight.BOLD, 25)); titulo.setStyle("-fx-text-fill:#203027;");
        Label subtitulo = new Label("Cadastre produtos e mantenha preços e custos atualizados."); subtitulo.setStyle("-fx-text-fill:#6c786e;");
        Button novo = new Button("＋ Novo produto"); novo.setStyle(botaoVerde()); novo.setOnAction(e -> formulario(null));
        VBox tituloBox = new VBox(5, titulo, subtitulo); HBox cabecalho = new HBox(tituloBox, novo); cabecalho.setAlignment(Pos.CENTER_LEFT); HBox.setHgrow(tituloBox, Priority.ALWAYS);
        HBox cards = new HBox(12, card("Produtos cadastrados", totalCadastrados, "Itens no catálogo"), card("Disponíveis para venda", totalDisponiveis, "Produtos ativos"), card("Categorias", totalCategorias, "Categorias cadastradas"));
        busca.setPromptText("⌕  Buscar por nome ou código do produto"); busca.textProperty().addListener((o,a,b)->carregar()); busca.setPrefHeight(40);
        categoriaFiltro.setPromptText("Todas as categorias"); categoriaFiltro.setPrefWidth(190); categoriaFiltro.setOnAction(e->carregar());
        HBox filtros = new HBox(10,busca,categoriaFiltro,contagem); filtros.setAlignment(Pos.CENTER_LEFT); HBox.setHgrow(busca,Priority.ALWAYS); contagem.setMinWidth(95);
        configurarTabela();
        VBox painel = new VBox(12,filtros,tabela); painel.setPadding(new Insets(18)); painel.setStyle(estilo);
        status.setStyle("-fx-text-fill:#647267;"); content.setPadding(new Insets(24)); content.getChildren().addAll(cabecalho,cards,painel,status);
        setCenter(content); atualizarCategorias(); carregar();
    }
    private String botaoVerde(){return "-fx-background-color:#c5f35d;-fx-text-fill:#182317;-fx-font-weight:bold;-fx-background-radius:7;-fx-padding:10 18;";}
    private VBox card(String titulo,Label valor,String rodape){Label t=new Label(titulo);t.setStyle("-fx-text-fill:#738076;");valor.setFont(Font.font("System",FontWeight.BOLD,21));valor.setStyle("-fx-text-fill:#26362b;");Label r=new Label(rodape);r.setStyle("-fx-text-fill:#879188;-fx-font-size:11px;");VBox b=new VBox(7,t,valor,r);b.setPadding(new Insets(15));b.setStyle(estilo);HBox.setHgrow(b,Priority.ALWAYS);b.setMaxWidth(Double.MAX_VALUE);return b;}    private void configurarTabela(){
        tabela.setPlaceholder(new Label("Nenhum produto encontrado. Use “Novo produto” para cadastrar."));
        tabela.getColumns().add(col("Produto",p->p.getNome()+"\nSKU "+p.getCodigo(),220));
        tabela.getColumns().add(col("Categoria",p->vazio(p.getCategoria()),110));
        tabela.getColumns().add(col("Preço de venda",p->moeda.format(p.getPreco()),120));
        tabela.getColumns().add(col("Custo de compra",p->moeda.format(p.getPrecoCusto()),120));
        tabela.getColumns().add(col("Estoque",p->String.valueOf(p.getQuantidade()),75));
        tabela.getColumns().add(col("Status",p->p.isAtivo()?"Ativo":"Inativo",75));
        TableColumn<Produto,Void> acoes=new TableColumn<>("Ações"); acoes.setPrefWidth(150);
        acoes.setCellFactory(c->new TableCell<>(){final Button ed=new Button("Editar"),in=new Button("Inativar");final HBox box=new HBox(6,ed,in);{ed.setOnAction(e->formulario(getTableView().getItems().get(getIndex())));in.setOnAction(e->inativar(getTableView().getItems().get(getIndex())));}protected void updateItem(Void v,boolean vazio){super.updateItem(v,vazio);setGraphic(vazio?null:box);}});tabela.getColumns().add(acoes);
        tabela.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);tabela.setPrefHeight(390);
    }
    private TableColumn<Produto,String> col(String nome,java.util.function.Function<Produto,String> f,int largura){TableColumn<Produto,String> c=new TableColumn<>(nome);c.setPrefWidth(largura);c.setCellValueFactory(x->new javafx.beans.property.SimpleStringProperty(f.apply(x.getValue())));return c;}
    private String vazio(String s){return s==null||s.isBlank()?"—":s;}
    private void atualizarCategorias(){try{List<String> cats=new ArrayList<>();cats.add("Todas as categorias");cats.addAll(dao.listarCategorias());categoriaFiltro.setItems(FXCollections.observableArrayList(cats));categoriaFiltro.setValue(cats.get(0));}catch(SQLException ex){erro(ex);}}
    private void carregar(){try{String cat=categoriaFiltro.getValue();if(cat==null||cat.equals("Todas as categorias"))cat="";List<Produto> ps=dao.pesquisar(busca.getText(),cat);tabela.setItems(FXCollections.observableArrayList(ps));contagem.setText(ps.size()+" produto(s)");atualizarResumo();}catch(SQLException ex){erro(ex);}}
    private void atualizarResumo() throws SQLException {List<Produto> todos=dao.listarTodos();long ativos=todos.stream().filter(Produto::isAtivo).count();long categorias=todos.stream().map(Produto::getCategoria).filter(c->c!=null&&!c.isBlank()).map(String::trim).map(String::toLowerCase).distinct().count();totalCadastrados.setText(String.valueOf(todos.size()));totalDisponiveis.setText(String.valueOf(ativos));totalCategorias.setText(String.valueOf(categorias));}    private void inativar(Produto p){Alert a=new Alert(Alert.AlertType.CONFIRMATION,"Inativar “"+p.getNome()+"”? O produto deixará de aparecer no catálogo ativo.",ButtonType.CANCEL,ButtonType.OK);a.setHeaderText("Inativar produto");if(a.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK){try{dao.inativar(p.getId());carregar();}catch(SQLException ex){erro(ex);}}}
    private void formulario(Produto original) {
        boolean edicao = original != null;

        final String[] caminhoImagemAtual = {
                edicao ? original.getCaminhoImagem() : null
        };

        Dialog<Produto> dialog = new Dialog<>();
        dialog.setTitle(edicao ? "Editar produto" : "Novo produto");
        dialog.setHeaderText(edicao
                ? "Atualize as informações do produto"
                : "Preencha os dados para adicionar ao catálogo");

        ButtonType salvar = new ButtonType(
                edicao ? "Salvar alterações" : "Salvar produto",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(salvar, ButtonType.CANCEL);

        TextField nome = field();
        TextField codigo = field();
        TextField categoria = field();
        TextField preco = field();
        TextField custo = field();
        TextField quantidade = field();
        TextField minimo = field();
        TextField comprimento = field();
        TextField largura = field();
        TextField altura = field();
        TextField peso = field();

        categoria.setPromptText("Ex.: Comida, Bebida");
        preco.setPromptText("0,00");
        custo.setPromptText("0,00");
        quantidade.setText("0");
        minimo.setText("0");

        if (edicao) {
            nome.setText(original.getNome());
            codigo.setText(original.getCodigo());
            categoria.setText(
                    vazio(original.getCategoria()).equals("—")
                            ? ""
                            : original.getCategoria()
            );

            preco.setText(String.valueOf(original.getPreco()).replace('.', ','));
            custo.setText(String.valueOf(original.getPrecoCusto()).replace('.', ','));
            quantidade.setText(String.valueOf(original.getQuantidade()));
            minimo.setText(String.valueOf(original.getEstoqueMinimo()));

            set(comprimento, original.getComprimento());
            set(largura, original.getLargura());
            set(altura, original.getAltura());
            set(peso, original.getPeso());
        }

        ImageView imagemPreview = new ImageView();
        imagemPreview.setFitWidth(150);
        imagemPreview.setFitHeight(120);
        imagemPreview.setPreserveRatio(true);

        Label textoImagem = new Label("Nenhuma imagem selecionada");
        textoImagem.setStyle("-fx-text-fill:#e3ecdf;");

        Button escolherImagem = new Button("Escolher imagem");

        escolherImagem.setOnAction(e -> {
            FileChooser seletor = new FileChooser();
            seletor.setTitle("Selecionar imagem do produto");

            seletor.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter(
                            "Imagens", "*.png", "*.jpg", "*.jpeg", "*.webp"
                    )
            );

            File arquivo = seletor.showOpenDialog(dialog.getOwner());

            if (arquivo != null) {
                try {
                    caminhoImagemAtual[0] = salvarImagem(arquivo);

                    Image imagem = new Image(arquivo.toURI().toString());
                    imagemPreview.setImage(imagem);
                    textoImagem.setText(arquivo.getName());

                } catch (Exception ex) {
                    erro(ex);
                }
            }
        });

        Label previewNome = new Label();
        previewNome.setFont(Font.font("System", FontWeight.BOLD, 18));

        Label previewPreco = new Label();
        previewPreco.setFont(Font.font("System", FontWeight.BOLD, 25));
        previewPreco.setStyle("-fx-text-fill:#85b82e;");

        Label previewLucro = new Label();
        Label previewEstoque = new Label();

        Runnable atualizar = () -> {
            previewNome.setText(
                    nome.getText().isBlank()
                            ? "Nome do produto"
                            : nome.getText()
            );

            double pv = numero(preco.getText());
            double pc = numero(custo.getText());

            previewPreco.setText(moeda.format(pv));
            previewLucro.setText(
                    "Lucro bruto por unidade: " + moeda.format(pv - pc)
            );

            previewEstoque.setText(
                    "Estoque inicial: "
                            + (quantidade.getText().isBlank()
                            ? "0"
                            : quantidade.getText())
                            + " unidade(s)"
            );
        };

        for (TextField f : List.of(nome, preco, custo, quantidade)) {
            f.textProperty().addListener((o, a, b) -> atualizar.run());
        }

        atualizar.run();

        VBox previa = new VBox(
                12,
                new Label("PRÉVIA DO PRODUTO"),
                imagemPreview,
                textoImagem,
                escolherImagem,
                previewNome,
                previewPreco,
                previewEstoque,
                new Separator(),
                previewLucro
        );

        if (edicao
                && caminhoImagemAtual[0] != null
                && !caminhoImagemAtual[0].isBlank()) {

            File imagemExistente = new File(caminhoImagemAtual[0]);

            if (imagemExistente.exists()) {
                imagemPreview.setImage(
                        new Image(imagemExistente.toURI().toString())
                );

                textoImagem.setText(imagemExistente.getName());
            }
        }

        previa.setPadding(new Insets(18));
        previa.setPrefWidth(270);
        previa.setStyle(
                "-fx-background-color:#19291f;"
                        + "-fx-background-radius:9;"
                        + "-fx-text-fill:white;"
        );

        previa.getChildren().forEach(n -> {
            if (n instanceof Label l
                    && !l.equals(previewNome)
                    && !l.equals(previewPreco)) {
                l.setStyle("-fx-text-fill:#e3ecdf;");
            }
        });

        GridPane g = new GridPane();
        g.setHgap(12);
        g.setVgap(8);

        int r = 0;

        add(g, r++, "Nome do produto *", nome, 2);
        add(g, r++, "Código / SKU *", codigo, 1);
        add(g, r - 1, "Categoria", categoria, 1, 2);
        add(g, r++, "Preço de venda *", preco, 1);
        add(g, r - 1, "Custo de compra *", custo, 1, 2);
        add(g, r++, "Quantidade inicial *", quantidade, 1);
        add(g, r - 1, "Estoque mínimo", minimo, 1, 2);
        add(g, r++, "Comprimento (cm)", comprimento, 1);
        add(g, r - 1, "Largura (cm)", largura, 1, 2);
        add(g, r++, "Altura (cm)", altura, 1);
        add(g, r - 1, "Peso", peso, 1, 2);

        HBox corpo = new HBox(18, g, previa);
        HBox.setHgrow(g, Priority.ALWAYS);
        g.setMaxWidth(Double.MAX_VALUE);

        dialog.getDialogPane().setContent(corpo);
        dialog.getDialogPane().setPrefWidth(850);

        dialog.setResultConverter(bt -> {
            if (bt != salvar) {
                return null;
            }

            try {
                Produto p = edicao ? original : new Produto();

                p.setNome(nome.getText().trim());
                p.setCodigo(codigo.getText().trim());
                p.setCategoria(categoria.getText().trim());

                p.setPreco(numeroObrigatorio(preco.getText(), "Preço"));
                p.setPrecoCusto(numeroObrigatorio(custo.getText(), "Custo"));

                p.setQuantidade(inteiro(quantidade.getText(), "Quantidade"));
                p.setEstoqueMinimo(inteiro(minimo.getText(), "Estoque mínimo"));

                p.setComprimento(opcional(comprimento.getText()));
                p.setLargura(opcional(largura.getText()));
                p.setAltura(opcional(altura.getText()));
                p.setPeso(opcional(peso.getText()));

                p.setCaminhoImagem(caminhoImagemAtual[0]);
                p.setAtivo(true);

                if (p.getNome().isBlank() || p.getCodigo().isBlank()) {
                    throw new IllegalArgumentException(
                            "Nome e código são obrigatórios."
                    );
                }

                if (p.getPreco() < 0 || p.getPrecoCusto() < 0) {
                    throw new IllegalArgumentException(
                            "Preço e custo não podem ser negativos."
                    );
                }

                return p;

            } catch (Exception ex) {
                erro(ex);
                return null;
            }
        });

        Optional<Produto> resultado = dialog.showAndWait();

        resultado.ifPresent(p -> {
            try {
                if (edicao) {
                    dao.atualizar(p);
                } else {
                    dao.cadastrar(p);
                }

                atualizarCategorias();
                carregar();

            } catch (SQLException ex) {
                erro(ex);
            }
        });
    }
    private String salvarImagem(File arquivo) throws java.io.IOException {

        Path origem = arquivo.toPath().toAbsolutePath().normalize();

        Path pasta = Path.of(
                System.getProperty("user.home"),
                "PontoDeVenda",
                "imagens-produtos"
        );

        Files.createDirectories(pasta);

        if (!Files.isRegularFile(origem)) {
            throw new java.io.IOException(
                    "Imagem original não encontrada: " + origem
            );
        }

        String nomeOriginal = arquivo.getName();
        int ponto = nomeOriginal.lastIndexOf('.');

        String extensao = ponto >= 0
                ? nomeOriginal.substring(ponto)
                : ".png";

        Path destino = pasta.resolve(UUID.randomUUID() + extensao);

        try (java.io.InputStream entrada = Files.newInputStream(origem)) {
            Files.copy(entrada, destino);
        }

        return destino.toAbsolutePath().toString();
    }
    private TextField field(){TextField f=new TextField();f.setPrefHeight(34);return f;}
    private void add(GridPane g,int row,String label,TextField f,int span){add(g,row,label,f,span,1);}
    private void add(GridPane g,int row,String label,TextField f,int span,int col){VBox b=new VBox(4,new Label(label),f);g.add(b,col,row);GridPane.setHgrow(b,Priority.ALWAYS);}
    private double numero(String s){try{return Double.parseDouble(s.trim().replace("R$","").replace(" ","").replace(".","").replace(',','.'));}catch(Exception e){return 0;}}
    private double numeroObrigatorio(String s,String n){if(s.isBlank())throw new IllegalArgumentException(n+" é obrigatório.");return numero(s);}
    private int inteiro(String s,String n){try{int v=Integer.parseInt(s.trim());if(v<0)throw new Exception();return v;}catch(Exception e){throw new IllegalArgumentException(n+" deve ser um número inteiro não negativo.");}}
    private Double opcional(String s){if(s.isBlank())return null;try{double v=Double.parseDouble(s.trim().replace(',','.'));if(v<0)throw new Exception();return v;}catch(Exception e){throw new IllegalArgumentException("Medidas devem ser números não negativos.");}}
    private void set(TextField f,Double n){if(n!=null)f.setText(String.valueOf(n).replace('.',','));}
    private void erro(Exception e) {
        e.printStackTrace();

        String detalhe = e.getMessage();

        if (detalhe == null || detalhe.isBlank()) {
            detalhe = e.getClass().getSimpleName();
        }

        new Alert(
                Alert.AlertType.ERROR,
                "Não foi possível concluir:\n" + detalhe,
                ButtonType.OK
        ).showAndWait();
    }
}
