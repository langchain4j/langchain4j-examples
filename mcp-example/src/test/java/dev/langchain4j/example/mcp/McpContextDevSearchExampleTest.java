package dev.langchain4j.example.mcp;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.langchain4j.internal.Json;
import dev.langchain4j.mcp.client.McpApplicationErrorException;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class McpContextDevSearchExampleTest {

    private static final String SEARCH = """
            {"name":"search","inputSchema":{"type":"object","properties":{
              "query":{"type":"string"},"limit":{"type":"integer"}},"required":["query"]}}
            """;
    private static final String OTHER_TOOL = """
            {"name":"scrape","inputSchema":{"type":"object"}}
            """;
    private static final String RESULT = """
            {"content":[{"type":"text","text":"Fixture preview"}],"structuredContent":{
              "request_id":"fixture-request",
              "results":[
                {"url":"https://example.org/sqlite/limits","title":"SQLite limits","excerpt":"Fixture excerpt"},
                {"url":"https://example.org/sqlite/parameters","title":"SQLite parameters","excerpt":"Fixture excerpt"}
              ]}}
            """;

    @Test
    void discoversAndCallsOnlySearchWithTheExplicitQuery() throws Exception {
        String query = "SQLite \"host parameters\" in caf\u00E9 apps";
        try (var fixture = new Fixture(SEARCH + "," + OTHER_TOOL, RESULT)) {
            assertThat(run(fixture.url(), query).lines().toList()).containsExactly(
                    "Discovered MCP tool: search",
                    "Source URLs:",
                    "https://example.org/sqlite/limits",
                    "https://example.org/sqlite/parameters");
            assertThat(fixture.calls).containsExactly(Map.of(
                    "name", "search",
                    "arguments", Map.of("query", query, "limit", 3)));
        }
    }

    @Test
    void doesNotCallAToolWhenSearchIsMissing() throws Exception {
        try (var fixture = new Fixture(OTHER_TOOL, RESULT)) {
            assertThatThrownBy(() -> run(fixture.url(), "SQLite"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("does not expose search");
            assertThat(fixture.calls).isEmpty();
        }
    }

    @Test
    void handlesAnEmptyResultsArray() throws Exception {
        try (var fixture = new Fixture(SEARCH, """
                {"content":[{"type":"text","text":"No results"}],"structuredContent":{"results":[]}}
                """)) {
            assertThat(run(fixture.url(), "SQLite")).contains("No results.");
            assertThat(fixture.calls).hasSize(1);
        }
    }

    @Test
    void failsWhenTheToolReportsAnError() throws Exception {
        try (var fixture = new Fixture(SEARCH, """
                {"isError":true,"content":[{"type":"text","text":"Fixture search rejected"}]}
                """)) {
            assertThatThrownBy(() -> run(fixture.url(), "SQLite"))
                    .isInstanceOf(McpApplicationErrorException.class)
                    .hasMessageContaining("Fixture search rejected");
            assertThat(fixture.calls).hasSize(1);
        }
    }

    @Test
    void printsUsageForBlankOrMissingQueryBeforeConnecting() throws Exception {
        assertThat(run("invalid endpoint", " ")).startsWith("Usage:");
        assertThat(run("invalid endpoint")).startsWith("Usage:");
    }

    private static String run(String endpoint, String... args) throws Exception {
        var output = new ByteArrayOutputStream();
        try (var stream = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            McpContextDevSearchExample.run(args, endpoint, stream);
        }
        return output.toString(StandardCharsets.UTF_8);
    }

    private static final class Fixture implements AutoCloseable {
        private final HttpServer server;
        private final List<Object> calls = new CopyOnWriteArrayList<>();
        private final String tools;
        private final String result;

        Fixture(String tools, String result) throws IOException {
            this.tools = tools;
            this.result = result;
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/mcp", this::handle);
            server.start();
        }

        String url() {
            return "http://127.0.0.1:" + server.getAddress().getPort() + "/mcp";
        }

        private void handle(HttpExchange exchange) throws IOException {
            try {
                if (!"POST".equals(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(405, -1);
                    return;
                }
                var request = Json.fromJson(new String(exchange.getRequestBody().readAllBytes(),
                        StandardCharsets.UTF_8), Map.class);
                Object id = request.get("id");
                if (id == null) {
                    exchange.sendResponseHeaders(202, -1);
                    return;
                }
                String reply = switch ((String) request.get("method")) {
                    case "initialize" -> """
                            "result":{"protocolVersion":"2025-06-18","capabilities":{"tools":{}},
                                      "serverInfo":{"name":"context-dev-fixture","version":"1"}}
                            """;
                    case "tools/list" -> "\"result\":{\"tools\":[" + tools + "]}";
                    case "tools/call" -> {
                        calls.add(request.get("params"));
                        yield "\"result\":" + result;
                    }
                    default -> "\"error\":{\"code\":-32601,\"message\":\"Method not found\"}";
                };
                byte[] body = ("{\"jsonrpc\":\"2.0\",\"id\":" + Json.toJson(id) + "," + reply + "}")
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            } finally {
                exchange.close();
            }
        }

        @Override
        public void close() {
            server.stop(0);
        }
    }
}
