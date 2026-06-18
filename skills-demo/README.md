# Skills Demo

A focused demonstration of the SkillsTool system for building custom AI agent capabilities without hardcoding knowledge into the application or prompt.

## Overview

This demo shows how to create and use AI agent skills - specialized modular capabilities defined in Markdown files that can include helper scripts, reference documentation, and corporate policies.

## Features

* **code-reviewer** skill - Audits Java code against security rules and internal company standards.
* Automatically invokes a local Python script to perform security scanning.
* Classpath-based skill loading for packaged applications.
* Demonstrates LLM executing Shell scripts via a skill without loading the actual script code into the context window.

## Quick Start

### Prerequisites

* Java 17+
* Maven 3.6+
* AI provider API key (Anthropic, OpenAI, or Google)
* Python 3.9+ (for running the local security scanner)

### Setup

1. Set your API key:

```bash
export ANTHROPIC_API_KEY=your-key-here
# Or use OpenAI: export OPENAI_API_KEY=your-key-here
# Or use Google: export GOOGLE_CLOUD_PROJECT=your-project-id
```

2. Run the demo:

```bash
mvn spring-boot:run
```

## How It Works

The demo executes a single prompt that:

1. Asks the AI agent to review the `Application.java` source file using the `code-reviewer` skill.
2. The AI matches the intent to the `code-reviewer` skill using progressive disclosure.
3. The AI loads the full `SKILL.md` instructions.
4. The instructions tell the AI to execute the `security_scanner.py` script via the shell.
5. The AI reads the output of the scanner and combines it with its own review to give a final response.

### Example Code

```java
var answer = chatClient.prompt("""
    Please review the code in src/main/java/com/example/springai/patterns/skills/Application.java 
    for security issues, best practices, and company standards.
    """).call().content();
```

## Skills Configuration

Skills are loaded from classpath resources in `src/main/resources/.claude/skills/`:

```
src/main/resources/.claude/skills/
└── code-reviewer/
    ├── SKILL.md                    # Skill definition and instructions
    ├── references/
    │   └── company_standards.md    # Corporate policies
    └── scripts/
        └── security_scanner.py     # Python script to analyze code
```

## Architecture

The demo uses:

* **SkillsTool** - Loads and manages the agent skills and their markdown instructions.
* **ShellTools** - Executes shell commands (running the Python security scanner script).
* **FileSystemTools** - Reads/writes files (reading the source files or references).

## License

Apache License 2.0
