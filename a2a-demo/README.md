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
mvn spring-boot:run
```

### 2. Start the Lead Orchestrator (Terminal 2)
```bash
cd a2a-demo
export ANTHROPIC_API_KEY=your-key-here
mvn spring-boot:run
```

### 3. Try the Prompts

* **Local Delegation** (handled in-memory by `java-style-checker`):
```text
Run a style check on Application.java
```

* **Remote A2A Delegation** (delegated over HTTP to the `code-reviewer` agent on `:8085`):
```text
Run a security audit on Application.java
```

## Architecture

* **Orchestrator (`a2a-demo`)**: Registers local markdown agents alongside remote A2A endpoints in a single `TaskTool`.
* **A2ASubagentResolver**: Fetches the remote agent's capabilities from `http://localhost:8085/code-reviewer/.well-known/agent-card.json`.
* **A2ASubagentExecutor**: Dispatches tasks to the remote agent using JSON-RPC 2.0.
* **Remote Agent (`a2a-remote-agent`)**: Standalone Spring Boot microservice on port `8085` handling security reviews.
