package mk.finki.ukim.lost_and_found.service.domain;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public interface EmbeddingClientService {

    double[] generateEmbedding(String text);

    List<double[]> generateEmbeddingsBatch(List<String> texts);

    double[] generateImageEmbedding(byte[] imageBytes);

    List<double[]> generateImageEmbeddingsBatch(List<byte[]> imageBytesList);

    // Text
    record EmbedRequest(String text) {}

    record BatchEmbedRequest(List<String> texts) {}

    // Image: the JSON field names must match the Python models (image_base64 / images_base64)
    record ImageEmbedRequest(@JsonProperty("image_base64") String imageBase64) {}

    record BatchImageEmbedRequest(@JsonProperty("images_base64") List<String> imagesBase64) {}

    // Shared responses
    record EmbedResponse(double[] embedding) {}

    record BatchEmbedResponse(List<double[]> embeddings) {}
}