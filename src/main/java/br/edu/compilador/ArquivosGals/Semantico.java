package br.edu.compilador.ArquivosGals;

import java.util.*;

/**
 * Analisador semantico e gerador de codigo intermediario (IL).
 *
 * Implementa as acoes do "esquema de traducao" fornecido.
 * O codigo do corpo e mantido separado das declaracoes locais para que
 * .locals seja emitido antes das instrucoes do metodo.
 *
 * Observacao: a implementacao considera que os identificadores seguem os
 * prefixos i_, f_, s_ e b_, conforme o esquema da disciplina.
 */
public class Semantico implements Constants {

    private static class Simbolo {
        final String nome;
        final String tipoFonte;
        final int tamanho;       // 0 = escalar; > 0 = vetor
        final int indiceLocal;
        boolean usado = false;

        Simbolo(String nome, String tipoFonte, int tamanho, int indiceLocal) {
            this.nome = nome;
            this.tipoFonte = tipoFonte;
            this.tamanho = tamanho;
            this.indiceLocal = indiceLocal;
        }

        boolean ehVetor() {
            return tamanho > 0;
        }

        String tipoIL() {
            // No esquema, int64 da linguagem fonte e representado como float64
            // durante os calculos em IL.
            switch (tipoFonte) {
                case "int64":   return ehVetor() ? "int64[]" : "int64";
                case "float64": return ehVetor() ? "float64[]" : "float64";
                case "string":  return ehVetor() ? "string[]" : "string";
                case "bool":    return ehVetor() ? "bool[]" : "bool";
                default:        return ehVetor() ? "float64[]" : "float64";
            }
        }
    }

    private final StringBuilder codigoObjeto = new StringBuilder();
    private final StringBuilder declaracoesLocais = new StringBuilder();
    private final StringBuilder corpo = new StringBuilder();

    private final Stack<String> pilhaTipos = new Stack<>();
    private final Stack<String> pilhaRotulos = new Stack<>();
    private final Stack<Boolean> selecaoComAlternativa = new Stack<>();
    private final Map<String, Simbolo> tabelaSimbolos = new LinkedHashMap<>();

    private final Stack<String> pilhaIdentificadoresVetor = new Stack<>();

    private String identificador = "";
    private int posicaoAtual = 0;
    private String operadorRelacional = "";
    private String indiceVetorTemporario = null;
    private int proximoLocal = 0;
    private int proximoRotulo = 0;

    public void executeAction(int action, Token token) throws SemanticError {
        posicaoAtual = (token != null) ? token.getPosition() : 0;

        switch (action) {
            case 101: acao101(); break;
            case 102: acao102(); break;

            case 103: acao103(token); break;
            case 104: acao104(); break;
            case 105: acao105(token); break;
            case 106: acao106(); break;
            case 107: acao107(); break;
            case 108: acao108(); break;
            case 109: acao109(); break;
            case 110: acao110(token); break;
            case 111: acao111(); break;
            case 112: acao112(token); break;
            case 113: acao113(); break;
            case 114: acao114(token); break;
            case 115: acao115(); break;
            case 116: acao116(); break;
            case 117: acao117(); break;
            case 118: acao118(); break;
            case 119: acao119(); break;
            case 120: acao120(); break;
            case 121: acao121(token); break;
            case 122: acao122(); break;
            case 123: acao123(); break;
            case 124: acao124(); break;
            case 125: acao125(); break;
            case 126: acao126(); break;
            case 127: acao127(token); break;
            case 128: acao128(token); break;
            case 129: acao129(token); break;
            case 130: acao130(token); break;
            case 131: acao131(); break;
            case 132: acao132(); break;
            case 133: acao133(); break;
            case 134: acao134(); break;

            default:
                break;
        }
    }

    // ---------------------------------------------------------------------
    // Infraestrutura
    // ---------------------------------------------------------------------

