package org.example.commom;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;

public class MonitorGrafico extends JPanel {

    private final List<Long> historicoContagem = new ArrayList<>();
    private final int[] contagemGeral;
    private final Semaphore semaphore; // Semáforo para acesso seguro ao vetor de contagem
    private final int LINHAS_MAX;
    private final int COLUNAS_MAX;

    // Constantes de desenho
    private static final int PADDING = 25;
    private static final int LABEL_PADDING = 25;
    private static final Color COR_LINHA = new Color(44, 102, 230, 180);

    public MonitorGrafico(int[] contagemGeral, Semaphore semaphore, int linhas, int colunas) {
        this.contagemGeral = contagemGeral;
        this.semaphore = semaphore;
        this.LINHAS_MAX = linhas;
        this.COLUNAS_MAX = colunas;
        setPreferredSize(new Dimension(800, 600));
        setBackground(Color.WHITE);
    }

    /**
     * Adiciona o total da contagem ao histórico, usando o semáforo.
     */
    public void atualizarDados() {
        long contagemAtual = 0;

        try {
            semaphore.acquire(); // Adquire o lock para ler o recurso compartilhado
            try {
                for (int i = 1; i < contagemGeral.length; i++) {
                    contagemAtual += contagemGeral[i];
                }
            } finally {
                semaphore.release(); // Libera o lock
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        historicoContagem.add(contagemAtual);
        repaint(); // Solicita o redesenho do painel
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (historicoContagem.isEmpty()) return;

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();

        // Área de desenho
        int desenhoW = width - 2 * PADDING - LABEL_PADDING;
        int desenhoH = height - 2 * PADDING - LABEL_PADDING;

        // Eixos
        g2.setColor(Color.BLACK);
        g2.drawLine(PADDING + LABEL_PADDING, height - PADDING - LABEL_PADDING, PADDING + LABEL_PADDING + desenhoW, height - PADDING - LABEL_PADDING);
        g2.drawLine(PADDING + LABEL_PADDING, height - PADDING - LABEL_PADDING, PADDING + LABEL_PADDING, PADDING);

        // Escalando os dados
        long maxContagem = (long) LINHAS_MAX * COLUNAS_MAX; // Valor máximo (total de elementos)
        int maxHistorico = historicoContagem.size();

        // Desenha os pontos e as linhas
        List<Point> pontos = new ArrayList<>();
        for (int i = 0; i < maxHistorico; i++) {
            long contagem = historicoContagem.get(i);

            // X: Tempo (índice no histórico)
            int x = (int) (PADDING + LABEL_PADDING + (double) i * desenhoW / (maxHistorico > 1 ? maxHistorico - 1 : 1));

            // Y: Contagem (percentual do total)
            int y = (int) (height - PADDING - LABEL_PADDING - (double) contagem * desenhoH / maxContagem);

            pontos.add(new Point(x, y));

            // Desenha o ponto
            g2.setColor(Color.RED);
            g2.fillOval(x - 3, y - 3, 6, 6);
        }

        // Conecta os pontos com uma linha
        g2.setColor(COR_LINHA);
        g2.setStroke(new BasicStroke(2));
        for (int i = 0; i < pontos.size() - 1; i++) {
            Point p1 = pontos.get(i);
            Point p2 = pontos.get(i + 1);
            g2.drawLine(p1.x, p1.y, p2.x, p2.y);
        }

        // Rótulos do Eixo Y (Contagem)
        g2.setColor(Color.BLACK);
        g2.drawString("0", PADDING, height - PADDING - LABEL_PADDING);
        g2.drawString(String.valueOf(maxContagem), PADDING, PADDING + 5);

        // Título e Legendas
        g2.setFont(new Font("Arial", Font.BOLD, 14));
        g2.drawString("Evolução da Contagem Geral (Total de Elementos Processados)", width / 2 - 200, PADDING / 2);
    }
}
