# Email Organization Agent

A Java CLI AI Agent that helps organize emails using Claude's tool-calling capabilities.

## Quick Start

```bash
# Mock mode (default) - uses sample emails
ANTHROPIC_API_KEY=your-key ./gradlew run

# Gmail mode - connects to real Gmail
ANTHROPIC_API_KEY=your-key ./gradlew run --args="--gmail"

# Debug mode
ANTHROPIC_API_KEY=your-key ./gradlew run --args="--debug"
```

## Project Structure

```
src/main/java/com/emailagent/
├── Main.java                      # Entry point, parses --gmail and --debug flags
├── cli/
│   └── EmailAgentRepl.java        # Interactive REPL with JLine
├── agent/
│   ├── AgentOrchestrator.java     # Core OODA loop - coordinates Claude API calls
│   ├── ConversationManager.java   # Manages message history for multi-turn conversations
│   ├── ToolRegistry.java          # Registers and provides tool definitions
│   ├── ToolExecutor.java          # Dispatches tool calls to implementations
│   └── tools/
│       ├── AgentTool.java         # Interface for all tools
│       ├── ListEmailsTool.java    # List emails with filters
│       ├── GetEmailTool.java      # Get full email content
│       ├── SearchEmailsTool.java  # Search by keywords
│       ├── CategorizeEmailTool.java # Assign categories
│       ├── SetPriorityTool.java   # Set priority levels
│       └── GetDigestTool.java     # Generate email summary
├── email/
│   ├── EmailService.java          # Interface (enables mock/Gmail swap)
│   ├── MockEmailService.java      # Uses SQLite with sample data
│   ├── GmailEmailService.java     # Real Gmail via OAuth2
│   └── model/
│       ├── Email.java             # Email data model
│       ├── EmailCategory.java     # WORK, PERSONAL, NEWSLETTER, etc.
│       └── EmailPriority.java     # LOW, NORMAL, HIGH, URGENT
└── persistence/
    ├── DatabaseManager.java       # SQLite connection management
    └── EmailRepository.java       # Email CRUD operations
```

## Available Tools

| Tool | Purpose |
|------|---------|
| `list_emails` | List emails with optional filters (category, priority, unread) |
| `get_email` | Get full email content by ID |
| `search_emails` | Search by keywords in subject/body/sender |
| `categorize_email` | Assign category (NEWSLETTER, WORK, etc.) |
| `set_priority` | Set priority (LOW, NORMAL, HIGH, URGENT) |
| `get_digest` | Generate summary of recent emails |

## Gmail Setup

1. Create project at [Google Cloud Console](https://console.cloud.google.com/)
2. Enable **Gmail API**
3. Create **OAuth 2.0 credentials** (Desktop app)
4. Download `credentials.json` to `src/main/resources/`
5. Add your email as a **Test User** in OAuth consent screen
6. Run with `--gmail` flag

## Key Dependencies

- `com.anthropic:anthropic-java` - Claude API SDK
- `com.google.apis:google-api-services-gmail` - Gmail API
- `org.xerial:sqlite-jdbc` - SQLite database
- `org.jline:jline` - Enhanced terminal/REPL
- `com.fasterxml.jackson` - JSON processing

## Architecture Notes

- **EmailService interface** allows swapping MockEmailService ↔ GmailEmailService
- **Tool definitions** use JSON Schema for Claude's function calling
- **ConversationManager** maintains chat history for context
- **AgentOrchestrator** implements the agentic loop (max 10 tool iterations)
