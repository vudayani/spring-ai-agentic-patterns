package com.example.springai.patterns.askuser;

import java.util.Scanner;

import org.springaicommunity.agent.tools.AskUserQuestionTool;
import org.springaicommunity.agent.utils.CommandLineQuestionHandler;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;

@SpringBootApplication
public class Application {

	private static final String DEMO_PROMPT = "Help me choose an EU country to visit next?";

	public static void main(String[] args) {
		SpringApplication.run(Application.class, args);
	}

	@Bean
	CommandLineRunner commandLineRunner(ChatClient.Builder chatClientBuilder) {

		return args -> {
			// @formatter:off
			ChatClient chatClient = chatClientBuilder
			
				// Ask user question tool
				// .defaultSystem("You are an expert travel agent. If a user asks for travel recommendations (like 'Help me choose an EU country to visit'), you must use the AskUserQuestion tool to gather their main interests (e.g. History, Nature, Food, Cities), travel season (e.g. Spring, Summer, Fall, Winter), and budget level before making a recommendation. Do not guess their preferences.")
				.defaultTools(AskUserQuestionTool.builder()
					.questionHandler(new CommandLineQuestionHandler())
					.answersValidation(false)
					.build())

				.defaultAdvisors(
					MessageChatMemoryAdvisor.builder(MessageWindowChatMemory.builder().maxMessages(500).build())
					.order(Ordered.HIGHEST_PRECEDENCE + 1000).build())

				.build();
				// @formatter:on

			System.out.println("\nUSER: " + DEMO_PROMPT);
			System.out.println("\nASSISTANT: " + ask(chatClient, DEMO_PROMPT));

			try (Scanner scanner = new Scanner(System.in)) {
				while (true) {
					System.out.print("\nUSER: ");
					String input = scanner.nextLine();
					if (input.isBlank()) {
						continue;
					}
					System.out.println("\nASSISTANT: " + ask(chatClient, input));
				}
			}
		};
	}

	private static String ask(ChatClient chatClient, String prompt) {
		return chatClient.prompt(prompt)
			.advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "session-1"))
			.call()
			.content();
	}

}
