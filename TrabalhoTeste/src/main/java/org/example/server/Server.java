package org.example.server;

import org.example.commom.MonitorGrafico;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Random;
import java.util.TimerTask;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.Timer;
import java.util.TimerTask;

public class Server {

    // --- Configurações do Sistema ---
    private static final int PORT = 12345;
    private static final int LINHAS = 100000;
    private static final int COLUNAS = 500;
    private static final int MAX_VALOR = 300; // Valores na matriz: 1 a 300
    private static final int TAMANHO_PACOTE = 10; // Fragmento enviado ao cliente (10 linhas)
    private static final int INTERVALO_ATUALIZACAO_MS = 1000; // Intervalo para o gráfico: 1 segundo

    // --- Recursos Compartilhados ---
    private static int[][] matriz = new int[LINHAS][COLUNAS];

    // Contador Geral: Vetor de 301 posições (índice 0 não usado)
    private static int[] contagemGeral = new int[MAX_VALOR + 1];

    // Controle da distribuição: Garante que cada pacote de 10 linhas seja enviado uma única vez
    private static AtomicInteger proximaLinhaInicial = new AtomicInteger(0);

    // Semáforo para Sincronização: Apenas 1 thread por vez pode atualizar contagemGeral
    private static final Semaphore semaphore = new Semaphore(1);

    public static void main(String[] args) {

        // 1. Inicialização da Matriz e Recursos
        inicializarMatriz();

        // 2. Configuração da Interface Gráfica (Swing)
        MonitorGrafico grafico = new MonitorGrafico(contagemGeral, semaphore, LINHAS, COLUNAS);

        // Garante que a GUI seja inicializada na Thread de Despacho de Eventos do Swing (EDT)
        SwingUtilities.invokeLater(() -> criarEExibirGUI(grafico));

        // 3. Inicia o Timer para atualizar o gráfico periodicamente
        iniciarTimerAtualizacao(grafico);

        System.out.println("Servidor iniciado. Matriz gerada. Aguardando clientes na porta " + PORT + "...");

        // 4. Loop Principal de Conexão (Aceitar Clientes)
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {

            while (true) {
                // Bloqueia a execução, aguardando uma nova conexão de cliente
                Socket clientSocket = serverSocket.accept();
                System.out.println("Cliente conectado de: " + clientSocket.getInetAddress());

                // Cria e inicia uma Thread de Atendimento (WorkerThread) para lidar com o cliente
                WorkerThread worker = new WorkerThread(
                        clientSocket, matriz, contagemGeral, proximaLinhaInicial, semaphore,
                        LINHAS, COLUNAS, TAMANHO_PACOTE, MAX_VALOR
                );
                Thread t = new Thread(worker);
                t.start();
            }

        } catch (IOException e) {
            System.err.println("Servidor encerrado ou erro: " + e.getMessage());
        } finally {
            // Exibe o resultado final após o encerramento (normal ou por erro)
            exibirContagemFinal();
        }
    }

    /**
     * Preenche a matriz com números inteiros aleatórios (1 a MAX_VALOR).
     */
    private static void inicializarMatriz() {
        Random rand = new Random();
        for (int i = 0; i < LINHAS; i++) {
            for (int j = 0; j < COLUNAS; j++) {
                // Números entre 1 e 300 (incluídos)
                matriz[i][j] = rand.nextInt(MAX_VALOR) + 1;
            }
        }
    }

    /**
     * Configura e exibe a janela do gráfico.
     */
    private static void criarEExibirGUI(MonitorGrafico grafico) {
        JFrame frame = new JFrame("Monitor de Contagem em Tempo Real (Contagem Total)");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(grafico);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    /**
     * Inicia o Timer para chamar o método de atualização do gráfico periodicamente.
     */
    private static void iniciarTimerAtualizacao(MonitorGrafico grafico) {
        Timer timer = new Timer(true); // Daemon thread
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                // Chama o método que lê os dados e força o redesenho do gráfico
                grafico.atualizarDados();
            }
        }, 0, INTERVALO_ATUALIZACAO_MS);
    }

    /**
     * Calcula e exibe a contagem final e verifica a integridade dos dados.
     */
    private static void exibirContagemFinal() {
        System.out.println("\n--- Contagem Final ---");
        long totalElementosContados = 0;
        long totalElementosEsperados = (long) LINHAS * COLUNAS;

        try {
            // Adquire o Semáforo para garantir que a leitura final não seja interrompida
            semaphore.acquire();
            try {
                for (int i = 1; i < contagemGeral.length; i++) {
                    System.out.println("Número " + i + ": " + contagemGeral[i] + " ocorrências");
                    totalElementosContados += contagemGeral[i];
                }
            } finally {
                semaphore.release();
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("\nTotal de elementos processados: " + totalElementosContados);
        System.out.println("Total de elementos esperados: " + totalElementosEsperados);

        if (totalElementosContados == totalElementosEsperados) {
            System.out.println("VERIFICAÇÃO: SUCESSO! Todos os elementos da matriz foram contados.");
        } else {
            System.err.println("VERIFICAÇÃO: FALHA! Inconsistência na contagem. Diferença: " + (totalElementosEsperados - totalElementosContados));
        }
    }
}


