package br.com.pdv.service;

import br.com.pdv.dao.PagamentoDAO;
import br.com.pdv.model.Pagamento;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class PagamentoService {

    private final PagamentoDAO pagamentoDAO = new PagamentoDAO();
    public boolean processarPagamento(Pagamento pagamento) {

        if (pagamento == null) {
            System.out.println("Pagamento inválido!");
            return false;
        }

        String forma = pagamento.getFormaPagamento();

        if (forma == null) {
            System.out.println("Forma de pagamento não informada!");
            return false;
        }

        forma = forma.trim().toUpperCase();

        if (!forma.equals("DINHEIRO")
                && !forma.equals("PIX")
                && !forma.equals("DEBITO")
                && !forma.equals("CREDITO")) {

            System.out.println("Forma de pagamento inválida!");
            return false;
        }

        if (pagamento.getValor() <= 0) {
            System.out.println("Valor do pagamento inválido!");
            return false;
        }

        if (forma.equals("CREDITO")
                && (pagamento.getParcelas() < 1 || pagamento.getParcelas() > 24)) {
            System.out.println("A quantidade de parcelas deve estar entre 1 e 24!");
            return false;
        }

        if (!forma.equals("CREDITO")) {
            pagamento.setParcelas(1);
        }

        if (forma.equals("DINHEIRO")) {

            if (pagamento.getValorRecebido() < pagamento.getValor()) {
                System.out.println("Valor recebido insuficiente!");
                return false;
            }

            double troco = pagamento.getValorRecebido() - pagamento.getValor();

            troco = Math.round(troco * 100.0) / 100.0;

            pagamento.setTroco(troco);

        } else {

            if (pagamento.getValorRecebido() != pagamento.getValor()) {
                System.out.println("O valor recebido deve corresponder ao total!");
                return false;
            }

            pagamento.setTroco(0);
        }

        pagamento.setFormaPagamento(forma);
        pagamento.setDataHora(
                LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                )
        );

        pagamento.setStatus("APROVADO");

        return pagamentoDAO.salvar(pagamento);
    }

    public boolean prepararPagamento(Pagamento pagamento) {

        if (pagamento == null) {
            System.out.println("Pagamento inválido!");
            return false;
        }

        String forma = pagamento.getFormaPagamento();

        if (forma == null) {
            System.out.println("Forma de pagamento não informada!");
            return false;
        }

        forma = forma.trim().toUpperCase();

        if (!forma.equals("DINHEIRO")
                && !forma.equals("PIX")
                && !forma.equals("DEBITO")
                && !forma.equals("CREDITO")) {

            System.out.println("Forma de pagamento inválida!");
            return false;
        }

        if (pagamento.getValor() <= 0) {
            System.out.println("Valor do pagamento inválido!");
            return false;
        }

        if (forma.equals("CREDITO")
                && (pagamento.getParcelas() < 1 || pagamento.getParcelas() > 24)) {
            System.out.println("A quantidade de parcelas deve estar entre 1 e 24!");
            return false;
        }

        if (!forma.equals("CREDITO")) {
            pagamento.setParcelas(1);
        }

        if (forma.equals("DINHEIRO")) {

            if (pagamento.getValorRecebido() < pagamento.getValor()) {
                System.out.println("Valor recebido insuficiente!");
                return false;
            }

            double troco = pagamento.getValorRecebido() - pagamento.getValor();
            troco = Math.round(troco * 100.0) / 100.0;

            pagamento.setTroco(troco);

        } else {

            if (pagamento.getValorRecebido() != pagamento.getValor()) {
                System.out.println("O valor recebido deve corresponder ao total!");
                return false;
            }

            pagamento.setTroco(0);
        }

        pagamento.setFormaPagamento(forma);
        pagamento.setDataHora(
                LocalDateTime.now().format(
                        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                )
        );

        pagamento.setStatus("APROVADO");

        return true;
    }


}