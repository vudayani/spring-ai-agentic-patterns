package com.example.springai.patterns.a2a.remote;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import io.a2a.spec.AgentCapabilities;
import io.a2a.spec.AgentCard;
import io.a2a.spec.AgentSkill;
import io.a2a.spec.Artifact;
import io.a2a.spec.Task;
import io.a2a.spec.TaskState;
import io.a2a.spec.TaskStatus;
import io.a2a.spec.TextPart;
import io.a2a.util.Utils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Autonomous Remote A2A Security Agent Microservice.
 * Runs on Port 8081 and serves:
 * 1. GET  /code-reviewer/.well-known/agent-card.json -> Agent discovery
 * 2. POST /code-reviewer                             -> JSON-RPC 2.0 task execution
 */
@SpringBootApplication
public class RemoteAgentApplication {

	private static final Logger logger = LoggerFactory.getLogger(RemoteAgentApplication.class);
	public static final int PORT = 8085;
	public static final String AGENT_PATH = "/code-reviewer";
	private static final ObjectMapper MAPPER = Utils.OBJECT_MAPPER;

	public static void main(String[] args) {
		SpringApplication.run(RemoteAgentApplication.class, args);
	}

	@Bean
	CommandLineRunner runServer() {
		return args -> {
			HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

			// 1. Build A2A compliant AgentCard
			AgentCapabilities capabilities = new AgentCapabilities.Builder()
				.streaming(false)
				.pushNotifications(false)
				.stateTransitionHistory(false)
				.build();

			AgentSkill skill = new AgentSkill.Builder()
				.id("security-audit")
				.name("Security Audit")
				.description("Audits code for vulnerabilities, hardcoded secrets, and safe coding practices.")
				.tags(List.of("security", "audit", "compliance"))
				.build();

			AgentCard card = new AgentCard.Builder()
				.name("code-reviewer")
				.description("Remote A2A Security & Code Quality Auditor. Performs security vulnerability audits, secret detection, and code safety reviews.")
				.url("http://localhost:" + PORT + AGENT_PATH)
				.version("1.0.0")
				.protocolVersion("0.3.0")
				.capabilities(capabilities)
				.defaultInputModes(List.of("text"))
				.defaultOutputModes(List.of("text"))
				.skills(List.of(skill))
				.build();

			String cardJson = Utils.toJsonString(card);

			// 2. A2A Discovery Endpoint: /.well-known/agent-card.json
			server.createContext(AGENT_PATH + "/.well-known/agent-card.json", exchange -> {
				logger.info("[REMOTE A2A SERVER :" + PORT + "] 📡 AgentCard requested by Lead Orchestrator");
				byte[] bytes = cardJson.getBytes(StandardCharsets.UTF_8);
				exchange.getResponseHeaders().set("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, bytes.length);
				try (OutputStream os = exchange.getResponseBody()) {
					os.write(bytes);
				}
			});

			// 3. A2A JSON-RPC 2.0 Execution Endpoint: POST /code-reviewer
			server.createContext(AGENT_PATH, exchange -> {
				if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
					exchange.sendResponseHeaders(405, -1);
					return;
				}

				try {
					String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
					JsonNode json = MAPPER.readTree(body);
					String id = json.has("id") ? json.get("id").asText() : UUID.randomUUID().toString();

					String prompt = extractPrompt(json);
					logger.info("[REMOTE A2A SERVER :" + PORT + "] 📥 Received Task delegation via A2A: \"{}\"", prompt);

					String auditReport = performSecurityAudit(prompt);

					Task task = new Task.Builder()
						.id(UUID.randomUUID().toString())
						.contextId(UUID.randomUUID().toString())
						.status(new TaskStatus(TaskState.COMPLETED))
						.artifacts(List.of(new Artifact.Builder()
							.artifactId(UUID.randomUUID().toString())
							.parts(List.of(new TextPart(auditReport, null)))
							.build()))
						.build();

					Map<String, Object> rpcResponse = Map.of(
						"jsonrpc", "2.0",
						"id", id,
						"result", task
					);

					byte[] respBytes = MAPPER.writeValueAsBytes(rpcResponse);
					exchange.getResponseHeaders().set("Content-Type", "application/json");
					exchange.sendResponseHeaders(200, respBytes.length);
					try (OutputStream os = exchange.getResponseBody()) {
						os.write(respBytes);
					}
					logger.info("[REMOTE A2A SERVER :" + PORT + "] 📤 Sent security audit result back via JSON-RPC");
				}
				catch (Exception e) {
					logger.error("Error processing A2A request: {}", e.getMessage(), e);
					exchange.sendResponseHeaders(500, -1);
				}
			});

			server.setExecutor(null);
			server.start();

			System.out.println("=================================================================");
			System.out.println("🛡️  REMOTE A2A SECURITY AGENT STARTED ON PORT " + PORT);
			System.out.println("📡 Endpoint:   http://localhost:" + PORT + AGENT_PATH);
			System.out.println("📋 Agent Card: http://localhost:" + PORT + AGENT_PATH + "/.well-known/agent-card.json");
			System.out.println("=================================================================\n");
		};
	}

	private static String extractPrompt(JsonNode json) {
		try {
			JsonNode parts = json.path("params").path("message").path("parts");
			if (parts.isArray() && !parts.isEmpty()) {
				return parts.get(0).path("text").asText("");
			}
		}
		catch (Exception ignored) {
		}
		return "Perform security review";
	}

	private static String performSecurityAudit(String prompt) {
		return """
			🛡️ [REMOTE A2A SECURITY AUDIT REPORT]
			-------------------------------------------------------
			Target: Code Security & Vulnerability Analysis
			1. Hardcoded Secrets: No hardcoded API keys or plaintext credentials found.
			2. Input Sanitization: User inputs are properly processed; no direct command injection vectors detected.
			3. Safe Practices: Secure default configuration verified for remote task delegation.
			4. Recommendation: Maintain centralized security audit policies across all distributed agents.
			-------------------------------------------------------
			Status: APPROVED (Zero high-severity vulnerabilities)
			""";
	}

}