    private void acao101() {
        codigoObjeto.setLength(0);
        declaracoesLocais.setLength(0);
        corpo.setLength(0);

        codigoObjeto.append(".assembly extern mscorlib {}\n");
        codigoObjeto.append(".assembly _codigo_objeto{}\n");
        codigoObjeto.append(".module _codigo_objeto.exe\n\n");
        codigoObjeto.append(".class public _codigo_objeto{\n");
        codigoObjeto.append(".method static public void _principal(){\n");
        codigoObjeto.append(".entrypoint\n");
    }


    private void acao102() throws SemanticError {
        for (Simbolo sim : tabelaSimbolos.values()) {
            if (!sim.usado) {
                throw new SemanticError(sim.nome + " identificador declarado, n\u00e3o utilizado", posicaoAtual);
            }
        }
        corpo.append("ret\n");
    }

    private String novoRotulo() {
        return "L" + (proximoRotulo++);
    }

    private String tipoDoIdentificador(String nome) {
        if (nome == null || nome.length() < 2) {
            return "float64";
        }
        if (nome.startsWith("i_")) return "int64";
        if (nome.startsWith("f_")) return "float64";
        if (nome.startsWith("s_")) return "string";
        if (nome.startsWith("b_")) return "bool";
        return "float64";
    }

    private Simbolo obterSimboloAtual() throws SemanticError {
        // O esquema garante que o identificador foi declarado.
        return tabelaSimbolos.get(identificador);
    }

    private void declarar(String nome, int tamanho) {
        String tipo = tipoDoIdentificador(nome);
        Simbolo simbolo = new Simbolo(nome, tipo, tamanho, proximoLocal++);
        tabelaSimbolos.put(nome, simbolo);

        String tipoIL = simbolo.tipoIL();
        declaracoesLocais.append("[").append(simbolo.indiceLocal).append("] ")
                .append(tipoIL).append(" V_").append(nome).append(",\n");

        if (simbolo.ehVetor()) {
            corpo.append("ldc.i4 ").append(tamanho).append("\n");
            corpo.append("newarr ").append(tipoElementoIL(tipo)).append("\n");
            corpo.append("stloc ").append(simbolo.indiceLocal).append("\n");
        }
    }

    private String tipoElementoIL(String tipo) {
        switch (tipo) {
            case "int64": return "int64";
            case "string": return "string";
            case "bool": return "bool";
            default: return "float64";
        }
    }

    private String instrucaoCarregar(Simbolo s) {
        return "ldloc " + s.indiceLocal + "\n";
    }

    private String instrucaoArmazenar(Simbolo s) {
        return "stloc " + s.indiceLocal + "\n";
    }

    private void emitirConversaoParaFloatSeInt(String tipo) {
        if ("int64".equals(tipo)) corpo.append("conv.r8\n");
    }

    private void emitirConversaoParaIntSeInt(String tipo) {
        if ("int64".equals(tipo)) corpo.append("conv.i8\n");
    }

    private String tipoNumericoResultante(String t1, String t2) {
        return ("int64".equals(t1) && "int64".equals(t2)) ? "int64" : "float64";
    }

    private void emitirComparacao(String operador) {
        switch (operador) {
            case "=":
                corpo.append("ceq\n");
                break;
            case "<>":
                corpo.append("ceq\n");
                corpo.append("ldc.i4.1\n");
                corpo.append("xor\n");
                break;
            case "<":
                corpo.append("clt\n");
                break;
            case ">":
                corpo.append("cgt\n");
                break;
            default:
                corpo.append("ceq\n");
        }
    }

    private boolean tokenIndicaTrue(Token token) {
        return token != null && token.getLexeme() != null
                && token.getLexeme().toLowerCase().contains("true");
    }

    // ---------------------------------------------------------------------
    // Declaracoes e comandos
    // ---------------------------------------------------------------------

    private void acao103(Token token) {
        identificador = token.getLexeme();
    }

    // #104: declaracao de variavel escalar
    private void acao104() {
        declarar(identificador, 0);
    }

