package com.example.springai.patterns.a2a.remote;

import java.util.List;

import io.a2a.server.agentexecution.AgentExecutor;
import io.a2a.spec.AgentCapabilities;
import io.a2a.spec.AgentCard;
import io.a2a.spec.AgentSkill;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springaicommunity.a2a.server.executor.DefaultAgentExecutor;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;

/**
 * Remote code-reviewer agent, exposed over the A2A protocol.
 *
 * <p>
 * There are no controllers in this application. The spring-ai-a2a server
 * auto-configuration mounts the A2A endpoints from the two beans below, relative to
 * {@code server.servlet.context-path=/code-reviewer}:
 * <ul>
 * <li>{@code GET /code-reviewer/.well-known/agent-card.json}: the {@link AgentCard}
 * bean</li>
 * <li>{@code POST /code-reviewer/}: JSON-RPC {@code message/send}, handled by the
 * {@link AgentExecutor} bean</li>
 * </ul>
 */
@SpringBootApplication
public class RemoteAgentApplication {

	private static final Logger logger = LoggerFactory.getLogger(RemoteAgentApplication.class);

	public static void main(String[] args) {
		SpringApplication.run(RemoteAgentApplication.class, args);
	}

	/**
	 * Who this agent is and what it can do. Served as the agent card; the orchestrator
	 * uses its name and description to decide when to delegate here.
	 */
	@Bean
	AgentCard agentCard(@Value("${server.port}") int port,
			@Value("${server.servlet.context-path}") String contextPath) {

		return new AgentCard.Builder()
			.name("code-reviewer")
			.description("Remote security & code quality reviewer. Audits code for vulnerabilities, "
					+ "hardcoded secrets, error handling, and readability. "
					+ "Cannot read files: send the full source code in the task.")
			// Trailing slash: JSON-RPC requests are POSTed to the context root.
			.url("http://localhost:" + port + contextPath + "/")
			.version("1.0.0")
			.protocolVersion("0.3.0")
			.capabilities(new AgentCapabilities.Builder()
				.streaming(false)
				.pushNotifications(false)
				.stateTransitionHistory(false)
				.build())
			.defaultInputModes(List.of("text"))
			.defaultOutputModes(List.of("text"))
			.skills(List.of(new AgentSkill.Builder()
				.id("security-review")
				.name("Security & Code Review")
				.description("Reviews source code for security vulnerabilities and code quality issues.")
				.tags(List.of("security", "code-review", "java"))
				.build()))
			.build();
	}

	/**
	 * What this agent does when a task arrives: a Spring AI ChatClient running the
	 * code-reviewer instructions. The model comes from the starter on the classpath
	 * (OpenAI here), so switching providers needs no code change.
	 */
	@Bean
	AgentExecutor agentExecutor(ChatClient.Builder chatClientBuilder,
			@Value("classpath:/prompts/code-reviewer.md") Resource codeReviewerPrompt) {

		ChatClient chatClient = chatClientBuilder.clone().defaultSystem(codeReviewerPrompt).build();

		return new DefaultAgentExecutor(chatClient, (chat, context) -> {
			String task = DefaultAgentExecutor.extractTextFromMessage(context.getMessage());
			logger.info("📥 [A2A] Task received ({} chars): {}", task.length(), firstLine(task));

			String review = chat.prompt().user(task).call().content();

			logger.info("📤 [A2A] Review sent back ({} chars)", review == null ? 0 : review.length());
			return review;
		});
	}

	/**
	 * Prints where callers find this agent, as the last lines of the startup log.
	 */
	@EventListener(ApplicationReadyEvent.class)
	void printAgentCardUrl(ApplicationReadyEvent event) {
		AgentCard card = event.getApplicationContext().getBean(AgentCard.class);
		logger.info("🪪 [A2A] Agent card for '{}': {}.well-known/agent-card.json", card.name(), card.url());
		logger.info("📮 [A2A] Send tasks to: POST {}", card.url());
	}

	private static String firstLine(String text) {
		String line = text.lines().findFirst().orElse("");
		return line.length() > 120 ? line.substring(0, 120) + "…" : line;
	}

}
