package com.emailagent.agent.tools;

import com.anthropic.models.messages.Tool;
import com.anthropic.core.JsonValue;

public interface AgentTool {
    String getName();
    String getDescription();
    Tool getToolDefinition();
    String execute(JsonValue arguments);
}
