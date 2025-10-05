package org.example.client;

import java.io.*;
import java.net.Socket;

public class Client {
    private static final String HOST = "localhost";
    private static final int PORT = 12345;
    private static final int MAX_VALOR = 300;

    public static void main(String[] args) {
        System.out.println("Cliente iniciado. Conectando ao servidor em " + HOST + ":" + PORT + "...");

        // Use argumentos de linha de comando para permitir que vários clientes rodem
        if (args.length > 0) {
            System.out.println("ID do Cliente: " + args[0]);
        }

        try (
                Socket socket = new Socket(HOST, PORT);
                // Os Object Streams DEVE ser inicializados na mesma ordem no Servidor e Cliente
                ObjectOutputStream saida = new ObjectOutputStream(socket.getOutputStream());
                ObjectInputStream entrada = new ObjectInputStream(socket.getInputStream());
        ) {
            System.out.println("Conexão estabelecida com sucesso. Aguardando trabalho...");

            // Loop de processamento: Receber pacote -> Processar -> Enviar resultado
            while (true) {
                // 1. Recebe o fragmento da matriz (pacote de trabalho)
                int[][] fragmento = (int[][]) entrada.readObject();

                if (fragmento == null) {
                    System.out.println("Servidor sinalizou: Não há mais trabalho. Encerrando Cliente.");
                    break;
                }

                // 2. Processa a contagem
                System.out.println("Recebeu pacote de " + fragmento.length + " linhas. Processando...");
                int[] contagem = contarOcorrencias(fragmento);

                // 3. Envia o vetor de contagem de volta ao servidor
                saida.writeObject(contagem);
                System.out.println("Resultado enviado. Aguardando próximo pacote...");
            }

        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Erro na comunicação ou processamento do Servidor: " + e.getMessage());
        }
    }

    private static int[] contarOcorrencias(int[][] fragmento) {
        int[] contagemLocal = new int[MAX_VALOR + 1];

        for (int[] linha : fragmento) {
            for (int numero : linha) {
                // Assume que os números estão entre 1 e MAX_VALOR (300)
                if (numero >= 1 && numero <= MAX_VALOR) {
                    contagemLocal[numero]++;
                }
            }
        }
        return contagemLocal;
    }
}


