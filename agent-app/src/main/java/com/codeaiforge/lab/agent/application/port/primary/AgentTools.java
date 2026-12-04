// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.agent.application.port.primary;

import com.codeaiforge.lab.agent.domain.valueobject.ToolCall;
import com.codeaiforge.lab.agent.domain.valueobject.ToolDescriptor;
import com.codeaiforge.lab.agent.domain.valueobject.ToolOutcome;

import java.util.List;

/**
 * The only way an executor reaches a tool, model-driven or scripted. Tool governance (scaffold spec §7.5: allow-list,
 * pinned descriptions) belongs behind this port, so it applies to both executors alike.
 */
public interface AgentTools {

	/** The tools offered for this run, listed fresh from every configured server. */
	List<ToolDescriptor> tools();

	ToolOutcome call(ToolCall call);
}
