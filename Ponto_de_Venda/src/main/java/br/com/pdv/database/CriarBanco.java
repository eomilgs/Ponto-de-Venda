
package br.com.pdv.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class CriarBanco {

    public static void criarTabelas() {

        String sql = """
        CREATE TABLE IF NOT EXISTS Produto (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            nome TEXT NOT NULL,
            codigo TEXT NOT NULL UNIQUE,
            preco REAL NOT NULL,
            quantidade INTEGER NOT NULL DEFAULT 0,
            preco_custo REAL NOT NULL,
            estoque_minimo INTEGER NOT NULL DEFAULT 0,
            categoria TEXT,
            largura REAL,
            altura REAL,
            comprimento REAL,
            peso REAL,
            caminho_imagem TEXT,
            ativo INTEGER NOT NULL DEFAULT 1
        );
        """;

        String vendasSql = """
        CREATE TABLE IF NOT EXISTS Pagamento (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            venda_id INTEGER NOT NULL REFERENCES Venda(id),
            forma_pagamento TEXT NOT NULL
                CHECK (forma_pagamento IN ('DINHEIRO', 'PIX', 'DEBITO', 'CREDITO')),
            valor REAL NOT NULL CHECK (valor > 0),
            valor_recebido REAL NOT NULL DEFAULT 0,
            troco REAL NOT NULL DEFAULT 0,
            status TEXT NOT NULL DEFAULT 'PENDENTE'
                 CHECK (status IN ('PENDENTE', 'APROVADO', 'RECUSADO', 'CANCELADO')),
            data_hora TEXT NOT NULL
        );
                
        CREATE INDEX IF NOT EXISTS idx_pagamento_venda
        ON Pagamento(venda_id);
                
        CREATE TABLE IF NOT EXISTS Caixa (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            aberto_em TEXT NOT NULL,
            fechado_em TEXT,
            saldo_inicial REAL NOT NULL DEFAULT 0,
            saldo_final REAL,
            observacao TEXT
        );
        CREATE TABLE IF NOT EXISTS MovimentacaoCaixa (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            caixa_id INTEGER NOT NULL REFERENCES Caixa(id),
            tipo TEXT NOT NULL CHECK (tipo IN ('ENTRADA', 'RETIRADA')),
            valor REAL NOT NULL CHECK (valor > 0),
            motivo TEXT NOT NULL,
            data_hora TEXT NOT NULL
        );
        CREATE TABLE IF NOT EXISTS Venda (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            caixa_id INTEGER REFERENCES Caixa(id),
            data_hora TEXT NOT NULL,
            subtotal REAL NOT NULL,
            desconto REAL NOT NULL DEFAULT 0,
            total REAL NOT NULL,
            forma_pagamento TEXT NOT NULL,
            status TEXT NOT NULL DEFAULT 'FINALIZADA'
        );
        CREATE TABLE IF NOT EXISTS ItemVenda (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            venda_id INTEGER NOT NULL REFERENCES Venda(id),
            produto_id INTEGER REFERENCES Produto(id),
            nome_produto TEXT NOT NULL,
            quantidade INTEGER NOT NULL,
            preco_unitario REAL NOT NULL,
            custo_unitario REAL NOT NULL DEFAULT 0
        );
        CREATE TABLE IF NOT EXISTS Devolucao (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            venda_id INTEGER NOT NULL REFERENCES Venda(id),
            caixa_id INTEGER REFERENCES Caixa(id),
            data_hora TEXT NOT NULL,
            motivo TEXT NOT NULL,
            forma_reembolso TEXT NOT NULL
                CHECK (forma_reembolso IN ('DINHEIRO', 'PIX', 'DEBITO', 'CREDITO')),
            valor_reembolsado REAL NOT NULL CHECK (valor_reembolsado >= 0)
        );
        CREATE TABLE IF NOT EXISTS ItemDevolucao (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            devolucao_id INTEGER NOT NULL REFERENCES Devolucao(id),
            item_venda_id INTEGER NOT NULL REFERENCES ItemVenda(id),
            produto_id INTEGER REFERENCES Produto(id),
            nome_produto TEXT NOT NULL,
            quantidade INTEGER NOT NULL CHECK (quantidade > 0),
            valor_reembolsado REAL NOT NULL CHECK (valor_reembolsado >= 0)
        );
        CREATE INDEX IF NOT EXISTS idx_venda_data_status ON Venda(data_hora, status);
        CREATE INDEX IF NOT EXISTS idx_venda_caixa ON Venda(caixa_id);
        CREATE INDEX IF NOT EXISTS idx_item_venda ON ItemVenda(venda_id);
        """;


        try (Connection conexao = ConexaoSQLite.conectar();
             Statement statement = conexao.createStatement()) {


            statement.execute(sql);

            for (String comando : vendasSql.split(";")) {
                if (!comando.isBlank()) {
                    statement.execute(comando);
                }
            }

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS MovimentacaoCaixa (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        caixa_id INTEGER NOT NULL REFERENCES Caixa(id),
                        tipo TEXT NOT NULL CHECK (tipo IN ('ENTRADA', 'RETIRADA')),
                        valor REAL NOT NULL CHECK (valor > 0),
                        motivo TEXT NOT NULL,
                        data_hora TEXT NOT NULL
                    )
                    """);

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS Devolucao (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        venda_id INTEGER NOT NULL REFERENCES Venda(id),
                        caixa_id INTEGER REFERENCES Caixa(id),
                        data_hora TEXT NOT NULL,
                        motivo TEXT NOT NULL,
                        forma_reembolso TEXT NOT NULL CHECK (forma_reembolso IN ('DINHEIRO', 'PIX', 'DEBITO', 'CREDITO')),
                        valor_reembolsado REAL NOT NULL CHECK (valor_reembolsado >= 0)
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS ItemDevolucao (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        devolucao_id INTEGER NOT NULL REFERENCES Devolucao(id),
                        item_venda_id INTEGER NOT NULL REFERENCES ItemVenda(id),
                        produto_id INTEGER REFERENCES Produto(id),
                        nome_produto TEXT NOT NULL,
                        quantidade INTEGER NOT NULL CHECK (quantidade > 0),
                        valor_reembolsado REAL NOT NULL CHECK (valor_reembolsado >= 0)
                    )
                    """);
            statement.execute("CREATE INDEX IF NOT EXISTS idx_devolucao_venda ON Devolucao(venda_id)");
            statement.execute("CREATE INDEX IF NOT EXISTS idx_item_devolucao_item ON ItemDevolucao(item_venda_id)");
            boolean temCaixaDevolucao = false;
            try (var colunas = statement.executeQuery("PRAGMA table_info(Devolucao)")) {
                while (colunas.next()) {
                    if ("caixa_id".equalsIgnoreCase(colunas.getString("name"))) {
                        temCaixaDevolucao = true;
                        break;
                    }
                }
            }
            if (!temCaixaDevolucao) statement.execute("ALTER TABLE Devolucao ADD COLUMN caixa_id INTEGER");

            boolean temParcelas = false;
            try (var colunas = statement.executeQuery("PRAGMA table_info(Pagamento)")) {
                while (colunas.next()) {
                    if ("parcelas".equalsIgnoreCase(colunas.getString("name"))) {
                        temParcelas = true;
                        break;
                    }
                }
            }
            if (!temParcelas) {
                statement.execute("ALTER TABLE Pagamento ADD COLUMN parcelas INTEGER NOT NULL DEFAULT 1");
            }
            boolean temCaminhoImagem = false;

            try (var colunas = statement.executeQuery("PRAGMA table_info(Produto)")) {
                while (colunas.next()) {
                    if ("caminho_imagem".equalsIgnoreCase(colunas.getString("name"))) {
                        temCaminhoImagem = true;
                        break;
                    }
                }
            }

            if (!temCaminhoImagem) {
                statement.execute("ALTER TABLE Produto ADD COLUMN caminho_imagem TEXT");
            }

            System.out.println("Tabelas do sistema criadas com sucesso!");


        } catch (SQLException e) {
            System.out.println("Erro ao criar tabela: " + e.getMessage());
        }
    }
}