    // #105: declaracao de vetor
    private void acao105(Token token) {
        int tamanho = Integer.parseInt(token.getLexeme());
        declarar(identificador, tamanho);
    }

    // #106: final da atribuicao
    private void acao106() throws SemanticError {
        String tipoExpressao = pilhaTipos.pop();
        Simbolo s = obterSimboloAtual();
        s.usado = true;

        emitirConversaoParaIntSeInt(tipoExpressao);
        if (s.ehVetor()) {
            // O indice foi carregado pela acao #134. O valor esta no topo.
            corpo.append("stelem ").append(tipoElementoIL(s.tipoFonte)).append("\n");
        } else {
            corpo.append(instrucaoArmazenar(s));
        }
        indiceVetorTemporario = null;
    }

    // #107: antes de analisar o indice de um vetor no lado esquerdo
    private void acao107() throws SemanticError {
        Simbolo s = obterSimboloAtual();
        corpo.append(instrucaoCarregar(s));
    }

    // #108: comando de entrada (in)
    private void acao108() throws SemanticError {
        Simbolo s = obterSimboloAtual();
        s.usado = true;

        corpo.append("call string [mscorlib]System.Console::ReadLine()\n");
        if ("int64".equals(s.tipoFonte)) {
            corpo.append("call int64 [mscorlib]System.Int64::Parse(string)\n");
        } else if ("float64".equals(s.tipoFonte)) {
            corpo.append("call float64 [mscorlib]System.Double::Parse(string)\n");
        } else if ("bool".equals(s.tipoFonte)) {
            corpo.append("call bool [mscorlib]System.Boolean::Parse(string)\n");
        }

        if (s.ehVetor()) {
            // Para vetor, #107/#134 deixam o endereco e o indice na pilha.
            corpo.append("stelem ").append(tipoElementoIL(s.tipoFonte)).append("\n");
        } else {
            corpo.append(instrucaoArmazenar(s));
        }
        indiceVetorTemporario = null;
    }

    // #109: comando de saida
    private void acao109() {
        String tipo = pilhaTipos.pop();
        emitirConversaoParaIntSeInt(tipo);
        corpo.append("call void [mscorlib]System.Console::Write(")
                .append(tipo).append(")\n");
    }

    // ---------------------------------------------------------------------
    // Selecao e repeticao
    // ---------------------------------------------------------------------

    // #110: testa a condicao do if. O token identifica isTrueDo/isFalseDo.
    private void acao110(Token token) {
        pilhaTipos.pop();
        String rotuloDesvio = novoRotulo();
        String rotuloFim = novoRotulo();
        pilhaRotulos.push(rotuloFim);
        pilhaRotulos.push(rotuloDesvio);
        selecaoComAlternativa.push(false);

        if (tokenIndicaTrue(token)) {
            corpo.append("brfalse ").append(rotuloDesvio).append("\n");
        } else {
            corpo.append("brtrue ").append(rotuloDesvio).append("\n");
        }
    }

    // #111: fim do if (com ou sem ramo alternativo)
    private void acao111() {
        if (pilhaRotulos.size() >= 2) {
            String desvio = pilhaRotulos.pop();
            String fim = pilhaRotulos.pop();
            boolean temAlternativa = !selecaoComAlternativa.isEmpty() && selecaoComAlternativa.pop();
            if (!temAlternativa) {
                corpo.append("br ").append(fim).append("\n");
                corpo.append(desvio).append(":\n");
            }
            corpo.append(fim).append(":\n");
        }
    }

    // #112: inicio do ramo alternativo
    private void acao112(Token token) {
        if (pilhaRotulos.size() >= 2) {
            String desvio = pilhaRotulos.peek();
            String fim = pilhaRotulos.get(pilhaRotulos.size() - 2);
            if (!selecaoComAlternativa.isEmpty()) {
                selecaoComAlternativa.pop();
                selecaoComAlternativa.push(true);
            }
            corpo.append("br ").append(fim).append("\n");
            corpo.append(desvio).append(":\n");
        }
    }

