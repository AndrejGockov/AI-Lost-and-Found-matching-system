package mk.finki.ukim.lost_and_found.service.domain.impl;

import com.google.cloud.translate.Translate;
import com.google.cloud.translate.TranslateOptions;
import com.google.cloud.translate.Translation;
import mk.finki.ukim.lost_and_found.service.domain.GoogleTranslateService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class GoogleTranslateServiceImpl implements GoogleTranslateService {

    private final Translate translate;

    public GoogleTranslateServiceImpl(@Value("${google.translate.api-key}") String apiKey) {
        this.translate = TranslateOptions.newBuilder()
                .setApiKey(apiKey)
                .build()
                .getService();
    }

    @Override
    public String translateTextForEmbedding(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }

        Translation translation = translate.translate(
                text,
                Translate.TranslateOption.targetLanguage("en"),
                Translate.TranslateOption.format("text")
        );

        return translation.getTranslatedText();
    }
}