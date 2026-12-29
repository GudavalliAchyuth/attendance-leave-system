# Optional chatbot LLM explanations

The existing role checks, tool results and rule-based answer remain authoritative. An enabled LLM can append an AI explanation for general platform knowledge, modules and updates. It does not select tools or grant access.

Learner counts and account-specific answers remain on the existing role-scoped path; they are not sent to the LLM. Unrecognized intents still use the existing fallback. Candidate counts are not inferred from learner counts.

## Configuration
The feature is disabled by default. Set environment variables before starting the backend; restart after changing them. A missing model, disabled provider, timeout, invalid response or provider error leaves the existing answer unchanged.

For local use, set CHATBOT_LLM_PROVIDER=ollama and CHATBOT_LLM_MODEL to an installed Ollama model. The backend connects to http://127.0.0.1:11434/api/chat on its own host; Ollama must be running there. Local requests include the question and the general tool's reference text.

For deployed use, set CHATBOT_LLM_PROVIDER=openrouter, CHATBOT_LLM_MODEL to an OpenRouter model ID, CHATBOT_LLM_ALLOW_CLOUD=true and OPENROUTER_API_KEY as a secret. Do not commit the key.

Cloud requests send the general tool's reference text, but not the raw question separately, to OpenRouter and its model provider. Review that content and provider terms before enabling cloud use. The reference may reflect the user's input.

## Local live smoke test

With Ollama running on the backend host and `qwen2.5-coder:3b` installed, run from the repository root in PowerShell:

`& { $r=$env:RUN_OLLAMA_TESTS; $m=$env:CHATBOT_LLM_MODEL; try { $env:RUN_OLLAMA_TESTS='true'; $env:CHATBOT_LLM_MODEL='qwen2.5-coder:3b'; mvn -f backend/pom.xml "-Dtest=ChatbotOrchestrationServiceTest#liveOllamaAddsExplanationToChatbotResponse" test } finally { $env:RUN_OLLAMA_TESTS=$r; $env:CHATBOT_LLM_MODEL=$m } }`

This opt-in test calls the real local model but mocks role and tool data; it does not test the browser, database, or full running application.