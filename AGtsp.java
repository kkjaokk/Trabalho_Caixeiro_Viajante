import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;
import java.util.Random;

public class AGtsp {

    ArrayList<Cidade> cidades = new ArrayList<>();
    private int tamPopulacao;
    private int tamCromossomo = 0;
    private int probMutacao;
    private int qtdeCruzamentos;
    private int numeroGeracoes;
    private ArrayList<ArrayList<Cidade>> populacao = new ArrayList<>();
    private ArrayList<Integer> roletaVirtual = new ArrayList<>();
    private Random random = new Random();

    public AGtsp(int tamPopulacao, int probMutacao, int qtdeCruzamentos, int numeroGeracoes) {
        this.tamPopulacao = tamPopulacao;
        this.probMutacao = probMutacao;
        this.qtdeCruzamentos = qtdeCruzamentos;
        this.numeroGeracoes = numeroGeracoes;
    }

    public void executar() {
        criarPopulacao();

        for (int i = 0; i < this.numeroGeracoes; i++) {
            operadoresGeneticos();

            int melhorDaGeracao = obterMelhor();
            double distanciaAtual = 1.0 / fitness(populacao.get(melhorDaGeracao));
            System.out.printf(Locale.forLanguageTag("pt-BR"),
                    "Geração %d -> Melhor distância: %.2f%n", (i + 1), distanciaAtual);
        }

        int melhor = obterMelhor();
        System.out.println("\nMelhor solução encontrada:");
        mostrarRota(populacao.get(melhor));
    }

