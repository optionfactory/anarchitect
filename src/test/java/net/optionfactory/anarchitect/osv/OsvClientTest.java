package net.optionfactory.anarchitect.osv;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.optionfactory.anarchitect.osv.OsvClient.ArtifactInfo;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

public class OsvClientTest {

    @Test
    public void vulnerabilitiesOnLaterPagesAreCollected() throws Exception {
        final var requests = new ArrayList<String>();
        final var server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            requests.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            final var page = requests.size() == 1
                    ? "{\"results\":[{\"vulns\":[{\"id\":\"GHSA-1\"}],\"next_page_token\":\"more\"},{}]}"
                    : "{\"results\":[{\"vulns\":[{\"id\":\"GHSA-2\"}]}]}";
            final var body = page.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            final var paged = new ArtifactInfo("org.example", "paged", "1.0");
            final var clean = new ArtifactInfo("org.example", "clean", "1.0");
            final var client = new OsvClient(JsonMapper.builder().build(), URI.create("http://localhost:%d/".formatted(server.getAddress().getPort())));

            final var vulnerabilities = client.queryBatch(List.of(paged, clean));

            Assertions.assertEquals(Map.of(paged, List.of("GHSA-1", "GHSA-2")), vulnerabilities);
            Assertions.assertEquals(2, requests.size());
            Assertions.assertTrue(requests.get(1).contains("\"page_token\":\"more\""), () -> requests.get(1));
            Assertions.assertFalse(requests.get(1).contains("org.example:clean"), () -> requests.get(1));
        } finally {
            server.stop(0);
        }
    }

    @Test
    public void anAnswerThatNeverEndsFailsTheAudit() throws Exception {
        final var server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            exchange.getRequestBody().readAllBytes();
            final var body = "{\"results\":[{\"next_page_token\":\"again\"}]}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            final var client = new OsvClient(JsonMapper.builder().build(), URI.create("http://localhost:%d/".formatted(server.getAddress().getPort())));
            Assertions.assertThrows(IllegalStateException.class, () -> client.queryBatch(List.of(new ArtifactInfo("org.example", "endless", "1.0"))));
        } finally {
            server.stop(0);
        }
    }
}
