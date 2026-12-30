# Optional chatbot LLM integration

The existing rule path runs first. When it selects the knowledge fallback, an optional classifier can suggest one of a finite set of read-only tools. The backend registry and service authorization remain authoritative; a model cannot grant access.

Unsupported labels, provider errors or timeouts leave the rule-based fallback in place. Account-specific tool results are not sent to the model. Routing is limited: the model cannot run arbitrary queries, download files or modify records. Chat supports a scoped leave roster by learner code, application status and period. Document buttons reuse the authenticated download endpoint.

## Configuration
The feature is disabled by default. Set environment variables before starting the backend; restart after changing them. A missing model, disabled provider, timeout, invalid response or provider error leaves the existing answer unchanged.

For local use, set CHATBOT_LLM_PROVIDER=ollama and CHATBOT_LLM_MODEL to an installed Ollama model. The backend connects to http://127.0.0.1:11434/api/chat on its own host; Ollama must be running there. Local requests include the question and the general tool's reference text.

For deployed use, set CHATBOT_LLM_PROVIDER=openrouter, CHATBOT_LLM_MODEL to an OpenRouter model ID, CHATBOT_LLM_ALLOW_CLOUD=true and OPENROUTER_API_KEY as a secret. Do not commit the key.

Cloud explanations are limited to the available module list. Cloud question routing is separately disabled by default; setting CHATBOT_LLM_ALLOW_QUESTION_CLOUD=true alongside CHATBOT_LLM_ALLOW_CLOUD=true sends up to 30 allowlisted topic words to OpenRouter and its model provider. These words can still indicate user intent. Identifiers, dates and filters are processed locally. Review the data and provider terms before enabling it.

## Local live smoke test

With Ollama running on the backend host and `qwen2.5-coder:3b` installed, run from the repository root in PowerShell:

`& { $r=$env:RUN_OLLAMA_TESTS; $m=$env:CHATBOT_LLM_MODEL; try { $env:RUN_OLLAMA_TESTS='true'; $env:CHATBOT_LLM_MODEL='qwen2.5-coder:3b'; mvn -f backend/pom.xml "-Dtest=ChatbotOrchestrationServiceTest#liveOllamaAddsExplanationToChatbotResponse" test } finally { $env:RUN_OLLAMA_TESTS=$r; $env:CHATBOT_LLM_MODEL=$m } }`

This opt-in test calls the real local model but mocks role and tool data; it does not test the browser, database, or full running application.