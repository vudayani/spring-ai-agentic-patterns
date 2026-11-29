# A2A (Agent-to-Agent) Subagent Demo

A demonstration of combining local in-process subagents with remote subagents using the [A2A (Agent-to-Agent) protocol](https://google.github.io/A2A/).

## Overview

In this example, the main orchestrator coordinates both local and remote agents using `TaskTool`:
* **Local Subagent (`java-style-checker`)**: Defined via Markdown, runs in-process inside the same JVM.
* **Remote Subagent (`code-reviewer`)**: An independent microservice on port `8085` communicating via A2A (JSON-RPC over HTTP).

## Quick Start

### 1. Start the Remote Agent (Terminal 1)
```bash
cd a2a-remote-agent
export OPENAI_API_KEY=your-key-here
mvn spring-boot:run
```

### 2. Start the Lead Orchestrator (Terminal 2)
```bash
cd a2a-demo
export OPENAI_API_KEY=your-key-here
mvn spring-boot:run
```

### 3. Watch the Demo Prompt

The orchestrator runs this prompt automatically at startup (`DEMO_PROMPT` in `Application.java`):
```text
Review src/main/java/com/example/springai/patterns/a2a/Application.java for style and security.
```
The style check goes to the local `java-style-checker`; the security review goes over A2A to the remote `code-reviewer` on `:8085`.

Afterwards, the `USER:` prompt stays open for follow-up questions, for example:
* `Run a style check on Application.java` (local only)
* `Run a security audit on Application.java` (remote only)

## Architecture

* **Orchestrator (`a2a-demo`)**: Registers local markdown agents alongside remote A2A endpoints in a single `TaskTool`.
* **A2ASubagentResolver**: Fetches the remote agent's capabilities from `http://localhost:8085/code-reviewer/.well-known/agent-card.json`.
* **A2ASubagentExecutor**: Dispatches tasks to the remote agent using JSON-RPC 2.0.
* **Remote Agent (`a2a-remote-agent`)**: Standalone Spring Boot microservice on port `8085` handling security reviews.
