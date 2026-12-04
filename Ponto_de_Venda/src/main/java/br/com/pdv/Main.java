
package br.com.pdv;

import br.com.pdv.database.CriarBanco;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import br.com.pdv.view.ProdutosView;
import br.com.pdv.view.RelatoriosView;
import javafx.stage.Stage;
import br.com.pdv.view.VendasView;
import br.com.pdv.view.CaixaView;
import br.com.pdv.view.DevolucoesView;

public class Main extends Application {

    @Override
    public void start(Stage stage) {

        CriarBanco.criarTabelas();

        TabPane abas = new TabPane();
        Tab abaProdutos = new Tab("Produtos", new ProdutosView()); abaProdutos.setClosable(false);
        Tab abaVendas = new Tab("Vendas", new VendasView());
        abaVendas.setClosable(false);
        Tab abaRelatorios = new Tab("Relatórios", new RelatoriosView()); abaRelatorios.setClosable(false);
        Tab abaCaixa = new Tab("Caixa", new CaixaView()); abaCaixa.setClosable(false);
        Tab abaDevolucoes = new Tab("Devoluções", new DevolucoesView()); abaDevolucoes.setClosable(false);
        abas.getTabs().addAll(abaProdutos, abaVendas, abaCaixa, abaDevolucoes, abaRelatorios);
        Scene cena = new Scene(abas, 1180, 760);

        stage.setTitle("Sistema de Ponto de Venda");
        stage.setScene(cena);
        stage.show();
    }


    public static void main(String[] args) {
        launch(args);
    }
}