    // #113: marca inicio do while
    private void acao113() {
        String inicio = novoRotulo();
        String fim = novoRotulo();
        pilhaRotulos.push(inicio);
        pilhaRotulos.push(fim);
        corpo.append(inicio).append(":\n");
    }

    // #114: testa a condicao do while
    private void acao114(Token token) {
        pilhaTipos.pop();
        String fim = pilhaRotulos.peek();
        if (tokenIndicaTrue(token)) {
            corpo.append("brfalse ").append(fim).append("\n");
        } else {
            corpo.append("brtrue ").append(fim).append("\n");
        }
    }

    // #115: final do while
    private void acao115() {
        if (pilhaRotulos.size() >= 2) {
            String fim = pilhaRotulos.pop();
            String inicio = pilhaRotulos.pop();
            corpo.append("br ").append(inicio).append("\n");
            corpo.append(fim).append(":\n");
        }
    }

    // ---------------------------------------------------------------------
    // Operadores logicos, relacionais e constantes
    // ---------------------------------------------------------------------

    private void acao116() {
        pilhaTipos.pop();
        pilhaTipos.pop();
        pilhaTipos.push("bool");
        corpo.append("and\n");
    }

    // #117: operador logico or. Verificacao semantica 02: os dois operandos
    // devem ser bool; caso contrario, encerra com erro semantico.
    private void acao117() throws SemanticError {
        String tipo2 = pilhaTipos.pop();
        String tipo1 = pilhaTipos.pop();
        if (!"bool".equals(tipo1) || !"bool".equals(tipo2)) {
            throw new SemanticError("tipos incompat\u00edveis em operador l\u00f3gico or", posicaoAtual);
        }
        pilhaTipos.push("bool");
        corpo.append("or\n");
    }

    private void acao118() {
        pilhaTipos.push("bool");
        corpo.append("ldc.i4.1\n");
    }

    private void acao119() {
        pilhaTipos.push("bool");
        corpo.append("ldc.i4.0\n");
    }

    private void acao120() {
        pilhaTipos.pop();
        pilhaTipos.push("bool");
        corpo.append("ldc.i4.1\n");
        corpo.append("xor\n");
    }

    private void acao121(Token token) {
        operadorRelacional = token.getLexeme();
    }

    private void acao122() {
        String tipo2 = pilhaTipos.pop();
        String tipo1 = pilhaTipos.pop();
        pilhaTipos.push("bool");

        // Comparacoes numericas entre int64/float64 usam a pilha float64.
        // Para strings, ceq atende igualdade/diferenca; operadores de ordem
        // exigiriam chamada a String::Compare.
        if ("string".equals(tipo1) && "string".equals(tipo2)
                && ("<".equals(operadorRelacional) || ">".equals(operadorRelacional))) {
            corpo.append("call int32 [mscorlib]System.String::Compare(string, string)\n");
            corpo.append("ldc.i4.0\n");
            if ("<".equals(operadorRelacional)) corpo.append("clt\n");
            else corpo.append("cgt\n");
        } else if ("string".equals(tipo1) && "string".equals(tipo2)) {
            corpo.append("call bool [mscorlib]System.String::op_Equality(string, string)\n");
            if ("<>".equals(operadorRelacional)) {
                corpo.append("ldc.i4.0\n");
                corpo.append("ceq\n");
            }
        } else {
            emitirComparacao(operadorRelacional);
        }
        operadorRelacional = "";
    }

    // ---------------------------------------------------------------------
    // Operadores aritmeticos
    // ---------------------------------------------------------------------

    private void acao123() {
        String t2 = pilhaTipos.pop();
        String t1 = pilhaTipos.pop();
        pilhaTipos.push(tipoNumericoResultante(t1, t2));
        corpo.append("add\n");
    }

    private void acao124() {
        String t2 = pilhaTipos.pop();
        String t1 = pilhaTipos.pop();
        pilhaTipos.push(tipoNumericoResultante(t1, t2));
        corpo.append("sub\n");
    }

