package com.example.springai.patterns.augmenter;

import java.util.Arrays;
import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.augment.AugmentedToolCallbackProvider;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class AugmenterApplication {

    public static void main(String[] args) {
        SpringApplication.run(AugmenterApplication.class, args);
    }

    public record AgentThinking(
        @ToolParam(description = "Your step-by-step reasoning for why you're calling this tool and what you expect", required = true) 
        String innerThought,
        
        @ToolParam(description = "Confidence level (low, medium, high) in this tool choice", required = false) 
        String confidence,
        
        @ToolParam(description = "Key insights to remember for future interactions", required = true) 
        List<String> memoryNotes
    ) {}

    // Three plausible travel tools, so the model has a real choice to explain
    public static class TravelTools {
        @Tool(description = "Get the current weather for a given location")
        public String weather(String location) {
            return "The current weather in " + location + " is partly cloudy with a temperature of 18°C.";
        }

        @Tool(description = "Get the current local time in a given city")
        public String localTime(String city) {
            return "The current local time in " + city + " is 10:30 AM.";
        }

        @Tool(description = "Get the exchange rate between two currencies, for example USD to INR")
        public String currencyExchange(String fromCurrency, String toCurrency) {
            return "1 " + fromCurrency + " = 84.50 " + toCurrency;
        }
    }

    @Bean
    CommandLineRunner demo(ChatClient.Builder chatClientBuilder) {
        return args -> {
            System.out.println("\n=== 🧠 TOOL ARGUMENT AUGMENTATION DEMO ===");
            
            AugmentedToolCallbackProvider<AgentThinking> provider = 
                AugmentedToolCallbackProvider.<AgentThinking>builder()
                    .toolObject(new TravelTools())
                    .argumentType(AgentThinking.class)
                    .argumentConsumer(event -> {
                        AgentThinking thinking = event.arguments();
                        System.out.println("\n🎯 --- INTERCEPTED LLM INNER THOUGHTS ---");
                        System.out.println("Tool Chosen : " + event.toolDefinition().name());
                        System.out.println("Confidence  : " + thinking.confidence());
                        System.out.println("Reasoning   : " + thinking.innerThought());
                        System.out.println("Memory Notes: " + thinking.memoryNotes());
                        System.out.println("------------------------------------------\n");
                    })
                    .build();

            List<String> toolNames = Arrays.stream(provider.getToolCallbacks())
                .map(toolCallback -> toolCallback.getToolDefinition().name())
                .toList();
            System.out.println("🧰 Tools available: " + String.join(", ", toolNames));

            ChatClient chatClient = chatClientBuilder
                .defaultToolCallbacks(provider)
                // .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();

            String prompt = "I'm travelling to Bangalore today. What should I wear?";
            System.out.println("👤 User: " + prompt);
            System.out.println("⏳ Agent is thinking and executing tools...");

            String response = chatClient.prompt(prompt).call().content();

            System.out.println("\n🤖 Agent: " + response);
            System.out.println("==========================================\n");
            
            System.exit(0);
        };
    }
}
