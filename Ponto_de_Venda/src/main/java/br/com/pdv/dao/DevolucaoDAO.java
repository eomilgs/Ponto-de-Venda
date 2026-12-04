package br.com.pdv.dao;

import br.com.pdv.database.ConexaoSQLite;
import br.com.pdv.model.LinhaDevolucao;
import br.com.pdv.model.ResultadoDevolucao;
import br.com.pdv.model.Venda;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class DevolucaoDAO {
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public Venda buscarVenda(int vendaId) throws SQLException {
        String sql = "SELECT id, data_hora, subtotal, total, forma_pagamento, status FROM Venda WHERE id=?";
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, vendaId);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) return null;
                Venda v = new Venda();
                v.setId(r.getInt("id")); v.setDataHora(r.getString("data_hora"));
                v.setSubtotal(r.getDouble("subtotal")); v.setTotal(r.getDouble("total"));
                v.setFormaPagamento(r.getString("forma_pagamento")); v.setStatus(r.getString("status"));
                return v;
            }
        }
    }

    public List<LinhaDevolucao> listarItens(int vendaId) throws SQLException {
        Venda venda = buscarVenda(vendaId);
        if (venda == null || !"FINALIZADA".equals(venda.getStatus())) return List.of();
        String sql = """
                SELECT iv.id, iv.produto_id, iv.nome_produto, iv.quantidade, iv.preco_unitario,
                       COALESCE((SELECT SUM(di.quantidade)
                                   FROM ItemDevolucao di JOIN Devolucao d ON d.id=di.devolucao_id
                                  WHERE di.item_venda_id=iv.id),0) devolvida
                  FROM ItemVenda iv WHERE iv.venda_id=? ORDER BY iv.nome_produto COLLATE NOCASE
                """;
        List<LinhaDevolucao> linhas = new ArrayList<>();
        double fatorLiquido = venda.getSubtotal() <= 0 ? 0 : venda.getTotal() / venda.getSubtotal();
        try (Connection c = ConexaoSQLite.conectar(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, vendaId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) {
                    double unitarioLiquido = BigDecimal.valueOf(r.getDouble("preco_unitario"))
                            .multiply(BigDecimal.valueOf(fatorLiquido)).setScale(2, RoundingMode.HALF_UP).doubleValue();
                    int produtoId = r.getInt("produto_id"); Integer id = r.wasNull() ? null : produtoId;
                    linhas.add(new LinhaDevolucao(r.getInt("id"), id, r.getString("nome_produto"),
                            r.getInt("quantidade"), r.getInt("devolvida"), unitarioLiquido));
                }
            }
        }
        return linhas;
    }

    public ResultadoDevolucao registrar(int vendaId, int caixaId, List<LinhaDevolucao> linhas,
                                        String motivo, String formaReembolso) throws SQLException {
        validarEntrada(linhas, motivo, formaReembolso);
        try (Connection c = ConexaoSQLite.conectar()) {
            c.setAutoCommit(false);
            try {
                Venda venda = buscarVenda(c, vendaId);
                if (venda == null || !"FINALIZADA".equals(venda.getStatus()))
                    throw new IllegalArgumentException("A venda não existe ou não está finalizada.");
                try (PreparedStatement caixa = c.prepareStatement("SELECT 1 FROM Caixa WHERE id=? AND fechado_em IS NULL")) {
                    caixa.setInt(1, caixaId);
                    try (ResultSet r = caixa.executeQuery()) {
                        if (!r.next()) throw new IllegalArgumentException("Abra um caixa para registrar o reembolso.");
                    }
                }

                Map<Integer, LinhaValidada> validadas = new LinkedHashMap<>();
                BigDecimal total = BigDecimal.ZERO;
                for (LinhaDevolucao linha : linhas) {
                    if (linha.getQuantidadeDevolver() <= 0) continue;
                    if (validadas.containsKey(linha.getItemVendaId()))
                        throw new IllegalArgumentException("O mesmo item foi informado mais de uma vez.");
                    LinhaValidada v = validarLinha(c, vendaId, linha);
                    BigDecimal totalLiquidoItem = venda.getSubtotal() <= 0 ? BigDecimal.ZERO
                            : BigDecimal.valueOf(v.precoUnitario)
                            .multiply(BigDecimal.valueOf(v.quantidadeVendida))
                            .multiply(BigDecimal.valueOf(venda.getTotal()))
                            .divide(BigDecimal.valueOf(venda.getSubtotal()), 8, RoundingMode.HALF_UP)
                            .setScale(2, RoundingMode.HALF_UP);
                    int quantidadeAcumulada = v.quantidadeJaDevolvida + linha.getQuantidadeDevolver();
                    BigDecimal valorAcumulado = totalLiquidoItem
                            .multiply(BigDecimal.valueOf(quantidadeAcumulada))
                            .divide(BigDecimal.valueOf(v.quantidadeVendida), 2, RoundingMode.HALF_UP);
                    BigDecimal valorLinha = valorAcumulado.subtract(BigDecimal.valueOf(v.valorJaReembolsado))
                            .setScale(2, RoundingMode.HALF_UP);
                    if (valorLinha.signum() < 0) throw new SQLException("O cálculo do reembolso ficou inválido.");
                    validadas.put(linha.getItemVendaId(), new LinhaValidada(v.produtoId, v.nomeProduto,
                            linha.getQuantidadeDevolver(), v.quantidadeVendida, v.quantidadeJaDevolvida,
                            v.valorJaReembolsado, v.precoUnitario, valorLinha.doubleValue()));
                    total = total.add(valorLinha);
                }
                total = total.setScale(2, RoundingMode.HALF_UP);
                if (validadas.isEmpty())
                    throw new IllegalArgumentException("Informe ao menos uma quantidade para devolver.");

                int devolucaoId = inserirCabecalho(c, vendaId, caixaId, motivo.trim(), formaReembolso, total.doubleValue());
                for (Map.Entry<Integer, LinhaValidada> entrada : validadas.entrySet()) {
                    LinhaValidada item = entrada.getValue();
                    inserirItem(c, devolucaoId, entrada.getKey(), item);
                    if (item.produtoId != null) {
                        try (PreparedStatement p = c.prepareStatement("UPDATE Produto SET quantidade=quantidade+? WHERE id=?")) {
                            p.setInt(1, item.quantidade); p.setInt(2, item.produtoId);
                            if (p.executeUpdate() != 1) throw new SQLException("Não foi possível devolver o item ao estoque: " + item.nomeProduto);
                        }
                    }
                }
                c.commit();
                return new ResultadoDevolucao(devolucaoId, vendaId, total.doubleValue(), formaReembolso);
            } catch (Exception ex) {
                c.rollback();
                if (ex instanceof SQLException sql) throw sql;
                if (ex instanceof IllegalArgumentException argumento) throw argumento;
                throw new SQLException("Não foi possível registrar a devolução.", ex);
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    private Venda buscarVenda(Connection c, int id) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT id,data_hora,subtotal,total,forma_pagamento,status FROM Venda WHERE id=?")) {
            p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) return null;
                Venda v = new Venda(); v.setId(r.getInt("id")); v.setDataHora(r.getString("data_hora"));
                v.setSubtotal(r.getDouble("subtotal")); v.setTotal(r.getDouble("total"));
                v.setFormaPagamento(r.getString("forma_pagamento")); v.setStatus(r.getString("status")); return v;
            }
        }
    }

    private LinhaValidada validarLinha(Connection c, int vendaId, LinhaDevolucao linha) throws SQLException {
        String sql = """
                SELECT iv.produto_id, iv.nome_produto, iv.quantidade, iv.preco_unitario,
                       COALESCE((SELECT SUM(di.quantidade) FROM ItemDevolucao di WHERE di.item_venda_id=iv.id),0) devolvida,
                       COALESCE((SELECT SUM(di.valor_reembolsado) FROM ItemDevolucao di WHERE di.item_venda_id=iv.id),0) reembolsado
                  FROM ItemVenda iv WHERE iv.id=? AND iv.venda_id=?
                """;
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, linha.getItemVendaId()); p.setInt(2, vendaId);
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) throw new IllegalArgumentException("Um dos itens não pertence a esta venda.");
                int quantidadeDisponivel = r.getInt("quantidade") - r.getInt("devolvida");
                int quantidade = linha.getQuantidadeDevolver();
                if (quantidade <= 0 || quantidade > quantidadeDisponivel)
                    throw new IllegalArgumentException("A quantidade informada excede o que ainda pode ser devolvido para " + r.getString("nome_produto") + ".");
                int idProduto = r.getInt("produto_id"); Integer produtoId = r.wasNull() ? null : idProduto;
                return new LinhaValidada(produtoId, r.getString("nome_produto"), quantidade,
                        r.getInt("quantidade"), r.getInt("devolvida"), r.getDouble("reembolsado"),
                        r.getDouble("preco_unitario"), 0);
            }
        }
    }

    private int inserirCabecalho(Connection c, int vendaId, int caixaId, String motivo, String forma, double total) throws SQLException {
        String sql = "INSERT INTO Devolucao(venda_id,caixa_id,data_hora,motivo,forma_reembolso,valor_reembolsado) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            p.setInt(1, vendaId); p.setInt(2, caixaId); p.setString(3, LocalDateTime.now().format(DATA));
            p.setString(4, motivo); p.setString(5, forma); p.setDouble(6, total); p.executeUpdate();
            try (ResultSet r = p.getGeneratedKeys()) { if (r.next()) return r.getInt(1); }
        }
        throw new SQLException("Não foi possível obter o número da devolução.");
    }

    private void inserirItem(Connection c, int devolucaoId, int itemVendaId, LinhaValidada item) throws SQLException {
        String sql = "INSERT INTO ItemDevolucao(devolucao_id,item_venda_id,produto_id,nome_produto,quantidade,valor_reembolsado) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, devolucaoId); p.setInt(2, itemVendaId);
            if (item.produtoId == null) p.setNull(3, Types.INTEGER); else p.setInt(3, item.produtoId);
            p.setString(4, item.nomeProduto); p.setInt(5, item.quantidade); p.setDouble(6, item.valorReembolsado); p.executeUpdate();
        }
    }

    private void validarEntrada(List<LinhaDevolucao> linhas, String motivo, String forma) {
        if (linhas == null || linhas.isEmpty()) throw new IllegalArgumentException("Selecione os itens e quantidades da devolução.");
        if (motivo == null || motivo.isBlank()) throw new IllegalArgumentException("Informe o motivo da devolução.");
        if (!List.of("DINHEIRO", "PIX", "DEBITO", "CREDITO").contains(forma))
            throw new IllegalArgumentException("Selecione uma forma de reembolso válida.");
    }

    private record LinhaValidada(Integer produtoId, String nomeProduto, int quantidade,
                                 int quantidadeVendida, int quantidadeJaDevolvida,
                                 double valorJaReembolsado, double precoUnitario,
                                 double valorReembolsado) { }
}
