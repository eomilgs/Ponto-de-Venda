
package br.com.pdv;

import br.com.pdv.model.Venda;
import br.com.pdv.model.ItemVenda;
import br.com.pdv.model.Pagamento;
import br.com.pdv.service.VendaService;
import br.com.pdv.database.CriarBanco;

import java.util.ArrayList;
import java.util.List;

public class TesteVenda {

    public static void main(String[] args) {

        CriarBanco.criarTabelas();

        System.out.println("===== TESTE DE VENDA =====");

        Venda venda = new Venda();
        venda.setCaixaId(null);
        venda.setDesconto(0);

        List<ItemVenda> itens = new ArrayList<>();

        ItemVenda item = new ItemVenda();
        item.setProdutoId(null);
        item.setNomeProduto("Produto de teste");
        item.setQuantidade(2);
        item.setPrecoUnitario(29.95);
        item.setCustoUnitario(15.00);

        itens.add(item);

        Pagamento pagamento = new Pagamento();
        pagamento.setFormaPagamento("DINHEIRO");
        pagamento.setValorRecebido(60.00);

        VendaService service = new VendaService();

        boolean sucesso = service.finalizarVenda(
                venda,
                itens,
                pagamento
        );

        if (sucesso) {
            System.out.println("Venda ID: " + venda.getId());
            System.out.println("Subtotal: R$ " + venda.getSubtotal());
            System.out.println("Desconto: R$ " + venda.getDesconto());
            System.out.println("Total: R$ " + venda.getTotal());
            System.out.printf("Troco: R$ %.2f%n", pagamento.getTroco());
            System.out.println("Pagamento: " + pagamento.getFormaPagamento());
            System.out.println("TESTE CONCLUÍDO COM SUCESSO!");
        } else {
            System.out.println("FALHA NO TESTE DE VENDA!");
        }
    }
}
