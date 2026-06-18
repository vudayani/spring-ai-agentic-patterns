---
name: code-reviewer
description: Reviews Java code for best practices, security issues, and Spring Framework conventions. Use when user asks to review, analyze, or audit code.
---

# Code Reviewer

## Instructions
When reviewing code:
1. Check for security vulnerabilities (SQL injection, XSS, hardcoded secrets)
2. Verify Spring Boot best practices (proper use of @Service, @Repository, dependency injection)
3. Look for potential null pointer exceptions
4. Suggest improvements for readability and maintainability
5. Provide specific line-by-line feedback with code examples

**Important Analysis Step**:
Before giving your final review, ALWAYS run the security scanner script to check for common vulnerabilities.
Call `python3 scripts/security_scanner.py <file_path>` and incorporate its findings into your review.

**Corporate Standards**:
If you find any code violating company standards, refer to `references/company_standards.md` to explain why it is wrong.