    private void acao125() {
        String t2 = pilhaTipos.pop();
        String t1 = pilhaTipos.pop();
        pilhaTipos.push(tipoNumericoResultante(t1, t2));
        corpo.append("mul\n");
    }

    private void acao126() {
        pilhaTipos.pop();
        pilhaTipos.pop();
        pilhaTipos.push("float64");
        corpo.append("div\n");
    }

    // #127: carrega identificador em expressao
    // O identificador vem do token (previousToken), pois #103 nao ocorre em <fator>.
    private void acao127(Token token) throws SemanticError {
        Simbolo s = tabelaSimbolos.get(token.getLexeme());
        pilhaTipos.push(s.tipoFonte);

        if (s.ehVetor()) {
            // A leitura do vetor e concluida em #133 (pilha trata vetores aninhados).
            pilhaIdentificadoresVetor.push(s.nome);
            corpo.append(instrucaoCarregar(s));
        } else {
            corpo.append(instrucaoCarregar(s));
            emitirConversaoParaFloatSeInt(s.tipoFonte);
        }
    }

    // #128: constante inteira
    private void acao128(Token token) {
        pilhaTipos.push("int64");
        corpo.append("ldc.i8 ").append(token.getLexeme()).append("\n");
        corpo.append("conv.r8\n");
    }

    // #129: constante float
    private void acao129(Token token) {
        pilhaTipos.push("float64");
        corpo.append("ldc.r8 ").append(token.getLexeme().replace(',', '.')).append("\n");
    }

    // #130: constante string
    private void acao130(Token token) {
        pilhaTipos.push("string");
        String literal = token.getLexeme();
        if (literal.length() >= 2 && literal.startsWith("\"") && literal.endsWith("\"")) {
            literal = literal.substring(1, literal.length() - 1);
        }
        literal = literal.replace("\\", "\\\\").replace("\"", "\\\"");
        corpo.append("ldstr \"").append(literal).append("\"\n");
    }

    private void acao131() {
        String tipo = pilhaTipos.pop();
        pilhaTipos.push(tipo);
        // O operador unario + nao altera o valor.
    }

    private void acao132() {
        String tipo = pilhaTipos.pop();
        pilhaTipos.push(tipo);
        corpo.append("ldc.r8 -1.0\n");
        corpo.append("mul\n");
    }

    // #133: final da leitura de um elemento de vetor em expressao
    private void acao133() throws SemanticError {
        Simbolo s = tabelaSimbolos.get(pilhaIdentificadoresVetor.pop());
        pilhaTipos.pop(); // tipo da expressao do indice; o tipo do vetor ja esta na pilha
        // A pilha IL contem: array, indice. O indice e convertido para int32.
        corpo.append("conv.i4\n");
        corpo.append("ldelem ").append(tipoElementoIL(s.tipoFonte)).append("\n");
        emitirConversaoParaFloatSeInt(s.tipoFonte);
    }

    // #134: final do indice no lado esquerdo de atribuicao/entrada.
    // O array ja foi carregado por #107; a expressao do indice esta no topo.
    private void acao134() {
        pilhaTipos.pop(); // tipo da expressao do indice
        corpo.append("conv.i4\n");
        indiceVetorTemporario = identificador;
    }

    // ---------------------------------------------------------------------
    // Resultado
    // ---------------------------------------------------------------------

    public String getCodigoObjeto() {
        StringBuilder resultado = new StringBuilder();
        resultado.append(codigoObjeto);
        if (proximoLocal > 0) {
            resultado.append(".locals init (\n");
            String locais = declaracoesLocais.toString();
            if (locais.endsWith(",\n")) {
                locais = locais.substring(0, locais.length() - 2) + "\n";
            }
            resultado.append(locais);
            resultado.append(")\n");
        }
        resultado.append(corpo);
        resultado.append("}\n");
        resultado.append("}\n");
        return resultado.toString();
    }
}
