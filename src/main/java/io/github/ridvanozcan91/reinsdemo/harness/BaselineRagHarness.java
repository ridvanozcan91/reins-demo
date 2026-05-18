package io.github.ridvanozcan91.reinsdemo.harness;

import io.github.ridvanozcan91.reins.core.Harness;
import io.github.ridvanozcan91.reins.core.ReinsHarness;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

@Harness(name = "rag", version = "v1-baseline")
public class BaselineRagHarness implements ReinsHarness {

    private static final String SYSTEM = """
        You are a helpful assistant. Use the provided context to answer
        the user's question.
        """;

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    public BaselineRagHarness(ChatClient.Builder builder, VectorStore vectorStore) {
        this.vectorStore = vectorStore;
        this.chatClient = build(builder);
    }

    @Override
    public ChatClient build(ChatClient.Builder builder) {
        return builder
            .defaultSystem(SYSTEM)
            .defaultAdvisors(QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder().topK(3).build())
                .build())
            .build();
    }

    @Override
    public String ask(String input) {
        return chatClient.prompt().user(input).call().content();
    }
}
