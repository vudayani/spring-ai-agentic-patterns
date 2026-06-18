#!/usr/bin/env python3
import sys
import re

if len(sys.argv) < 2:
    print("Usage: security_scanner.py <file_path>")
    sys.exit(1)

file_path = sys.argv[1]
issues_found = []

try:
    with open(file_path, 'r') as f:
        content = f.read()
        
        if "System.out.println" in content:
            issues_found.append("[WARNING] Found System.out.println. Use a proper logging framework.")
            
        if re.search(r'(?i)api[-_]?key\s*=\s*["\'][^"\']+["\']', content):
            issues_found.append("[CRITICAL] Hardcoded API key detected in source file!")
            
except Exception as e:
    print(f"Error reading file: {e}")
    sys.exit(1)

print("--- SECURITY SCANNER REPORT ---")
if not issues_found:
    print("No obvious security issues found.")
else:
    for issue in issues_found:
        print(issue)
print("-------------------------------")
