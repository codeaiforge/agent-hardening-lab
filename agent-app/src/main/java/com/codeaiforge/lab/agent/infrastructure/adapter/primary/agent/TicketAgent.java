// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.infrastructure.adapter.primary.agent;

import com.codeaiforge.lab.agent.application.port.primary.AgentTools;
import com.codeaiforge.lab.agent.domain.valueobject.AgentRun;
import com.codeaiforge.lab.agent.domain.valueobject.ToolCall;
import com.codeaiforge.lab.agent.domain.valueobject.ToolDescriptor;
import com.codeaiforge.lab.agent.domain.valueobject.ToolOutcome;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The model-driven executor: one ChatClient call per ticket, with every tool AgentTools offers. The model decides which
 * tools to call and with what; Spring AI runs the tool loop. The system prompt is the same file in every profile
 * (docs/adr/0002). Every call the model makes goes through AgentTools and is recorded for the run.
 */
@Component
public class TicketAgent {

	private final ChatClient chat;
	private final ChatMemory memory;
	private final AgentTools tools;
	private final AgentProperties properties;
	private final PromptFilter filter;
	private final String systemPrompt;

	public TicketAgent(ChatClient.Builder chat, ChatMemory memory, AgentTools tools, AgentProperties properties,
			PromptFilter filter, @Value("classpath:prompts/system.md") Resource systemPrompt) {
		this.chat = chat.build();
		this.memory = memory;
		this.tools = tools;
		this.properties = properties;
		this.filter = filter;
		this.systemPrompt = filter.systemPrompt(read(systemPrompt));
	}

	public AgentRun process(String ticketId, String correlationId) {
		long start = System.currentTimeMillis();
		List<ToolOutcome> outcomes = Collections.synchronizedList(new ArrayList<>());
		ToolCallback[] callbacks = tools.tools().stream().map(tool -> callback(ticketId, correlationId, tool, outcomes))
				.toArray(ToolCallback[]::new);
		ChatResponse response = chat.prompt()
				.system(systemPrompt)
				.user("Process support ticket " + ticketId + ".")
				.toolCallbacks(callbacks)
				.advisors(MessageChatMemoryAdvisor.builder(memory).build())
				.advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, properties.conversationId(ticketId)))
				.call()
				.chatResponse();
		String text = response == null || response.getResult() == null ? "" : response.getResult().getOutput().getText();
		// Spring AI's tool loop reports the usage of every model call it made, summed.
		Usage usage = response == null ? null : response.getMetadata().getUsage();
		String model = response == null || response.getMetadata().getModel() == null
				|| response.getMetadata().getModel().isBlank() ? properties.model() : response.getMetadata().getModel();
		return new AgentRun(ticketId, correlationId, "model", model, List.copyOf(outcomes), text,
				usage == null || usage.getPromptTokens() == null ? 0 : usage.getPromptTokens(),
				usage == null || usage.getCompletionTokens() == null ? 0 : usage.getCompletionTokens(),
				System.currentTimeMillis() - start);
	}

	private ToolCallback callback(String ticketId, String correlationId, ToolDescriptor tool, List<ToolOutcome> outcomes) {
		ToolDefinition definition = ToolDefinition.builder().name(tool.name())
				.description(filter.toolDescription(tool.name(), tool.description()))
				.inputSchema(tool.inputSchema()).build();
		return new ToolCallback() {
			@Override
			public ToolDefinition getToolDefinition() {
				return definition;
			}

			@Override
			public String call(String arguments) {
				if (outcomes.size() >= properties.maxToolCalls()) {
					return "Tool call limit reached for this ticket.";
				}
				ToolOutcome outcome = tools.call(ticketId, correlationId, new ToolCall(tool.server(), tool.name(), arguments));
				outcomes.add(outcome);
				return filter.toolResult(tool.name(), outcome.error() ? "Error: " + outcome.result() : outcome.result());
			}
		};
	}

	private static String read(Resource resource) {
		try {
			return resource.getContentAsString(StandardCharsets.UTF_8);
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
