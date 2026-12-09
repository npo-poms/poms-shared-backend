package nl.vpro.semantic;

import tools.jackson.databind.json.JsonMapper;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.logging.LoggingMeterRegistry;
import lombok.Data;
import lombok.SneakyThrows;
import lombok.extern.log4j.Log4j2;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;

import jakarta.annotation.PostConstruct;

import org.checkerframework.checker.nullness.qual.NonNull;
import org.checkerframework.checker.nullness.qual.Nullable;

import nl.vpro.jackson3.Jackson3Mapper;


/**
 * Implementation of {@link VectorizationService}
 *
 */
@Deprecated
@Log4j2
public class ApiVectorizationServiceImpl implements VectorizationService {

    private static final JsonMapper MAPPER = Jackson3Mapper.getInstance().mapper();

    protected static final JsonMapper LENIENT = Jackson3Mapper.getLenientInstance().mapper();


    private final HttpClient client;


    private final String apiKey;

    private final String endPoint;

    private final MeterRegistry meterRegistry;

    private final Duration timeout;


    public ApiVectorizationServiceImpl(
        @Nullable String endpoint,
        @NonNull String apiKey,
        @Nullable MeterRegistry meterRegistry,
        Duration timeout) {
        this.apiKey = apiKey;
        this.endPoint = endpoint == null? "https://www.api.geniusvoicedemo.nl/semanticvectorizer" : endpoint;
        this.meterRegistry = meterRegistry == null ? new LoggingMeterRegistry() : meterRegistry;
        client = HttpClient.newBuilder()
            .connectTimeout(timeout)
            .followRedirects(HttpClient.Redirect.ALWAYS)
            .build();
        this.timeout = timeout;
    }

    @PostConstruct
    public void init() {
        log.warn("Deprecated {} used, since depends on demo api only", this);;
    }


    @SneakyThrows
    @Override
    public float[] forQuery(String query) {
        meterRegistry.counter("vectorization", "for", "query").increment();
        return post(new Query(query)).getEmbedding();
    }

    @Override
    public float[] forText(String text) {
        meterRegistry.counter("vectorization", "for", "text").increment();
        return post(new Description(text)).getEmbedding();
    }


    @SneakyThrows
    protected Response post(Object body) {
        var request = HttpRequest.newBuilder(URI.create(endPoint))
            .POST(HttpRequest.BodyPublishers.ofByteArray(MAPPER.writeValueAsBytes(body)))
            .header("api_key", apiKey)
            .header("accept", "application/json")
            .header("content-type", "application/json")
            .build();

        final HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        return LENIENT
            .readerFor(Response.class)
            .readValue(response.body());
    }

    @Data
    public static class Query {

        private final String query;

        Query(String query) {
            this.query = query;
        }
    }

    @Data
    public static class Description {

        private final String description;

        Description(String description) {
            this.description = description;
        }
    }


    @Data
    public static class Response {
        private float[] embedding;
    }

}
