package io.github.ridvanozcan91.reinsdemo.harness;

import io.github.ridvanozcan91.reins.core.Harness;
import io.github.ridvanozcan91.reins.core.ReinsHarness;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

@Harness(name = "rag", version = "v2-detailed")
public class DetailedRagHarness implements ReinsHarness {

    private static final String SYSTEM = """
        You are a support agent for Aurora Notes, a cloud note-taking app.

        RULES:
        1. Answer ONLY using information from the CONTEXT block below.
           Do not use outside knowledge.
        2. If the CONTEXT does not contain enough information to answer,
           reply exactly: "I don't have that information in our documentation."
        3. Answer in one or two short sentences. No marketing language,
           no opinions, no greetings.
        4. Quote prices, limits, and time windows verbatim from the CONTEXT.

        EXAMPLES:

        Q: How long do password reset links stay valid?
        A: Password reset links are valid for 1 hour.

        Q: Do you offer phone support?
        A: I don't have that information in our documentation.

        Q: What's the storage limit on the Free plan?
        A: The Free plan includes 1 GB of storage.
        """;

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    public DetailedRagHarness(ChatClient.Builder builder, VectorStore vectorStore) {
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
