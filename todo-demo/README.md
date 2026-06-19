# TodoWriteTool Demo

A demonstration of the `TodoWriteTool` from the Spring AI Agent Utils library. This pattern explicitly forces AI agents to plan and document their work steps before execution, ensuring they don't skip steps during complex or multi-turn requests ("the lost in the middle" problem).

## Overview

In this example, you can give the agent a complex multi-step task like:
*"Find the top 10 prime numbers, group them in pairs, and print them in reverse order. Use TodoWrite to organize your tasks."*

The `TodoWriteTool` allows the LLM to emit task lists. The Spring application catches these lists as `ApplicationEvents` and renders a live, updating progress bar to the console!

## Quick Start

1. Set your API key in your environment:
```bash
export ANTHROPIC_API_KEY=your-key-here
# Or OPENAI_API_KEY / GOOGLE_CLOUD_PROJECT
```

2. Run the application:
```bash
mvn spring-boot:run
```

3. When prompted `> USER: `, paste the query:
```text
Find the top 10 prime numbers, group them in pairs, and print them in reverse order. Use TodoWrite to organize your tasks.
```

4. Watch as the console prints live UI updates showing the agent creating tasks, marking them `in_progress`, and `completed`!

## Architecture

* **TodoWriteTool**: Provides the JSON schema for creating, updating, and marking task items. It strictly enforces that only *one* task can be `in_progress` at a time.
* **Spring ApplicationEvents**: The demo registers a `todoEventHandler` that publishes a `TodoUpdateEvent` every time the tool is called.
* **Event Listener**: A simple `@EventListener` intercepts the event and draws the progress bar (`[✓]`, `[→]`, `[ ]`) in the console.
* **MessageChatMemoryAdvisor**: Crucial for this pattern. The agent needs to "read" its own past tool calls to remember what tasks it has already completed.
