
package br.com.pdv;

import br.com.pdv.dao.PagamentoDAO;
import br.com.pdv.model.Pagamento;
import br.com.pdv.database.CriarBanco;

public class TestePagamento {

    public static void main(String[] args) {
        CriarBanco.criarTabelas();

        System.out.println("===== TESTE DE PAGAMENTO =====");

        Pagamento pagamento = new Pagamento();

        pagamento.setVendaId(1);
        pagamento.setFormaPagamento("DINHEIRO");
        pagamento.setValor(59.90);
        pagamento.setValorRecebido(60.00);
        pagamento.setTroco(0.10);
        pagamento.setStatus("APROVADO");
        pagamento.setDataHora(
                java.time.LocalDateTime.now().toString()
        );

        System.out.println("Forma: " + pagamento.getFormaPagamento());
        System.out.println("Valor: R$ " + pagamento.getValor());
        System.out.println("Recebido: R$ " + pagamento.getValorRecebido());
        System.out.println("Troco: R$ " + pagamento.getTroco());

        PagamentoDAO dao = new PagamentoDAO();

        boolean salvou = dao.salvar(pagamento);

        if (salvou) {
            System.out.println("Pagamento salvo com sucesso!");
        } else {
            System.out.println("Erro ao salvar pagamento!");
        }


    }
}

