package net.optionfactory.anarchitect.osv;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.optionfactory.anarchitect.osv.OsvClient.OsvBatchResponse.OsvResult;
import net.optionfactory.anarchitect.osv.OsvClient.OsvBatchResponse.OsvResult.OsvVulnerability;
import tools.jackson.databind.json.JsonMapper;

public class OsvClient {

    private final JsonMapper mapper;
    private final HttpClient httpClient;
    private final URI endpoint;

    public OsvClient(JsonMapper mapper) {
        this(mapper, URI.create("https://api.osv.dev/v1/querybatch"));
    }

    OsvClient(JsonMapper mapper, URI endpoint) {
        this.mapper = mapper;
        this.endpoint = endpoint;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    public record ArtifactInfo(String groupId, String artifactId, String version) {

        public String coords() {
            return groupId + ":" + artifactId;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record OsvBatchResponse(List<OsvResult> results) {

        @JsonIgnoreProperties(ignoreUnknown = true)
        public record OsvResult(List<OsvVulnerability> vulns, String next_page_token) {

            @JsonIgnoreProperties(ignoreUnknown = true)
            public record OsvVulnerability(String id) {

            }

        }

    }

    private static final int BATCH_SIZE = 1000;
    private static final int MAX_PAGES = 100;

    public Map<ArtifactInfo, List<String>> queryBatch(List<ArtifactInfo> artifacts) throws IOException, InterruptedException {
        final var result = new HashMap<ArtifactInfo, List<String>>();
        for (int start = 0; start < artifacts.size(); start += BATCH_SIZE) {
            queryBatchChunk(artifacts.subList(start, Math.min(start + BATCH_SIZE, artifacts.size())), result);
        }
        return result;
    }

    /// What is still to ask about an artifact: its first page (no token) or the page a previous answer pointed to.
    private record Pending(ArtifactInfo artifact, String pageToken) {

        Map<String, Object> query() {
            final var query = new HashMap<String, Object>();
            query.put("package", Map.of("name", artifact.coords(), "ecosystem", "Maven"));
            query.put("version", artifact.version());
            if (pageToken != null) {
                query.put("page_token", pageToken);
            }
            return query;
        }
    }

    /// OSV answers in pages: a result carrying `next_page_token` is incomplete, and only its query is asked again,
    /// with that token, until no result carries one. The audit fails rather than go on without end if the service
    /// keeps pointing to a next page.
    private void queryBatchChunk(List<ArtifactInfo> artifacts, Map<ArtifactInfo, List<String>> result) throws IOException, InterruptedException {
        var pending = artifacts.stream().map(a -> new Pending(a, null)).toList();
        for (int page = 0; !pending.isEmpty(); page++) {
            if (page == MAX_PAGES) {
                throw new IllegalStateException("osv still answers with a next page after %d requests".formatted(MAX_PAGES));
            }
            final var request = HttpRequest.newBuilder()
                    .uri(endpoint)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(Map.of("queries", pending.stream().map(Pending::query).toList()))))
                    .timeout(Duration.ofSeconds(60))
                    .build();

            final var response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("failed to query osv: status " + response.statusCode());
            }

            final var batchResponse = mapper.readValue(response.body(), OsvBatchResponse.class);
            final var results = batchResponse.results() != null ? batchResponse.results() : List.<OsvResult>of();

            final var incomplete = new ArrayList<Pending>();
            for (int i = 0; i < results.size() && i < pending.size(); i++) {
                final var artifact = pending.get(i).artifact();
                final var vulns = results.get(i).vulns();
                if (vulns != null && !vulns.isEmpty()) {
                    result.computeIfAbsent(artifact, a -> new ArrayList<>()).addAll(vulns.stream().map(OsvVulnerability::id).toList());
                }
                final var nextPageToken = results.get(i).next_page_token();
                if (nextPageToken != null && !nextPageToken.isBlank()) {
                    incomplete.add(new Pending(artifact, nextPageToken));
                }
            }
            pending = incomplete;
        }
    }
}
