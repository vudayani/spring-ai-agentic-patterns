# AskUserQuestionTool Demo

A demonstration of the `AskUserQuestionTool` from the Spring AI Agent Utils library. This pattern allows an AI agent to explicitly stop and ask the user a structured, multiple-choice (or free text) question during execution when it lacks necessary context, rather than guessing or making assumptions.

## Overview

In this example, the agent acts as an expert travel assistant. When you ask it to recommend an EU country, instead of blindly suggesting a random destination, it will use the `AskUserQuestionTool` to prompt you for:
1. Your main travel interests (e.g., History, Nature, Food).
2. Your travel season.
3. Your budget.

Once you provide the answers via the command line interface, the agent proceeds to generate a highly tailored recommendation.

## Quick Start

1. Set your API key in your environment:
```bash
export OPENAI_API_KEY=your-key-here
# Or ANTHROPIC_API_KEY / GOOGLE_CLOUD_PROJECT
```

2. Run the application:
```bash
mvn spring-boot:run
```

3. The demo prompt runs automatically at startup (`DEMO_PROMPT` in `Application.java`):
```text
Help me choose an EU country to visit next?
```

4. The agent will respond by presenting interactive multiple-choice questions right in your terminal. Type your answers to continue.

5. Afterwards, the `USER: ` prompt stays open for follow-up questions. Press Ctrl+C to exit.

## Architecture

* **AskUserQuestionTool**: The core tool that extends the LLM schema with the ability to yield execution back to the user.
* **CommandLineQuestionHandler**: A pre-built handler (provided by the `spring-ai-agent-utils` library and powered by the `tui4j` framework) that intercepts the LLM's structured question JSON and renders it as an interactive, navigable terminal UI. (In a web app, you would replace this with a handler that sends a WebSocket event to the frontend).
* **MessageChatMemoryAdvisor**: Keeps the conversation context intact across the multi-turn interaction of asking questions and receiving answers.
