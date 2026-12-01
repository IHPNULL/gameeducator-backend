package org.facens.grupo_6_gameeducator.ia.adaptador;

import org.facens.grupo_6_gameeducator.ia.IaIndisponivelException;
import org.facens.grupo_6_gameeducator.ia.PedidoDeRecomendacao;
import org.facens.grupo_6_gameeducator.ia.PerguntaAoAssistente;
import org.facens.grupo_6_gameeducator.ia.RecomendacoesDaIa;
import org.facens.grupo_6_gameeducator.ia.RespostaDoAssistente;
import org.facens.grupo_6_gameeducator.ia.ServicoDeIa;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Adaptador HTTP/JSON para o FastAPI. Os timeouts vem dos RestClients montados em IaConfig.
 *
 * <p>Recomendacao e assistente usam clientes separados: a recomendacao fica no caminho da tela de
 * missoes e mantem o timeout curto; o assistente pode gerar a resposta com o LLM local e recebe um
 * timeout proprio, maior. Os dois continuam limitados e atras do mesmo disjuntor (ASR-06).
 */
public class ClienteHttpIa implements ServicoDeIa {

    private final RestClient recomendacao;
    private final RestClient assistente;

    public ClienteHttpIa(RestClient restClient) {
        this(restClient, restClient);
    }

    public ClienteHttpIa(RestClient recomendacao, RestClient assistente) {
        this.recomendacao = recomendacao;
        this.assistente = assistente;
    }

    @Override
    public RecomendacoesDaIa recomendar(PedidoDeRecomendacao pedido) {
        return post(recomendacao, "/recomendacoes", pedido, RecomendacoesDaIa.class);
    }

    @Override
    public RespostaDoAssistente perguntar(PerguntaAoAssistente pergunta) {
        return post(assistente, "/assistente/perguntas", pergunta, RespostaDoAssistente.class);
    }

    private <T> T post(RestClient cliente, String caminho, Object corpo, Class<T> tipo) {
        try {
            T resposta = cliente.post().uri(caminho).body(corpo).retrieve().body(tipo);
            if (resposta == null) {
                throw new IaIndisponivelException("Servico de IA respondeu sem corpo em " + caminho, null);
            }
            return resposta;
        } catch (RestClientException e) {
            throw new IaIndisponivelException("Falha ao chamar o servico de IA em " + caminho + ": " + e.getMessage(), e);
        }
    }
}
