package com.emailagent.agent;

import com.anthropic.core.JsonValue;
import com.emailagent.agent.tools.AgentTool;

import java.util.Optional;

public class ToolExecutor {
    private final ToolRegistry registry;
    private final boolean debugMode;

    public ToolExecutor(ToolRegistry registry, boolean debugMode) {
        this.registry = registry;
        this.debugMode = debugMode;
    }

    public String execute(String toolName, JsonValue arguments) {
        Optional<AgentTool> toolOpt = registry.getTool(toolName);

        if (toolOpt.isEmpty()) {
            return String.format("Error: Unknown tool '%s'", toolName);
        }

        AgentTool tool = toolOpt.get();

        try {
            if (debugMode) {
                System.out.println("\n[DEBUG] Executing tool: " + toolName);
                System.out.println("[DEBUG] Arguments: " + arguments);
            }

            String result = tool.execute(arguments);

            if (debugMode) {
                System.out.println("[DEBUG] Tool result length: " + result.length() + " chars");
            }

            return result;
        } catch (Exception e) {
            String errorMsg = String.format("Error executing tool '%s': %s", toolName, e.getMessage());
            if (debugMode) {
                e.printStackTrace();
            }
            return errorMsg;
        }
    }
}
