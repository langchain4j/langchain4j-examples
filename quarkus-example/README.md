# Review triage with Quarkus LangChain4j

This example shows a sentiment-analyzing AI Service built with the
[Quarkus LangChain4j extension](https://docs.quarkiverse.io/quarkus-langchain4j/dev/index.html).
It acts as a bank's assistant: it reads a review written by a client, decides whether it is positive or negative,
and writes a reply in the language of the review.

More samples are in the [Quarkus LangChain4j repository](https://github.com/quarkiverse/quarkus-langchain4j/tree/main/samples).

## Running the example

Set your OpenAI API key:

```
export OPENAI_API_KEY=<your-openai-api-key>
```

Then run the application in dev mode:

```
../mvnw quarkus:dev
```

## Using the example

Open http://localhost:8080 in your browser, write something positive (`Your services are great.`)
or negative (`You are thieves!`) into the form, and click Submit.

## Using other model providers

### OpenAI-compatible servers

Add `quarkus.langchain4j.openai.base-url=http://your-server` to `application.properties`,
and set `quarkus.langchain4j.openai.chat-model.model-name` to a model your server provides.

### Ollama

Replace the `quarkus-langchain4j-openai` dependency in `pom.xml` with:

```xml
<dependency>
    <groupId>io.quarkiverse.langchain4j</groupId>
    <artifactId>quarkus-langchain4j-ollama</artifactId>
    <version>${quarkus-langchain4j.version}</version>
</dependency>
```

Then remove the `quarkus.langchain4j.openai.*` lines from `application.properties`, and set the model with
`quarkus.langchain4j.ollama.chat-model.model-id` (the default is `llama3.2`).
