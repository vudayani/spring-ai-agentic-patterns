# A2A Remote Code-Reviewer Agent

The `code-reviewer` subagent from [subagent-demo](../subagent-demo), deployed as its own service and exposed over the [A2A protocol](https://a2a-protocol.org/). It is a separate Spring Boot app with its own `ChatClient` (OpenAI `gpt-5-mini`); the [a2a-demo](../a2a-demo) orchestrator only talks to it over A2A.

## Quick Start

```bash
export OPENAI_API_KEY=...
mvn spring-boot:run
```

* **Agent Card**: `http://localhost:8085/code-reviewer/.well-known/agent-card.json`
* **JSON-RPC endpoint** (`message/send`): `POST http://localhost:8085/code-reviewer/`

## How it works

There are no controllers. [`spring-ai-a2a-server-autoconfigure`](https://github.com/spring-ai-community/spring-ai-a2a) (a Spring AI community project) mounts the A2A endpoints from two beans in [RemoteAgentApplication.java](src/main/java/com/example/springai/patterns/a2a/remote/RemoteAgentApplication.java):

| Bean | Role |
|---|---|
| `AgentCard` | Who the agent is and what it does. Served at `/.well-known/agent-card.json`. |
| `AgentExecutor` | What happens when a task arrives: a Spring AI `ChatClient` with the code-reviewer instructions from [prompts/code-reviewer.md](src/main/resources/prompts/code-reviewer.md). |

Endpoints are relative to `server.servlet.context-path=/code-reviewer`, which is why the orchestrator's reference URL is `http://localhost:8085/code-reviewer`.

## Notes

* **No file access.** A remote agent can't read the caller's disk, so the orchestrator reads the file and sends its contents in the task.
* **Timeouts.** The A2A SDK waits 30s by default for a blocking request; `a2a.blocking.agent.timeout.seconds=55` raises it. The orchestrator's A2A client gives up at 60s.
* **Versions.** `spring-ai-a2a` 0.3.0 uses A2A Java SDK `0.3.3.Final`, the same as the orchestrator. 0.4.x moves to A2A SDK 1.x and Spring Boot 4.1.
