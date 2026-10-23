package com.example.springai.patterns.a2a;

import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.Generation;

public class MyLoggingAdvisor implements BaseAdvisor {

	private static final Logger logger = LoggerFactory.getLogger(MyLoggingAdvisor.class);

	private static final ObjectMapper MAPPER = new ObjectMapper();

	private final String labelPrefix;

	private final int order;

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
			for (var toolResponse : toolResponseMessage.getResponses()) {
				String data = unescapeIfJson(toolResponse.responseData());
				logger.info("\n{} 📥 TOOL RESPONSE [{}]:\n"
						+ "-------------------------------------------------------\n"
						+ "{}\n"
						+ "-------------------------------------------------------",
						labelPrefix, toolResponse.name(), data.trim());
			}
		}

		return chatClientRequest;
	}

	@Override
	public ChatClientResponse after(ChatClientResponse chatClientResponse, AdvisorChain advisorChain) {
		if (chatClientResponse.chatResponse() == null || chatClientResponse.chatResponse().getResults() == null) {
			return chatClientResponse;
		}

		for (Generation generation : chatClientResponse.chatResponse().getResults()) {
			var message = generation.getOutput();
			if (message.getToolCalls() != null && !message.getToolCalls().isEmpty()) {
				StringBuilder sb = new StringBuilder("\n" + labelPrefix + " 🚀 DELEGATING TOOL CALL(S):\n");
				for (var toolCall : message.getToolCalls()) {
					sb.append("   ├── Tool: ").append(toolCall.name()).append("\n");
					sb.append("   └── Arguments: ").append(toolCall.arguments()).append("\n");
				}
				logger.info(sb.toString());
			}
		}

		return chatClientResponse;
	}

	private static String unescapeIfJson(String text) {
		if (text == null) {
			return "";
		}
		String trimmed = text.trim();
		if (trimmed.startsWith("\"") && trimmed.endsWith("\"") && trimmed.length() >= 2) {
			try {
				return MAPPER.readValue(trimmed, String.class);
			}
			catch (Exception ignored) {
			}
		}
		return text;
	}

}
