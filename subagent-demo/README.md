# Subagent Orchestration Demo

A demonstration of hierarchical agent orchestration using the `TaskTool` from the Spring AI Agent Utils library. This pattern allows a main "orchestrator" agent to delegate specialized tasks to focused subagents, each running in their own isolated context window with dedicated tools and prompts.

## Overview

In this example, the main agent acts as an orchestrator. When you ask it to review a code file, instead of doing it directly, it delegates the work to a specialized `code-reviewer` subagent. The subagent executes its review (using tools like `Read`, `Grep`, `Glob`) and returns its findings. The orchestrator then synthesizes these findings and replies to you.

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

3. When prompted `> USER: `, you can ask it to run agents sequentially:
```text
Run a style check on src/main/java/com/example/springai/patterns/subagent/Application.java
```

4. Or, ask the orchestrator to run multiple subagents in parallel!
```text
Review the code in src/main/java/com/example/springai/patterns/subagent/Application.java. I want you to run the code-reviewer and the java-style-checker subagents simultaneously to give me a full report.
```

4. Watch the console to see the orchestrator `[MAIN]` agent invoke the Task tool to spin up the `[TASK]` code-reviewer subagent!

## Architecture

* **Orchestrator Agent**: Contains general tools and the `TaskTool`. It decides *when* to delegate and to *whom*.
* **TaskTool**: Scans the `agents/` folder at startup, populates the subagent registry, and manages the spawning of subagents.
* **code-reviewer Agent**: A markdown file (`agents/code-reviewer.md`) defining a security/standards checker.
* **java-style-checker Agent**: A markdown file (`agents/java-style-checker.md`) defining a strict style/formatting checker.
* **Context Isolation**: Notice in the logs how the subagent `[TASK]` works independently, and only the final report is sent back to the `[MAIN]` orchestrator context window.
