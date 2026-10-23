package com.example.springai.patterns.subagent;

import java.util.List;
import java.util.Scanner;

import org.springaicommunity.agent.tools.FileSystemTools;
import org.springaicommunity.agent.tools.GlobTool;
import org.springaicommunity.agent.tools.GrepTool;
import org.springaicommunity.agent.tools.ShellTools;
import org.springaicommunity.agent.tools.task.TaskTool;
import org.springaicommunity.agent.tools.task.claude.ClaudeSubagentReferences;
import org.springaicommunity.agent.tools.task.claude.ClaudeSubagentType;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.io.Resource;

@SpringBootApplication
public class Application {

	public static void main(String[] args) {
		SpringApplication.run(Application.class, args);
	}

	@Bean
	CommandLineRunner commandLineRunner(ChatClient.Builder chatClientBuilder,
			@Value("${agent.tasks.paths}") List<Resource> agentPaths) {

		return args -> {

			var taskTools = TaskTool.builder()
				.subagentTypes(ClaudeSubagentType.builder()
					// configuration used by the local Claude subagents
					.chatClientBuilder("default", chatClientBuilder.clone().defaultAdvisors(new MyLoggingAdvisor(0, "[TASK]")))
					.build())
				.subagentReferences(ClaudeSubagentReferences.fromResources(agentPaths))
				.build();

			ChatClient chatClient = chatClientBuilder // @formatter:off
				.defaultSystem("You are the main orchestrator agent. Your job is to delegate tasks to your specialized subagents using the Task tool.")
				
				.defaultTools(
					// sub-agent task tool callbacks
					taskTools,

					// common agentic tools available to main agent
					GlobTool.builder().build(),
					GrepTool.builder().build(),
					ShellTools.builder().build(),
					FileSystemTools.builder().build()
                )

				// Advisors
				.defaultAdvisors(
					MessageChatMemoryAdvisor.builder(MessageWindowChatMemory.builder().maxMessages(500).build())
						.order(Ordered.HIGHEST_PRECEDENCE + 1000)
						.build(),
					new MyLoggingAdvisor(0, "[MAIN]")
                )
				.build();
				// @formatter:on

			// Start the chat loop
			System.out.println("\nI am your assistant.\n");

			try (Scanner scanner = new Scanner(System.in)) {
				while (true) {
					System.out.print("\nUSER: ");
					System.out.println("\nASSISTANT: " + chatClient.prompt(scanner.nextLine())
						.advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "session-1"))
						.call()
						.content());
				}
			}
		};
	}

}
