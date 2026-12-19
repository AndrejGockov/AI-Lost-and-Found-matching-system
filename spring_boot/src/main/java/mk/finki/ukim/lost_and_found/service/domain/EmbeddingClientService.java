package mk.finki.ukim.lost_and_found.service.domain;

import java.util.List;

public interface EmbeddingClientService {

    double[] generateEmbedding(String text);

    List<double[]> generateEmbeddingsBatch(List<String> texts);

    record EmbedRequest(String text) {}

    record EmbedResponse(double[] embedding) {}

    record BatchEmbedRequest(List<String> texts) {}

    record BatchEmbedResponse(List<double[]> embeddings) {}
}
