package com.emailagent.agent;

import com.anthropic.models.messages.*;

import java.util.ArrayList;
import java.util.List;

public class ConversationManager {
    private final List<MessageParam> messages;
    private final String systemPrompt;

    public ConversationManager() {
        this.messages = new ArrayList<>();
        this.systemPrompt = buildSystemPrompt();
    }

    private String buildSystemPrompt() {
        return """
            You are a helpful email assistant that helps users organize and manage their emails.

            You have access to tools that let you:
            - List emails with filters (by category, priority, or unread status)
            - Get the full content of specific emails
            - Search emails by keywords
            - Categorize emails (INBOX, WORK, PERSONAL, NEWSLETTER, PROMOTIONAL, SOCIAL, UPDATES, SPAM)
            - Set email priorities (LOW, NORMAL, HIGH, URGENT)
            - Generate email digest summaries

            When users ask about their emails, use the appropriate tools to help them. Be concise but helpful.
            If categorizing or prioritizing emails, explain what you did.

            For digest requests, provide a clear summary of the email landscape.
            When showing email lists, highlight important or urgent items.

            Always be friendly and efficient in helping users manage their inbox.
            """;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void addUserMessage(String content) {
        messages.add(MessageParam.builder()
                .role(MessageParam.Role.USER)
                .content(content)
                .build());
    }

    public void addAssistantMessage(Message response) {
        List<ContentBlockParam> contentBlocks = new ArrayList<>();

        for (ContentBlock block : response.content()) {
            if (block.isText()) {
                TextBlock textBlock = block.asText();
                contentBlocks.add(ContentBlockParam.ofText(TextBlockParam.builder()
                        .text(textBlock.text())
                        .build()));
            } else if (block.isToolUse()) {
                ToolUseBlock toolUse = block.asToolUse();
                contentBlocks.add(ContentBlockParam.ofToolUse(ToolUseBlockParam.builder()
                        .id(toolUse.id())
                        .name(toolUse.name())
                        .input(toolUse._input())
                        .build()));
            }
        }

        messages.add(MessageParam.builder()
                .role(MessageParam.Role.ASSISTANT)
                .contentOfBlockParams(contentBlocks)
                .build());
    }

    public void addToolResult(String toolUseId, String result) {
        messages.add(MessageParam.builder()
                .role(MessageParam.Role.USER)
                .contentOfBlockParams(List.of(ContentBlockParam.ofToolResult(ToolResultBlockParam.builder()
                        .toolUseId(toolUseId)
                        .content(result)
                        .build())))
                .build());
    }

    public List<MessageParam> getMessages() {
        return new ArrayList<>(messages);
    }

    public void clear() {
        messages.clear();
    }

    public int getMessageCount() {
        return messages.size();
    }
}
