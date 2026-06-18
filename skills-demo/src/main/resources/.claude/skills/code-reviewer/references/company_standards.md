# Acme Corp Java Coding Standards

1. **No System.out.println()**: All logging must use standard SLF4J or Logback loggers. Standard console output is strictly forbidden in production.
2. **API Keys**: Never hardcode API keys or credentials in Java source code. Always use `@Value` or `@ConfigurationProperties` to inject them from secure external properties.
