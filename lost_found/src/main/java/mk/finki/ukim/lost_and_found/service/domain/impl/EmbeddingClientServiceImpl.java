package mk.finki.ukim.lost_and_found.service.domain.impl;

import mk.finki.ukim.lost_and_found.service.domain.EmbeddingClientService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.util.Base64;
import java.util.List;
import java.time.Duration;

@Service
public class EmbeddingClientServiceImpl implements EmbeddingClientService {

    private final RestClient restClient;

    public EmbeddingClientServiceImpl(@Value("${EMBEDDING_SERVICE_URL:http://localhost:8000}") String baseUrl) {

        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(60));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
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

    // In EmbeddingClientServiceImpl
    @Override
    public double[] generateImageEmbedding(byte[] imageBytes) {
        String encoded = Base64.getEncoder().encodeToString(imageBytes);
        EmbedResponse response = restClient.post()
                .uri("/embed/image")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ImageEmbedRequest(encoded))
                .retrieve()
                .body(EmbedResponse.class);

        if (response == null || response.embedding() == null || response.embedding().length == 0) {
            throw new IllegalStateException("Empty image embedding returned from Python service");
        }
        return response.embedding();
    }

    @Override
    public List<double[]> generateImageEmbeddingsBatch(List<byte[]> imageBytesList) {
        if (imageBytesList == null || imageBytesList.isEmpty()) {
            return List.of();
        }

        List<String> encodedList = imageBytesList.stream()
                .map(bytes -> Base64.getEncoder().encodeToString(bytes))
                .toList();

        BatchEmbedResponse response = restClient.post()
                .uri("/embed/image/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new BatchImageEmbedRequest(encodedList))
                .retrieve()
                .body(BatchEmbedResponse.class);

        if (response == null || response.embeddings() == null || response.embeddings().size() != encodedList.size()) {
            throw new IllegalStateException("Batch image embedding response size mismatch");
        }
        return response.embeddings();
    }

}
