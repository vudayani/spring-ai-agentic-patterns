package com.example.springai.patterns.a2a;

import java.util.List;
import java.util.Scanner;

import org.springaicommunity.agent.common.task.subagent.SubagentReference;
import org.springaicommunity.agent.common.task.subagent.SubagentType;
import org.springaicommunity.agent.subagent.a2a.A2ASubagentDefinition;
import org.springaicommunity.agent.subagent.a2a.A2ASubagentExecutor;
import org.springaicommunity.agent.subagent.a2a.A2ASubagentResolver;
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

	private static final String DEMO_PROMPT = "Review src/main/java/com/example/springai/patterns/a2a/Application.java for style and security.";

	public static void main(String[] args) {
		SpringApplication.run(Application.class, args);
	}

	@Bean
	CommandLineRunner commandLineRunner(ChatClient.Builder chatClientBuilder,
			@Value("${agent.tasks.paths:classpath:/agents}") List<Resource> agentPaths,
			@Value("${a2a.remote-agent.url:http://localhost:8085/code-reviewer}") String remoteAgentUrl) {

		return args -> {
			var localSubagentTypes = ClaudeSubagentType.builder()
				.chatClientBuilder("default",
						chatClientBuilder.clone().defaultAdvisors(new MyLoggingAdvisor(0, "[TASK]")))
				.build();

			var taskTools = TaskTool.builder()
				// Add Claude Subagents (local)
				.subagentTypes(localSubagentTypes)
				.subagentReferences(ClaudeSubagentReferences.fromResources(agentPaths))

				// Add A2A Subagent (remote microservice on port 8085)
				.subagentTypes(new SubagentType(new A2ASubagentResolver(), new A2ASubagentExecutor()))
				.subagentReferences(new SubagentReference(remoteAgentUrl, A2ASubagentDefinition.KIND))
				.build();

			ChatClient chatClient = chatClientBuilder // @formatter:off
				.defaultSystem("""
					You are the Lead Orchestrator agent. Your job is to coordinate tasks across specialized subagents using the Task tool.

					Working directory: %s

					Remote A2A subagents run on other servers and cannot read local files.
					Before delegating to one, read the file yourself and include its full contents in the task prompt.

					When presenting the final response to the user:
					- Separate each subagent's report clearly with line breaks.
					- Present each section under a distinct heading:

					--- Java Style Check (Local Subagent) ---
					<style findings>

					--- Security Audit (Remote A2A Subagent) ---
					<security findings and status>
					""".formatted(System.getProperty("user.dir")))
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

			System.out.println("\n🚀 Lead Orchestrator ready with Local & Remote A2A Subagents.");
			System.out.println("   Local Subagents: java-style-checker (markdown)");
			System.out.println("   Remote A2A Subagent: code-reviewer (" + remoteAgentUrl + ")\n");

			System.out.println("\nUSER: " + DEMO_PROMPT);
			System.out.println("\nASSISTANT:\n" + ask(chatClient, DEMO_PROMPT) + "\n");

			try (Scanner scanner = new Scanner(System.in)) {
				while (true) {
					System.out.print("\nUSER: ");
					String input = scanner.nextLine();
					if (input == null || input.isBlank()) {
						continue;
					}
					System.out.println("\nASSISTANT:\n" + ask(chatClient, input) + "\n");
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
