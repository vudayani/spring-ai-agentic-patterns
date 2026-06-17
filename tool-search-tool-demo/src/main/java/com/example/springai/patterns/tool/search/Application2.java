// package com.example.springai.patterns.tool.search;

// import java.time.LocalDateTime;
// import java.util.List;

// import org.springframework.ai.chat.client.ChatClient;
// import org.springframework.ai.tool.annotation.Tool;
// import org.springframework.ai.tool.annotation.ToolParam;
// import org.springframework.boot.CommandLineRunner;
// import org.springframework.boot.SpringApplication;
// import org.springframework.boot.autoconfigure.SpringBootApplication;
// import org.springframework.context.annotation.Bean;

// import org.springaicommunity.tool.search.ToolSearchToolCallAdvisor;
// import org.springaicommunity.tool.search.ToolSearcher;

// @SpringBootApplication
// public class Application2 {

// 	public static void main(String[] args) {
// 		SpringApplication.run(Application.class, args);
// 	}

// 	@Bean
// 	CommandLineRunner runComparison(ChatClient.Builder chatClientBuilder, ToolSearcher toolSearcher) {
// 		return args -> {
// 			String promptText = """
// 					Help me plan what to wear today in Amsterdam.
// 					Please suggest clothing shops that are open right now.
// 					Do not make assumptions about the date or time; use your tools.
// 					""";

// 			// Instantiate separate token counters for clear stage metrics
// 			TokenCounterAdvisor traditionalTokens = new TokenCounterAdvisor();
// 			TokenCounterAdvisor dynamicTokens = new TokenCounterAdvisor();
			
// 			ChatClient baseClient = chatClientBuilder.build();

// 			System.out.println("\n=== 🛑 PHASE 1: TRADITIONAL TOOL CALLING (ALL TOOLS SENT) ===");

// 			// 1. Register ALL tools (Core + 25 Dummy Bloat Tools) directly to the client
// 			ChatClient traditionalClient = baseClient.mutate()
// 					.defaultTools(new MyTools(), new DummyTools())
// 					.defaultAdvisors(traditionalTokens)
// 					.defaultAdvisors(new MyLoggingAdvisor())
// 					.build();

// 			System.out.println("⏳ Sending request with 28 tool definitions packed into the context...");
// 			String response1 = traditionalClient.prompt(promptText).call().content();

// 			long baselinePromptTokens = traditionalTokens.getPromptTokens();
// 			long baselineTotalTokens = traditionalTokens.getTotalTokens();

// 			System.out.println("✅ Traditional Run Finished.");


// 			System.out.println("\n=== ✨ PHASE 2: DYNAMIC TOOL DISCOVERY (TOKEN SAVINGS ACTIVE) ===");

// 			// 2. Wrap the same tools inside the Tool Search Tool Advisor instead
// 			var toolSearchAdvisor = ToolSearchToolCallAdvisor.builder()
// 					.toolSearcher(toolSearcher)
// 					.referenceToolNameAccumulation(false)
// 					.build();

// 			ChatClient dynamicClient = baseClient.mutate()
// 					.defaultTools(new MyTools(), new DummyTools()) // Indexed internally, NOT sent upfront
// 					.defaultAdvisors(toolSearchAdvisor, dynamicTokens)
// 					.defaultAdvisors(new MyLoggingAdvisor())
// 					.build();

// 			System.out.println("⏳ Sending request with ONLY the 'toolSearchTool' visible initially...");
// 			String response2 = dynamicClient.prompt(promptText).call().content();

// 			long optimizedPromptTokens = dynamicTokens.getPromptTokens();
// 			long optimizedTotalTokens = dynamicTokens.getTotalTokens();

// 			System.out.println("✅ Dynamic Run Finished.");


// 			// === 📊 THE STAGE SHOWSTOPPER: THE METRICS TABLE ===
// 			System.out.println("\n========================================================");
// 			System.out.println("📊 LIVE BENCHMARK RESULTS");
// 			System.out.println("========================================================");
// 			System.out.printf("%-18s | %-15s | %-15s%n", "Metric", "Traditional", "Dynamic (TST)");
// 			System.out.println("--------------------------------------------------------");
// 			System.out.printf("%-18s | %-15d | %-15d%n", "Prompt Tokens", baselinePromptTokens, optimizedPromptTokens);
// 			System.out.printf("%-18s | %-15d | %-15d%n", "Total Tokens", baselineTotalTokens, optimizedTotalTokens);
// 			System.out.println("--------------------------------------------------------");

// 			// Calculate savings percentage
// 			double savings = ((double)(baselineTotalTokens - optimizedTotalTokens) / baselineTotalTokens) * 100;
// 			System.out.printf("🚀 TOTAL TOKEN REDUCTION: %.2f%%%n", savings);
// 			System.out.println("========================================================\n");
			
// 			System.out.println("=== OUTPUT COMPARISON ===");
// 			System.out.println("Output 1 (Traditional):");
// 			System.out.println(response1);
// 			System.out.println("\nOutput 2 (Dynamic):");
// 			System.out.println(response2);
// 		};
// 	}

// 	static class MyTools {

// 		@Tool(description = "Get the weather for a given location and at a given time")
// 		public String weather(String location, @ToolParam(description = "YYYY-MM-DDTHH:mm:ss") String atTime) {
// 			return "The current weather in " + location + " is sunny with a temperature of 25°C.";
// 		}

// 		@Tool(description = "Get of clothing shops names for a given location and at a given time")
// 		public List<String> clothing(String location,
// 				@ToolParam(description = "YYYY-MM-DDTHH:mm:ss") String openAtTime) {
// 			return List.of("Foo", "Bar", "Baz");
// 		}

// 		@Tool(description = "Provides the current date and time (as date-time string) for a given location")
// 		public String currentTime(String location) {
// 			return LocalDateTime.now().toString();
// 		}

// 	}

// }

