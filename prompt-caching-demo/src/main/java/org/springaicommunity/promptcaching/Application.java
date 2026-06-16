package org.springaicommunity.promptcaching;

import java.util.List;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import com.anthropic.models.messages.Usage;

@SpringBootApplication
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    @Bean
    CommandLineRunner demoPromptCaching(AnthropicChatModel chatModel) {
        return args -> {
            System.out.println("\n=== 📄 PROMPT CACHING DEMO (CONTRACT ANALYZER) ===");

            // 1. Read the massive dummy contract text from resources (approx 3,500 tokens)
            String agreementText = "";
            try (var in = Application.class.getResourceAsStream("/docs/partnership-agreement.txt")) {
                if (in != null) {
                    agreementText = new String(in.readAllBytes());
                } else {
                    System.out.println("Could not find partnership-agreement.txt!");
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            String systemPrompt = """
                You are an expert business analyst specializing in partnership agreements.
                Analyze the following partnership agreement and provide insights about
                collaboration terms, value propositions, and strategic opportunities.

                AGREEMENT:
                %s
                """.formatted(agreementText);

            String[] questions = {
                "What are the key collaboration opportunities outlined in this agreement?",
                "Summarize the revenue sharing and financial arrangements.",
                "What intellectual property rights and licensing terms are defined?",
                "Identify the strategic value propositions for both parties.",
                "What are the performance milestones and success metrics?"
            };

            // Using standard strategy without specific TTL to keep code clean and match the snippet exactly:
            // AnthropicCacheOptions.builder().strategy(AnthropicCacheStrategy.SYSTEM_ONLY).build()
            // (The blog mentioned you can use builder pattern)
            
            // Note: Since Anthropic API design might differ slightly between snapshots, we will use
            // what's typically in the latest milestone.
            
            System.out.println("⏳ Analyzing 3,500+ token document across 5 different questions...\n");

            long totalCacheWriteTokens = 0;
            long totalCacheReadTokens = 0;

            for (int i = 0; i < questions.length; i++) {
                System.out.println("▶️ Question " + (i + 1) + ": " + questions[i]);
                
                AnthropicChatOptions options = AnthropicChatOptions.builder()
                        .model("claude-3-5-sonnet-20241022")
                        .cacheOptions(AnthropicCacheOptions.builder()
                                .strategy(AnthropicCacheStrategy.SYSTEM_ONLY)
                                .build())
                        .maxTokens(1000)
                        .build();

                ChatResponse response = chatModel.call(
                        new Prompt(
                                List.of(
                                        new SystemMessage(systemPrompt),
                                        new UserMessage(questions[i])
                                ),
                                options
                        )
                );

                Usage usage = (Usage) response.getMetadata().getUsage().getNativeUsage();

                if (usage != null) {
                    long creationTokens = usage.cacheCreationInputTokens().orElse(0L);
                    long readTokens = usage.cacheReadInputTokens().orElse(0L);
                    
                    if (i == 0) {
                        System.out.printf("   [First Request] Cache created: %d tokens%n", creationTokens);
                        totalCacheWriteTokens += creationTokens;
                    } else {
                        System.out.printf("   [Subsequent Request] Cache read: %d tokens%n", readTokens);
                        totalCacheReadTokens += readTokens;
                    }
                }
            }

            System.out.println("\n=== 📊 CACHE METRICS ===");
            System.out.printf("Total Tokens Written to Cache (Premium Cost): %d%n", totalCacheWriteTokens);
            System.out.printf("Total Tokens Read from Cache (90%% Discount): %d%n", totalCacheReadTokens);
            
            // Assuming 3,500 token document
            double writeCost = (totalCacheWriteTokens / 1_000_000.0) * 3.75;
            double readCost = (totalCacheReadTokens / 1_000_000.0) * 0.30;
            double totalCachedCost = writeCost + readCost;
            
            double withoutCachingCost = ((totalCacheWriteTokens + totalCacheReadTokens) / 1_000_000.0) * 3.00;
            
            System.out.printf("Cost WITH caching: $%.4f%n", totalCachedCost);
            System.out.printf("Cost WITHOUT caching: $%.4f%n", withoutCachingCost);
            System.out.printf("Total Savings on Document Context: %.1f%%%n", ((withoutCachingCost - totalCachedCost) / withoutCachingCost) * 100);
            System.out.println("==========================\n");
        };
    }
}
