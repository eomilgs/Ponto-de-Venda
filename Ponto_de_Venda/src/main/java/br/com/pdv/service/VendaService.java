
package br.com.pdv.service;

import br.com.pdv.dao.VendaDAO;
import br.com.pdv.dao.ItemVendaDAO;
import br.com.pdv.dao.PagamentoDAO;
import br.com.pdv.dao.ProdutoDAO;


import br.com.pdv.database.ConexaoSQLite;

import br.com.pdv.model.Venda;
import br.com.pdv.model.ItemVenda;
import br.com.pdv.model.Pagamento;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class VendaService {

    private final VendaDAO vendaDAO = new VendaDAO();
    private final ItemVendaDAO itemVendaDAO = new ItemVendaDAO();
    private final PagamentoDAO pagamentoDAO = new PagamentoDAO();
    private final ProdutoDAO produtoDAO = new ProdutoDAO();
    private final PagamentoService pagamentoService = new PagamentoService();

    public boolean finalizarVenda(
            Venda venda,
            List<ItemVenda> itens,
            Pagamento pagamento) {

        return finalizarVenda(venda, itens, pagamento == null ? null : List.of(pagamento));
    }

    public boolean finalizarVenda(
            Venda venda,
            List<ItemVenda> itens,
            List<Pagamento> pagamentos) {

        if (venda == null || itens == null || itens.isEmpty() || pagamentos == null || pagamentos.isEmpty()) {
            System.out.println("Dados da venda inválidos!");
            return false;
        }

        double subtotal = 0;

        for (ItemVenda item : itens) {

            if (item == null || item.getQuantidade() <= 0
                    || item.getPrecoUnitario() < 0) {

                System.out.println("Item da venda inválido!");
                return false;
            }

            subtotal += item.getSubtotal();
        }

        subtotal = Math.round(subtotal * 100.0) / 100.0;

        if (venda.getDesconto() < 0 || venda.getDesconto() > subtotal) {
            System.out.println("Desconto inválido!");
            return false;
        }

        double total = Math.round(
                (subtotal - venda.getDesconto()) * 100.0
        ) / 100.0;

        venda.setSubtotal(subtotal);
        venda.setTotal(total);

        double totalPagamentos = 0;
        if (pagamentos.size() == 1) pagamentos.get(0).setValor(total);
        for (Pagamento pagamento : pagamentos) {
            if (pagamento == null || pagamento.getValor() <= 0) {
                System.out.println("Valor de pagamento inválido!");
                return false;
            }
            totalPagamentos += pagamento.getValor();
            if (!pagamentoService.prepararPagamento(pagamento)) return false;
        }
        if (Math.round(totalPagamentos * 100.0) != Math.round(total * 100.0)) {
            System.out.println("A soma dos pagamentos deve ser igual ao total da venda!");
            return false;
        }

        venda.setFormaPagamento(pagamentos.stream().map(Pagamento::getFormaPagamento).distinct()
                .reduce((a, b) -> a + "+" + b).orElse(""));
        venda.setDataHora(
                LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                )
        );
        venda.setStatus("FINALIZADA");

        try (Connection conexao = ConexaoSQLite.conectar()) {

            conexao.setAutoCommit(false);

            try {

                int vendaId = vendaDAO.salvar(venda, conexao);

                if (vendaId <= 0) {
                    throw new SQLException("Não foi possível salvar a venda!");
                }

                venda.setId(vendaId);

                for (ItemVenda item : itens) {

                    if (item.getProdutoId() == null || !produtoDAO.baixarEstoque(
                            item.getProdutoId(), item.getQuantidade(), conexao)) {
                        throw new SQLException("Estoque insuficiente ou produto indisponível: " + item.getNomeProduto());
                    }

                    item.setVendaId(vendaId);

                    if (!itemVendaDAO.salvar(item, conexao)) {
                        throw new SQLException("Erro ao salvar item da venda!");
                    }
                }

                for (Pagamento pagamento : pagamentos) {
                    pagamento.setVendaId(vendaId);
                    if (!pagamentoDAO.salvar(pagamento, conexao)) {
                        throw new SQLException("Erro ao salvar pagamento!");
                    }
                }

                conexao.commit();

                System.out.println("Venda finalizada com sucesso!");
                return true;

            } catch (SQLException e) {

                conexao.rollback();

                System.out.println("Venda cancelada. Operação desfeita!");
                System.out.println("Erro: " + e.getMessage());

                return false;
            }

        } catch (SQLException e) {

            System.out.println("Erro na conexão com o banco: " + e.getMessage());
            return false;
        }
    }
}
