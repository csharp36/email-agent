# Email Organization Agent

A Java CLI AI Agent that helps organize and manage emails using Claude's tool-calling capabilities. Works with mock data out of the box, or connect to your real Gmail account.

![Java](https://img.shields.io/badge/Java-17-orange)
![Claude](https://img.shields.io/badge/Claude-Sonnet%204-blue)
![License](https://img.shields.io/badge/License-MIT-green)

## Features

- **Natural Language Interface** - Ask questions like "Show me unread emails" or "Categorize the newsletters"
- **Smart Email Organization** - Automatically categorize and prioritize emails
- **Email Search** - Search across subject, body, and sender
- **Daily Digest** - Get AI-generated summaries of your inbox
- **Gmail Integration** - Connect to your real Gmail account via OAuth2
- **Mock Mode** - Try it out immediately with sample data

## Demo

```
> Show me my unread emails

You have 9 unread emails. Here are the highlights:

🚨 URGENT Items:
- Q1 Budget Review Required - from Sarah Chen
- Client Meeting Tomorrow - Prep Needed - from John Manager

📋 HIGH Priority:
- Server Downtime Scheduled - from IT Operations

I recommend addressing the urgent work items first!

> Categorize email-003 as NEWSLETTER

Done! I've categorized "Your Weekly Medium Digest" as NEWSLETTER.

> Give me a digest

EMAIL DIGEST SUMMARY
Total emails: 12 | Unread: 8

PRIORITY BREAKDOWN:
  URGENT: 2
  HIGH: 1
  NORMAL: 9

CATEGORY BREAKDOWN:
  WORK: 5
  PERSONAL: 2
  NEWSLETTER: 1
  ...
```

## Quick Start

### Prerequisites

- Java 17+
- [Anthropic API Key](https://console.anthropic.com/)

### Run with Mock Data

```bash
# Clone the repository
git clone https://github.com/csharp36/email-agent.git
cd email-agent

# Run (uses built-in sample emails)
ANTHROPIC_API_KEY=your-key ./gradlew run
```

### Run with Gmail

```bash
# After completing Gmail Setup below
ANTHROPIC_API_KEY=your-key ./gradlew run --args="--gmail"
```

## Gmail Setup

To connect to your real Gmail account:

1. **Create Google Cloud Project**
   - Go to [Google Cloud Console](https://console.cloud.google.com/)
   - Create a new project

2. **Enable Gmail API**
   - Navigate to "APIs & Services" → "Library"
   - Search for "Gmail API" and enable it

3. **Create OAuth Credentials**
   - Go to "APIs & Services" → "Credentials"
   - Click "Create Credentials" → "OAuth client ID"
   - Choose "Desktop app"
   - Download the JSON file

4. **Add Test User**
   - Go to "APIs & Services" → "OAuth consent screen"
   - Under "Test users", add your Gmail address

5. **Place Credentials**
   ```bash
   cp ~/Downloads/client_secret_*.json src/main/resources/credentials.json
   ```

6. **Run**
   ```bash
   ANTHROPIC_API_KEY=your-key ./gradlew run --args="--gmail"
   ```

   A browser window will open for authentication on first run.

## Available Commands

| Command | Description |
|---------|-------------|
| `quit` / `exit` | Exit the assistant |
| `clear` / `reset` | Clear conversation history |
| `help` | Show help message |

## Agent Tools

The AI agent has access to these tools:

| Tool | Description |
|------|-------------|
| `list_emails` | List emails with filters (category, priority, unread) |
| `get_email` | Get full content of a specific email |
| `search_emails` | Search emails by keywords |
| `categorize_email` | Assign category (WORK, PERSONAL, NEWSLETTER, etc.) |
| `set_priority` | Set priority (LOW, NORMAL, HIGH, URGENT) |
| `get_digest` | Generate inbox summary |

## Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                     EmailAgentRepl                          │
│                    (User Interface)                         │
└─────────────────────────┬───────────────────────────────────┘
                          │
┌─────────────────────────▼───────────────────────────────────┐
│                   AgentOrchestrator                         │
│              (OODA Loop - Max 10 iterations)                │
│  ┌─────────────────────────────────────────────────────┐   │
│  │ 1. Observe  → User input + tool results             │   │
│  │ 2. Orient   → Send context to Claude                │   │
│  │ 3. Decide   → Claude chooses tools or responds      │   │
│  │ 4. Act      → Execute tools, loop back              │   │
│  └─────────────────────────────────────────────────────┘   │
└─────────────────────────┬───────────────────────────────────┘
                          │
┌─────────────────────────▼───────────────────────────────────┐
│                    ToolExecutor                             │
│            ┌──────────────────────────┐                    │
│            │      ToolRegistry        │                    │
│            │  ┌──────────────────┐   │                    │
│            │  │ ListEmailsTool   │   │                    │
│            │  │ GetEmailTool     │   │                    │
│            │  │ SearchEmailsTool │   │                    │
│            │  │ CategorizeEmail  │   │                    │
│            │  │ SetPriorityTool  │   │                    │
│            │  │ GetDigestTool    │   │                    │
│            │  └──────────────────┘   │                    │
│            └──────────────────────────┘                    │
└─────────────────────────┬───────────────────────────────────┘
                          │
┌─────────────────────────▼───────────────────────────────────┐
│                    EmailService                             │
│         ┌─────────────────┬─────────────────┐              │
│         │ MockEmailService│ GmailEmailService│              │
│         │    (SQLite)     │    (OAuth2)     │              │
│         └─────────────────┴─────────────────┘              │
└─────────────────────────────────────────────────────────────┘
```

## Project Structure

```
src/main/java/com/emailagent/
├── Main.java                     # Entry point
├── cli/
│   └── EmailAgentRepl.java       # Interactive REPL
├── agent/
│   ├── AgentOrchestrator.java    # Core agent loop
│   ├── ConversationManager.java  # Message history
│   ├── ToolRegistry.java         # Tool definitions
│   ├── ToolExecutor.java         # Tool dispatch
│   └── tools/                    # Tool implementations
├── email/
│   ├── EmailService.java         # Interface
│   ├── MockEmailService.java     # Mock implementation
│   ├── GmailEmailService.java    # Gmail implementation
│   └── model/                    # Data models
└── persistence/
    ├── DatabaseManager.java      # SQLite setup
    └── EmailRepository.java      # Email CRUD
```

## Tech Stack

- **Language**: Java 17
- **Build**: Gradle (Kotlin DSL)
- **LLM**: Claude via [anthropic-java](https://github.com/anthropics/anthropic-sdk-java)
- **Gmail**: Google APIs Client Library
- **Storage**: SQLite
- **CLI**: JLine 3

## Command Line Options

```bash
./gradlew run --args="[options]"

Options:
  --gmail, -g    Connect to real Gmail account
  --debug, -d    Enable debug output (shows tool calls)
```

## License

MIT

## Acknowledgments

Built with [Claude](https://www.anthropic.com/claude) by Anthropic.
