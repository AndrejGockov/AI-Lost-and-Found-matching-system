package mk.finki.ukim.lost_and_found.service.domain.impl;

import mk.finki.ukim.lost_and_found.service.domain.EmbeddingClientService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.util.List;

@Service
public class EmbeddingClientServiceImpl implements EmbeddingClientService {

    private final RestClient restClient;

    public EmbeddingClientServiceImpl(@Value("${embedding.service.url:http://localhost:8000}") String baseUrl) {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .build();

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(new JdkClientHttpRequestFactory(httpClient))
                .build();
    }

    @Override
    public double[] generateEmbedding(String text) {
        EmbedResponse response = restClient.post()
                .uri("/embed")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new EmbedRequest(text))
                .retrieve()
                .body(EmbedResponse.class);

        if (response == null || response.embedding() == null || response.embedding().length == 0) {
            throw new IllegalStateException("Empty embedding returned from Python service");
        }

        return response.embedding();
    }

    @Override
    public List<double[]> generateEmbeddingsBatch(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            return List.of();
        }

        BatchEmbedResponse response = restClient.post()
                .uri("/embed/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new BatchEmbedRequest(texts))
                .retrieve()
                .body(BatchEmbedResponse.class);

        if (response == null || response.embeddings() == null || response.embeddings().size() != texts.size()) {
            throw new IllegalStateException("Batch embedding response size mismatch from Python service");
        }

        return response.embeddings();
    }
}
