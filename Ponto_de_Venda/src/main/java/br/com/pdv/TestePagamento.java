
package br.com.pdv;

import br.com.pdv.model.Pagamento;
import br.com.pdv.database.CriarBanco;
import br.com.pdv.service.PagamentoService;

public class TestePagamento {

    public static void main(String[] args) {

        CriarBanco.criarTabelas();

        System.out.println("===== TESTE DE PAGAMENTO =====");

        Pagamento pagamento = new Pagamento();

        pagamento.setVendaId(1);
        pagamento.setFormaPagamento("DINHEIRO");
        pagamento.setValor(59.90);
        pagamento.setValorRecebido(60.00);

        PagamentoService service = new PagamentoService();

        boolean salvou = service.processarPagamento(pagamento);

        System.out.println("Forma: " + pagamento.getFormaPagamento());
        System.out.println("Valor: R$ " + pagamento.getValor());
        System.out.println("Recebido: R$ " + pagamento.getValorRecebido());
        System.out.printf("Troco: R$ %.2f%n", pagamento.getTroco());

        if (salvou) {
            System.out.println("Pagamento salvo com sucesso!");
        } else {
            System.out.println("Erro ao salvar pagamento!");
        }
    }
}
