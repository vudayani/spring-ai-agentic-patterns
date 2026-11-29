package com.example.springai.patterns.todo;

import java.util.List;
import java.util.Scanner;

import org.springaicommunity.agent.tools.TodoWriteTool;
import org.springaicommunity.agent.tools.TodoWriteTool.Todos;
import org.springaicommunity.agent.tools.TodoWriteTool.Todos.TodoItem;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.event.EventListener;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

@SpringBootApplication
public class Application {

	public static void main(String[] args) {
		SpringApplication.run(Application.class, args);
	}

	private static final String DEMO_PROMPT = "Find the first 10 prime numbers, group them into pairs, "
			+ "and print the pairs in reverse order. Use TodoWrite to organize your tasks.";

	@Bean
	CommandLineRunner commandLineRunner(ChatClient.Builder chatClientBuilder,
			ApplicationEventPublisher applicationEventPublisher) {

		return args -> {
			// @formatter:off
			ChatClient chatClient = chatClientBuilder
				.defaultSystem("You are a helpful AI assistant. Whenever you receive a complex task requiring multiple steps, you MUST use the TodoWrite tool to break it down and organize your plan before providing the final answer.")

				// Todo management tool
				.defaultTools(TodoWriteTool.builder()
					// Publish todo update events
					.todoEventHandler(event ->
						applicationEventPublisher.publishEvent(new TodoUpdateEvent(this, event.todos())))
					.build()
				)

				// Advisors
				.defaultAdvisors(
					MessageChatMemoryAdvisor.builder(MessageWindowChatMemory.builder().maxMessages(500).build())
					.order(Ordered.HIGHEST_PRECEDENCE + 1000).build())
				.build();
				// @formatter:on

			System.out.println("\n> USER: " + DEMO_PROMPT);
			System.out.println("\n> ASSISTANT: " + ask(chatClient, DEMO_PROMPT));

			try (Scanner scanner = new Scanner(System.in)) {
				while (true) {
					System.out.print("\n> USER: ");
					String input = scanner.nextLine();
					if (input.isBlank()) {
						continue;
					}
					System.out.println("\n> ASSISTANT: " + ask(chatClient, input));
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

	public class TodoUpdateEvent extends ApplicationEvent {

		private final List<TodoItem> todos;

		public TodoUpdateEvent(Object source, List<TodoItem> todos) {
			super(source);
			this.todos = List.copyOf(todos);
		}

		public List<TodoItem> getTodos() {
			return todos;
		}

	}

	@Component
	public class TodoProgressListener {

		@EventListener
		public void onTodoUpdate(TodoUpdateEvent event) {
			int completed = (int) event.getTodos().stream().filter(t -> t.status() == Todos.Status.completed).count();
			int total = event.getTodos().size();

			System.out.printf("\nProgress: %d/%d tasks completed (%.0f%%)\n", completed, total,
					(completed * 100.0 / total));

			for (TodoItem item : event.getTodos()) {
				String statusIcon = switch (item.status()) {
					case completed -> "[✓]";
					case in_progress -> "[→]";
					case pending -> "[ ]";
				};
				System.out.printf("  %s %s\n", statusIcon, item.content());
			}
		}

	}

}
