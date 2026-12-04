package br.com.pdv.model;

public class LinhaDevolucao {
    private final int itemVendaId;
    private final Integer produtoId;
    private final String nomeProduto;
    private final int quantidadeVendida;
    private final int quantidadeJaDevolvida;
    private final double valorUnitarioLiquido;
    private int quantidadeDevolver;

    public LinhaDevolucao(int itemVendaId, Integer produtoId, String nomeProduto,
                          int quantidadeVendida, int quantidadeJaDevolvida,
                          double valorUnitarioLiquido) {
        this.itemVendaId = itemVendaId;
        this.produtoId = produtoId;
        this.nomeProduto = nomeProduto;
        this.quantidadeVendida = quantidadeVendida;
        this.quantidadeJaDevolvida = quantidadeJaDevolvida;
        this.valorUnitarioLiquido = valorUnitarioLiquido;
    }

    public int getItemVendaId() { return itemVendaId; }
    public Integer getProdutoId() { return produtoId; }
    public String getNomeProduto() { return nomeProduto; }
    public int getQuantidadeVendida() { return quantidadeVendida; }
    public int getQuantidadeJaDevolvida() { return quantidadeJaDevolvida; }
    public int getQuantidadeDisponivel() { return quantidadeVendida - quantidadeJaDevolvida; }
    public double getValorUnitarioLiquido() { return valorUnitarioLiquido; }
    public int getQuantidadeDevolver() { return quantidadeDevolver; }
    public void setQuantidadeDevolver(int quantidadeDevolver) { this.quantidadeDevolver = quantidadeDevolver; }
}
