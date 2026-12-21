package dev.langchain4j.example.mcp;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.http.StreamableHttpMcpTransport;
import dev.langchain4j.service.tool.ToolExecutionResult;

import java.io.IOException;
import java.io.PrintStream;
import java.io.StringWriter;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;

public class McpContextDevSearchExample {

    private static final String ENDPOINT = "https://mcp.context.dev/mcp?read_only=true";
    private static final String SEARCH = "search";
    private static final Duration TIMEOUT = Duration.ofSeconds(15);

    public static void main(String[] args) throws Exception {
        run(args, ENDPOINT, System.out);
    }

    static void run(String[] args, String endpoint, PrintStream out) throws Exception {
        String query = String.join(" ", args);
        if (query.isBlank()) {
            out.println("Usage: McpContextDevSearchExample \"your web search query\"");
            return;
        }

        var transport = new StreamableHttpMcpTransport.Builder()
                .url(endpoint)
                .timeout(TIMEOUT)
                .build();

        try (McpClient client = new DefaultMcpClient.Builder()
                .transport(transport)
                .toolExecutionTimeout(TIMEOUT)
                .build()) {
            if (client.listTools().stream().noneMatch(tool -> SEARCH.equals(tool.name()))) {
                throw new IllegalStateException("The MCP server does not expose search");
            }
            out.println("Discovered MCP tool: search");

            ToolExecutionResult response = client.executeTool(ToolExecutionRequest.builder()
                    .name(SEARCH)
                    .arguments(searchArguments(query))
                    .build());
            if (response.isError()) {
                throw new IllegalStateException("The MCP search tool reported an error");
            }
            if (!(response.result() instanceof Map<?, ?> result)
                    || !(result.get("results") instanceof List<?> matches)) {
                throw new IllegalStateException("The MCP response has no structured search results");
            }

            out.println(matches.isEmpty() ? "No results." : "Source URLs:");
            for (Object match : matches) {
                if (!(match instanceof Map<?, ?> fields) || !(fields.get("url") instanceof String url)) {
                    throw new IllegalStateException("A search result is missing its source URL");
                }
                URI source = URI.create(url);
                if (source.getHost() == null
                        || (!"https".equalsIgnoreCase(source.getScheme()) && !"http".equalsIgnoreCase(source.getScheme()))) {
                    throw new IllegalStateException("A search result does not have a web source URL");
                }
                out.println(source.toASCIIString());
            }
        }
    }

    private static String searchArguments(String query) throws IOException {
        var writer = new StringWriter();
        try (JsonGenerator json = new JsonFactory().createGenerator(writer)) {
            json.writeStartObject();
            json.writeStringField("query", query);
            json.writeNumberField("limit", 3);
            json.writeEndObject();
        }
        return writer.toString();
    }
}