    public void carregarCidades(String arquivo) {
        String linha;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(arquivo), "UTF-8"))) {
            while ((linha = br.readLine()) != null) {
                String[] dados = linha.split(",");
                String nome = dados[0].trim();
                double x = Double.parseDouble(dados[1]);
                double y = Double.parseDouble(dados[2]);
                Cidade cidade = new Cidade(nome, x, y);
                cidades.add(cidade); // você deve criar a lista cidades: ArrayList<Cidade>
                System.out.println("Carregada: " + cidade);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        this.tamCromossomo = this.cidades.size();
    }

    private ArrayList<Cidade> criarCromossomo() {
        ArrayList<Cidade> cromossomo = new ArrayList<>(this.cidades);
        Collections.shuffle(cromossomo);
        return cromossomo;
    }

    private void criarPopulacao() {
        this.populacao.clear();
        for (int i = 0; i < this.tamPopulacao; i++) {
            this.populacao.add(criarCromossomo());
        }
    }

    private void mostraPopulacao() {
        for (int i = 0; i < this.populacao.size(); i++) {
            ArrayList<Cidade> individuo = this.populacao.get(i);
            double distancia = 1.0 / fitness(individuo);
            System.out.printf(Locale.forLanguageTag("pt-BR"),
                    "Indivíduo %d | Distância: %.2f | Fitness: %.6f%n",
                    i, distancia, fitness(individuo));
        }
        System.out.println("-------------------------------");
    }

    private double calcularDistancia(Cidade a, Cidade b) {
        double dx = a.getX() - b.getX();
        double dy = a.getY() - b.getY();
        return Math.sqrt(dx * dx + dy * dy);
    }

    private double fitness(ArrayList<Cidade> cromossomo) {
        double distanciaTotal = 0;

        // Somar as distâncias entre cidades consecutivas na rota
        for (int i = 0; i < cromossomo.size() - 1; i++) {
            distanciaTotal += calcularDistancia(cromossomo.get(i), cromossomo.get(i + 1));
        }

        // Somar a distância de volta da última cidade para a primeira (ciclo fechado)
        distanciaTotal += calcularDistancia(cromossomo.get(cromossomo.size() - 1), cromossomo.get(0));

        // Quanto menor a distância, melhor, assim retornamos o inverso.
        return (1.0 / distanciaTotal);
    }

    //------------------------------
    private void gerarRoleta() {
        this.roletaVirtual.clear();

        double fitnessTotal = 0;
        double[] fitnessIndividuos = new double[this.populacao.size()];

        for (int i = 0; i < this.populacao.size(); i++) {
            fitnessIndividuos[i] = fitness(this.populacao.get(i));
            fitnessTotal += fitnessIndividuos[i];
        }

        // Cada indivíduo recebe uma quantidade de "fatias" na roleta
        // proporcional ao seu fitness (quanto melhor, mais fatias).
        for (int i = 0; i < this.populacao.size(); i++) {
            int fatias = (int) Math.round((fitnessIndividuos[i] / fitnessTotal) * 1000);
            fatias = Math.max(fatias, 1); // garante ao menos 1 chance para cada indivíduo
            for (int j = 0; j < fatias; j++) {
                this.roletaVirtual.add(i);
            }
        }
    }

    private int roleta() {
        if (this.roletaVirtual.isEmpty()) {
            return random.nextInt(this.populacao.size());
        }
        int indiceSorteado = random.nextInt(this.roletaVirtual.size());
        return this.roletaVirtual.get(indiceSorteado);
    }
    //------------------------------

    public ArrayList<ArrayList<Cidade>> cruzamentoPMX(ArrayList<Cidade> pai1, ArrayList<Cidade> pai2) {
        int tamanho = pai1.size();
        Random rand = new Random();

        // Gerar dois pontos de corte distintos
        int corte1 = rand.nextInt(tamanho);
        int corte2 = rand.nextInt(tamanho);
        if (corte1 > corte2) {
            int temp = corte1;
            corte1 = corte2;
            corte2 = temp;
        }

        // Inicializar filhos com valores nulos
        ArrayList<Cidade> filho1 = new ArrayList<>(Collections.nCopies(tamanho, null));
        ArrayList<Cidade> filho2 = new ArrayList<>(Collections.nCopies(tamanho, null));

        // Copiar segmento entre os cortes
        for (int i = corte1; i <= corte2; i++) {
            filho1.set(i, pai2.get(i));
            filho2.set(i, pai1.get(i));
        }

        // Preencher o restante dos genes respeitando a permutação
        preencherPMX(filho1, pai1, pai2);
        preencherPMX(filho2, pai2, pai1);

        // Retornar os filhos
        ArrayList<ArrayList<Cidade>> filhos = new ArrayList<>();
        filhos.add(filho1);
        filhos.add(filho2);
        return filhos;
    }

    private void preencherPMX(ArrayList<Cidade> filho, ArrayList<Cidade> paiDeOrigem, ArrayList<Cidade> paiDoSegmento) {
        for (int i = 0; i < paiDeOrigem.size(); i++) {
            if (filho.get(i) == null) {
                Cidade geneAInserir = paiDeOrigem.get(i);
                while (filho.contains(geneAInserir)) {
                    int indexNoPaiSegmento = paiDoSegmento.indexOf(geneAInserir);
                    geneAInserir = paiDeOrigem.get(indexNoPaiSegmento);
                }
                filho.set(i, geneAInserir);
            }
        }
    }

    private void mutacao(ArrayList<Cidade> cromossomo) {
        int sorteio = random.nextInt(100);
        if (sorteio < this.probMutacao) {
            int pos1 = random.nextInt(cromossomo.size());
            int pos2 = random.nextInt(cromossomo.size());

            Cidade temp = cromossomo.get(pos1);
            cromossomo.set(pos1, cromossomo.get(pos2));
            cromossomo.set(pos2, temp);
        }
    }

    private int obterMelhor() {
        int melhor = 0;
        double melhorFitness = fitness(this.populacao.get(0));

        for (int i = 1; i < this.populacao.size(); i++) {
            double fitnessAtual = fitness(this.populacao.get(i));
            if (fitnessAtual > melhorFitness) {
                melhorFitness = fitnessAtual;
                melhor = i;
            }
        }
        return melhor;
    }

    private int obterPior() {
        int pior = 0;
        double piorFitness = fitness(this.populacao.get(0));

        for (int i = 1; i < this.populacao.size(); i++) {
            double fitnessAtual = fitness(this.populacao.get(i));
            if (fitnessAtual < piorFitness) {
                piorFitness = fitnessAtual;
                pior = i;
            }
        }
        return pior;
    }

    private void novaPopulacao() {
        ArrayList<ArrayList<Cidade>> novaGeracao = new ArrayList<>();

        // Elitismo: preserva o melhor indivíduo da geração atual
        int melhorAtual = obterMelhor();
        novaGeracao.add(new ArrayList<>(this.populacao.get(melhorAtual)));

        gerarRoleta();

        // Realiza a quantidade de cruzamentos definida na configuração do AG
        int cruzamentosFeitos = 0;
        while (cruzamentosFeitos < this.qtdeCruzamentos && novaGeracao.size() < this.tamPopulacao) {
            int idxPai1 = roleta();
            int idxPai2 = roleta();

            ArrayList<Cidade> pai1 = this.populacao.get(idxPai1);
            ArrayList<Cidade> pai2 = this.populacao.get(idxPai2);

            ArrayList<ArrayList<Cidade>> filhos = cruzamentoPMX(pai1, pai2);

            for (ArrayList<Cidade> filho : filhos) {
                mutacao(filho);
                if (novaGeracao.size() < this.tamPopulacao) {
                    novaGeracao.add(filho);
                }
            }
            cruzamentosFeitos++;
        }

        // Caso a nova geração ainda não tenha atingido o tamanho da população,
        // completa com cruzamentos adicionais selecionados pela roleta.
        while (novaGeracao.size() < this.tamPopulacao) {
            int idxPai1 = roleta();
            int idxPai2 = roleta();

            ArrayList<ArrayList<Cidade>> filhos = cruzamentoPMX(
                    this.populacao.get(idxPai1), this.populacao.get(idxPai2));

            for (ArrayList<Cidade> filho : filhos) {
                mutacao(filho);
                if (novaGeracao.size() < this.tamPopulacao) {
                    novaGeracao.add(filho);
                }
            }
        }

        this.populacao = novaGeracao;
    }

    private void operadoresGeneticos() {
        novaPopulacao();
    }

    private void mostrarRota(ArrayList<Cidade> rota) {
        StringBuilder sb = new StringBuilder("Rota:\n");
        for (Cidade cidade : rota) {
            sb.append(cidade.getNome()).append(" -> ");
        }
        sb.append(rota.get(0).getNome()); // retorna à cidade inicial
        System.out.println(sb.toString());

        double distanciaTotal = 1.0 / fitness(rota);
        System.out.printf(Locale.forLanguageTag("pt-BR"), "Distância total: %.2f%n", distanciaTotal);
    }

    public static void main(String[] args) throws Exception {
        // Garante que acentos sejam exibidos corretamente no console, independente do sistema operacional
        System.setOut(new java.io.PrintStream(System.out, true, "UTF-8"));

        AGtsp ag = new AGtsp(50, 5, 10, 100); // população, mutação, cruzamentos, gerações
        ag.carregarCidades("cidades.csv"); // caminho do arquivo CSV
        ag.executar();
    }

}
