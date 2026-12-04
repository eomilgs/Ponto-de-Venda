package br.com.pdv.service;

import br.com.pdv.dao.DevolucaoDAO;
import br.com.pdv.model.LinhaDevolucao;
import br.com.pdv.model.ResultadoDevolucao;
import br.com.pdv.model.Venda;

import java.sql.SQLException;
import java.util.List;

public class DevolucaoService {
    private final DevolucaoDAO dao = new DevolucaoDAO();

    public Venda buscarVenda(int vendaId) throws SQLException {
        if (vendaId <= 0) throw new IllegalArgumentException("Informe um número de venda válido.");
        return dao.buscarVenda(vendaId);
    }

    public List<LinhaDevolucao> listarItens(int vendaId) throws SQLException {
        return dao.listarItens(vendaId);
    }

    public ResultadoDevolucao registrar(int vendaId, int caixaId, List<LinhaDevolucao> itens,
                                        String motivo, String formaReembolso) throws SQLException {
        return dao.registrar(vendaId, caixaId, itens, motivo, formaReembolso);
    }
}
