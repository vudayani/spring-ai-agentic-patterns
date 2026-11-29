# TodoWriteTool Demo

A demonstration of the `TodoWriteTool` from the Spring AI Agent Utils library. This pattern explicitly forces AI agents to plan and document their work steps before execution, ensuring they don't skip steps during complex or multi-turn requests ("the lost in the middle" problem).

## Overview

In this example, you can give the agent a complex multi-step task like:
*"Find the first 10 prime numbers, group them into pairs, and print the pairs in reverse order. Use TodoWrite to organize your tasks."*

The prompt is in the code (`DEMO_PROMPT`), so the demo runs it as soon as the app starts.

The `TodoWriteTool` allows the LLM to emit task lists. The Spring application catches these lists as `ApplicationEvents` and renders a live, updating progress bar to the console!

## Quick Start

1. Set your API key in your environment:
```bash
export OPENAI_API_KEY=your-key-here
```

2. Run the application:
```bash
mvn spring-boot:run
```

3. The demo prompt runs automatically. Watch the console print live updates as the agent creates tasks, marks them `in_progress`, and then `completed`.

4. Afterwards, the `> USER: ` prompt stays open for follow-up questions. Press Ctrl+C to exit.

## Architecture

* **TodoWriteTool**: Provides the JSON schema for creating, updating, and marking task items. It strictly enforces that only *one* task can be `in_progress` at a time.
* **Spring ApplicationEvents**: The demo registers a `todoEventHandler` that publishes a `TodoUpdateEvent` every time the tool is called.
* **Event Listener**: A simple `@EventListener` intercepts the event and draws the progress bar (`[✓]`, `[→]`, `[ ]`) in the console.
* **MessageChatMemoryAdvisor**: Only needed for follow-up messages. Within one request, Spring AI's tool-calling loop already sends all earlier TodoWrite calls back to the model, so it knows which tasks are done.
