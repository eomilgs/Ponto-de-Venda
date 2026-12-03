package br.com.pdv.model;

    public class Pagamento {

        private int id;
        private int vendaId;
        private String formaPagamento;
        private double valor;
        private double valorRecebido;
        private double troco;
        private int parcelas = 1;
        private String status;
        private String dataHora;

        public Pagamento() {
        }

        public Pagamento(int vendaId, String formaPagamento,
                         double valor, double valorRecebido,
                         double troco, String status, String dataHora) {
            this.vendaId = vendaId;
            this.formaPagamento = formaPagamento;
            this.valor = valor;
            this.valorRecebido = valorRecebido;
            this.troco = troco;
            this.status = status;
            this.dataHora = dataHora;
        }

        public int getId() {
            return id;
        }

        public void setId(int id) {
            this.id = id;
        }

        public int getVendaId() {
            return vendaId;
        }

        public void setVendaId(int vendaId) {
            this.vendaId = vendaId;
        }

        public String getFormaPagamento() {
            return formaPagamento;
        }

        public void setFormaPagamento(String formaPagamento) {
            this.formaPagamento = formaPagamento;
        }

        public double getValor() {
            return valor;
        }

        public void setValor(double valor) {
            this.valor = valor;
        }

        public double getValorRecebido() {
            return valorRecebido;
        }

        public void setValorRecebido(double valorRecebido) {
            this.valorRecebido = valorRecebido;
        }

        public double getTroco() {
            return troco;
        }
        public int getParcelas() { return parcelas; }

        public void setParcelas(int parcelas) { this.parcelas = parcelas; }

        public void setTroco(double troco) {
            this.troco = troco;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getDataHora() {
            return dataHora;
        }

        public void setDataHora(String dataHora) {
            this.dataHora = dataHora;
        }
    }


