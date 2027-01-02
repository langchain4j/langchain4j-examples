# Search the web over MCP without a model

`McpContextDevSearchExample` connects to [Context.dev's hosted MCP server](https://docs.context.dev/install-mcp)
over Streamable HTTP. It checks that the server offers `search`, makes one call for up to three results, and
prints the source URLs from the structured response. It doesn't open the URLs or pass results to a model.

From the repository root, with JDK 17+ and Maven 3.9.16 (the tested Maven version):

```sh
mvn -f mcp-example/pom.xml compile org.codehaus.mojo:exec-maven-plugin:3.5.0:java "-Dexec.mainClass=dev.langchain4j.example.mcp.McpContextDevSearchExample" "-Dexec.args=SQLite host parameter limits"
```

This is an explicit, [keyless interactive trial](https://docs.context.dev/keyless). It is rate-limited,
reads no credentials, and sends the search query to Context.dev only when you run it with a nonblank
query. Use a public query, not secrets or personal data. A model, local MCP server, and Docker are
not needed.

To verify the example without contacting Context.dev:

```sh
mvn -f mcp-example/pom.xml test
```

The tests use a local MCP fixture and don't need service or model credentials. Check that Maven
reports five tests run; older Maven defaults may silently skip JUnit Jupiter tests.
