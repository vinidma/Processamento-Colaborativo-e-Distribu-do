package org.example.server;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;

public class WorkerThread implements Runnable {
    private Socket clientSocket;
    private int[][] matriz;
    private int[] contagemGeral;
    private AtomicInteger proximaLinhaInicial;
    private Semaphore semaphore;
    private int LINHAS, COLUNAS, TAMANHO_PACOTE, MAX_VALOR;

    public WorkerThread(Socket clientSocket, int[][] matriz, int[] contagemGeral,
                        AtomicInteger proximaLinhaInicial, Semaphore semaphore,
                        int LINHAS, int COLUNAS, int TAMANHO_PACOTE, int MAX_VALOR) {
        this.clientSocket = clientSocket;
        this.matriz = matriz;
        this.contagemGeral = contagemGeral;
        this.proximaLinhaInicial = proximaLinhaInicial;
        this.semaphore = semaphore;
        this.LINHAS = LINHAS;
        this.COLUNAS = COLUNAS;
        this.TAMANHO_PACOTE = TAMANHO_PACOTE;
        this.MAX_VALOR = MAX_VALOR;
    }

    @Override
    public void run() {
        String clienteInfo = clientSocket.getInetAddress().getHostAddress() + ":" + clientSocket.getPort();
        int linhasProcessadasPelaThread = 0;

        try (
                // Uso de Object Streams para enviar e receber objetos complexos (matrizes e vetores)
                ObjectOutputStream saida = new ObjectOutputStream(clientSocket.getOutputStream());
                ObjectInputStream entrada = new ObjectInputStream(clientSocket.getInputStream());
        ) {
            // Loop principal da Thread: distribui trabalho enquanto houver pacotes e o cliente estiver conectado
            while (true) {

                // 1. Aquisição do Índice de Trabalho (Atômico)
                int linhaAtual = proximaLinhaInicial.getAndAdd(TAMANHO_PACOTE);

                // 2. Verificação de Fim de Trabalho
                if (linhaAtual >= LINHAS) {
                    saida.writeObject(null); // Sinaliza para o cliente que o trabalho acabou
                    System.out.println("[" + clienteInfo + "] Terminou. Todos os pacotes distribuídos.");
                    break;
                }

                // 3. Preparação e Envio do Pacote
                int linhasASeremEnviadas = Math.min(TAMANHO_PACOTE, LINHAS - linhaAtual);
                int[][] fragmento = new int[linhasASeremEnviadas][COLUNAS];

                for (int i = 0; i < linhasASeremEnviadas; i++) {
                    System.arraycopy(matriz[linhaAtual + i], 0, fragmento[i], 0, COLUNAS);
                }

                saida.writeObject(fragmento);
                System.out.println("[" + clienteInfo + "] Enviou pacote: linhas " + linhaAtual + " a " + (linhaAtual + linhasASeremEnviadas - 1));

                // 4. Recebe o Resultado
                int[] contagemCliente = (int[]) entrada.readObject();
                linhasProcessadasPelaThread += linhasASeremEnviadas;

                // 5. Sincronização e Atualização do Recurso Compartilhado (Contagem Geral)
                semaphore.acquire(); // Espera se outra thread estiver atualizando
                try {
                    // Atualiza a Contagem Geral
                    for (int i = 1; i <= MAX_VALOR; i++) {
                        contagemGeral[i] += contagemCliente[i];
                    }
                    // System.out.println("[" + clienteInfo + "] Contagem geral atualizada.");
                } finally {
                    semaphore.release(); // Libera o acesso para outras threads
                }
            }

            System.out.println("[" + clienteInfo + "] Conexão encerrada. Total de linhas processadas: " + linhasProcessadasPelaThread);

        } catch (IOException | ClassNotFoundException | InterruptedException e) {
            System.err.println("[" + clienteInfo + "] Erro na WorkerThread: " + e.getMessage());
        }
    }
}
