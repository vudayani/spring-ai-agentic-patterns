# A2A Remote Security Agent

A standalone agent microservice running on port `8081` implementing the [A2A (Agent-to-Agent) protocol](https://google.github.io/A2A/).

## Quick Start

```bash
mvn spring-boot:run
```

* **Agent Endpoint**: `http://localhost:8081/code-reviewer`
* **Agent Card**: `http://localhost:8081/code-reviewer/.well-known/agent-card.json`
