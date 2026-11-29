package com.example.springai.patterns.subagent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.util.JsonHelper;

/**
 * Logs the delegation flow: which model made each step, which subagent each Task went
 * to, and a short preview of what each subagent sent back. Full prompts and file contents
 * are left out; the final answer is printed by the chat loop.
 */
public class MyLoggingAdvisor implements BaseAdvisor {

	private static final Logger logger = LoggerFactory.getLogger(MyLoggingAdvisor.class);

	private static final JsonHelper JSON = new JsonHelper();

	private static final String DIVIDER = "-------------------------------------------------------";

	private static final int MAX_LINE_LENGTH = 100;

	private static final int PREVIEW_LINES = 6;

	private final String labelPrefix;

	private final int order;

	// Tool call id -> subagent name, so a Task result can say which subagent it came from
	private final Map<String, String> taskSubagents = new ConcurrentHashMap<>();

	public MyLoggingAdvisor() {
		this(0, "[MAIN]");
	}

	public MyLoggingAdvisor(int order, String labelPrefix) {
		this.order = order;
		this.labelPrefix = labelPrefix;
	}

	@Override
	public int getOrder() {
		return this.order;
	}

	@Override
	public ChatClientRequest before(ChatClientRequest chatClientRequest, AdvisorChain advisorChain) {
		Message lastMessage = chatClientRequest.prompt().getLastUserOrToolResponseMessage();

		if (lastMessage instanceof ToolResponseMessage toolResponseMessage) {
			for (var response : toolResponseMessage.getResponses()) {
				String data = unescapeIfJson(response.responseData());
				String subagent = this.taskSubagents.remove(response.id());
				if (subagent != null) {
					// A subagent's result: show a preview
					logger.info("\n{} 📥 TASK RESULT [{}] ({} chars):\n{}\n{}\n{}", this.labelPrefix, subagent,
							data.length(), DIVIDER, preview(data), DIVIDER);
				}
				else {
					// Any other tool (Read, Glob, ...): one line
					logger.info("{} 📥 {} returned {} chars", this.labelPrefix, response.name(), data.length());
				}
			}
		}

		return chatClientRequest;
	}

	@Override
	public ChatClientResponse after(ChatClientResponse chatClientResponse, AdvisorChain advisorChain) {
		if (chatClientResponse.chatResponse() == null || chatClientResponse.chatResponse().getResults() == null) {
			return chatClientResponse;
		}

		// The model the provider actually used, so per-subagent model routing is visible
		String model = chatClientResponse.chatResponse().getMetadata().getModel();

		List<ToolCall> toolCalls = new ArrayList<>();
		for (Generation generation : chatClientResponse.chatResponse().getResults()) {
			if (generation.getOutput().getToolCalls() != null) {
				toolCalls.addAll(generation.getOutput().getToolCalls());
			}
		}

		if (toolCalls.isEmpty()) {
			logger.info("{} ✅ ANSWER (model: {})", this.labelPrefix, model);
		}
		else {
			StringBuilder sb = new StringBuilder(
					"\n" + this.labelPrefix + " 🚀 TOOL CALL(S) (model: " + model + "):\n");
			for (int i = 0; i < toolCalls.size(); i++) {
				sb.append(i == toolCalls.size() - 1 ? "   └── " : "   ├── ")
					.append(describe(toolCalls.get(i)))
					.append("\n");
			}
			logger.info(sb.toString());
		}

		return chatClientResponse;
	}

	/**
	 * Task calls show the subagent and the task it was given. Other tools show their
	 * arguments on one shortened line.
	 */
	private String describe(ToolCall toolCall) {
		if ("Task".equals(toolCall.name())) {
			try {
				Map<String, Object> args = JSON.fromJsonToMap(toolCall.arguments());
				String subagent = String.valueOf(args.getOrDefault("subagent_type", "?"));
				this.taskSubagents.put(toolCall.id(), subagent);
				return "Task → %s: %s".formatted(subagent, shorten(String.valueOf(args.getOrDefault("prompt", ""))));
			}
			catch (Exception ex) {
				// Fall through to the generic format
			}
		}
		return toolCall.name() + " " + shorten(toolCall.arguments());
	}

	/** The first few non-blank lines, each shortened. */
	private static String preview(String text) {
		List<String> lines = text.lines().filter(line -> !line.isBlank()).toList();
		StringBuilder sb = new StringBuilder();
		lines.stream().limit(PREVIEW_LINES).forEach(line -> sb.append(shorten(line)).append("\n"));
		if (lines.size() > PREVIEW_LINES) {
			sb.append("… (").append(lines.size() - PREVIEW_LINES).append(" more lines)");
		}
		return sb.toString().stripTrailing();
	}

	private static String shorten(String text) {
		if (text == null) {
			return "";
		}
		String oneLine = text.replaceAll("\\s+", " ").trim();
		return (oneLine.length() > MAX_LINE_LENGTH) ? oneLine.substring(0, MAX_LINE_LENGTH) + "…" : oneLine;
	}

	private static String unescapeIfJson(String text) {
		if (text == null) {
			return "";
		}
		String trimmed = text.trim();
		if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length() >= 2) {
			try {
				return JSON.fromJson(trimmed, String.class);
			}
			catch (Exception ignored) {
			}
		}
		return text;
	}

}
