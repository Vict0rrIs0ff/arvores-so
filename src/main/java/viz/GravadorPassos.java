package viz;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * "Filma" uma árvore: a cada passo avisado pelo observador da árvore, salva
 * um arquivo {@code 001_descricao.dot}. Depois, {@link #renderizarTodos()}
 * transforma tudo em PNG — dá para passar como slides ou como "filminho".
 */
public class GravadorPassos {

    private final Path pasta;
    private final Function<String, String> geradorDot;   // título -> texto DOT do estado atual
    private final List<Path> arquivos = new ArrayList<>();
    private int numero;

    /**
     * @param pasta onde salvar
     * @param geradorDot função que recebe o título do passo e devolve o DOT da árvore AGORA
     */
    public GravadorPassos(Path pasta, Function<String, String> geradorDot) {
        this.pasta = pasta;
        this.geradorDot = geradorDot;
    }

    /** Use como observador: {@code arvore.setObservador(gravador::passo)}. */
    public void passo(String descricao) {
        numero++;
        String nome = String.format("%03d_%s.dot", numero, slug(descricao));
        try {
            arquivos.add(ExportadorDot.salvar(geradorDot.apply(numero + ". " + descricao), pasta.resolve(nome)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String slug(String s) {
        String base = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase()
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_|_$", "");
        return base.length() > 50 ? base.substring(0, 50) : base;
    }

    /** @return quantas imagens foram geradas (0 se não há Graphviz). */
    public int renderizarTodos() {
        int ok = 0;
        for (Path p : arquivos) {
            if (ExportadorDot.renderizar(p, "png") != null) {
                ok++;
            }
        }
        return ok;
    }

    public List<Path> getArquivos() { return arquivos; }
}
