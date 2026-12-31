# Attendance Assistant

## How it answers

In `LLM_FIRST` mode the assistant makes up to two model calls per question. General policy definitions can go straight to the model with role-visible references and no record reads. For other requests the planner receives the question, recent questions, selected tool names and the signed-in role's tool catalog. Its JSON can select up to three read-only tools. The server adds any missing mandatory evidence for recognized record questions and validates the entire plan before any live reads, derives arguments locally and uses the authenticated services for data access. The writer receives the current question, relevant history, up to four relevant entries ranked by title and content from the active common and role-specific entries from `chatbot_knowledge` and fresh facts. Simple record lookups omit the manual and send only the relevant facts. Attachment summaries exclude private reasons and file contents. The model generates the answer, including explanations and follow-ups.

The model cannot execute SQL, change records or create download controls. Document buttons come from authorized result rows. Clarifications, permission denials and data errors remain authoritative. A provider timeout, unavailable model, invalid plan or unusable completion invokes the existing rules. The response includes `answerSource` (LLM, RULES or SYSTEM). The chat shows AI or Rules alongside the time.

Knowledge comes from the active database entries, including the modules and policies seeded in V11 and V12. Update those entries when workflows change. The model cannot see unrecorded business decisions or undocumented features. Two module-specific lookups are covered by the shared reference and platform updates. Verify important numbers against reports.

## Setup

- For Ollama set `CHATBOT_LLM_PROVIDER=ollama` and `CHATBOT_LLM_MODEL` to a model installed on the backend host with structured output support. The backend connects to `http://127.0.0.1:11434/api/chat`. Allow 45 seconds per request. The application client permits 100 seconds per turn.
- For OpenRouter set `CHATBOT_LLM_PROVIDER=openrouter`, `CHATBOT_LLM_MODEL` to a structured-output model ID and `OPENROUTER_API_KEY` through the service's secret settings. Set `CHATBOT_LLM_ALLOW_CLOUD=true`, `CHATBOT_LLM_ALLOW_QUESTION_CLOUD=true` and `CHATBOT_LLM_ALLOW_CONTEXT_CLOUD=true` only after approving the data transfer. Planning and routing allow 12 seconds, and answer generation allows 16 seconds. With openrouter/free the normal plan and answer budget is 28 seconds, or up to 56 seconds of model time when both need a second attempt, plus data reads. Direct answers skip planning. Check provider terms, retention and cost before enabling. Restart after configuration changes.
- **Privacy** With full cloud context, the question, recent prompts, role, application knowledge and authorized facts can reach OpenRouter and its model provider, and Groq if separately enabled. Facts may contain student names, identifiers, leave reasons and attendance information. File contents and login tokens are never needed. Keep the new flag off unless that transfer is authorized. Existing limited cloud settings retain their prior module explanations and optional topic-word routing. Provider defaults to none.
- Each new browser conversation has a random ID. Account changes and Start new conversation replace it. The backend keys history by authenticated account, role and conversation. Each instance keeps at most 512 histories of four recent successful question contexts and tool lists. Entries become inaccessible after 15 idle minutes and are removed on read or eviction. Live results are fetched again. Restarting an instance clears memory. Multiple instances need sticky sessions for continuity.

## Diagnosing fallback

For short restatements, the service reuses the last scoped question and tool selection, rechecks permissions and reads fresh facts. A failed grounded turn clears that conversation's previous topic. The direct unread-count question and pending-day percentage example can return a Rules answer if generation or validation fails. Successful replies from either path preserve the topic for the next restatement.

Check the backend logs for model stage (plan or answer), outcome, elapsed milliseconds, provider HTTP errors, read time and validation status. A received response can still fail validation. Direct routes skip planning. These diagnostics omit prompts, credentials, records and response bodies. The same per-stage timeout bounds the HTTP request and the wait for its full body. Unfinished requests are cancelled. With full context and openrouter/free, each request asks OpenRouter to try openrouter/free, google/gemma-4-26b-a4b-it:free and google/gemma-4-31b-it:free in order on provider errors. With Groq disabled, after a transport failure, timeout, malformed completion or rejected content, the same authorized prompt can be sent once more to the two free Gemma routes, 31B first. All outputs pass the same checks. Without Groq, a final HTTP error (including 429) stops the stage. Shared quotas can block all OpenRouter models. Permission denials and clarifications remain authoritative.

## Optional Groq fallback

Use a Groq Free Plan project with no paid billing enabled. The API model ID alone does not enforce a free plan. Store GROQ_API_KEY in the backend secret settings only, and set CHATBOT_GROQ_ENABLED=true after approving the data transfer. Both settings, the existing full-context permissions and openrouter/free are required. To disable Groq, set CHATBOT_GROQ_ENABLED=false and redeploy.

OpenRouter tries its free model list first. If its request fails (including HTTP 429), times out, or fails validation, the second attempt uses Groq openai/gpt-oss-20b with the same authorized input and checks. The Groq request replaces the extra Gemma request, so each stage still has at most two application requests. No fallback occurs for a permission denial. Rules handle exhausted generation. Look for provider=groq and accepted=true in stage logs. A next=groq entry alone does not prove success.

## Verification

Run the normal Calibo CI suite with the provider disabled. GroundedChatServiceTest uses simulated completions, the real tool registry and synthetic role contexts. ChatbotLlmServiceTest covers provider failures. For a local model smoke test with Ollama installed, use the following from the repository root in PowerShell.

`& { $r=$env:RUN_OLLAMA_TESTS; $m=$env:CHATBOT_LLM_MODEL; try { $env:RUN_OLLAMA_TESTS='true'; $env:CHATBOT_LLM_MODEL='qwen2.5-coder:3b'; mvn -f backend/pom.xml "-Dtest=ChatbotOrchestrationServiceTest#ollamaGeneratesAnswerFromModuleReference" test } finally { $env:RUN_OLLAMA_TESTS=$r; $env:CHATBOT_LLM_MODEL=$m } }`

This opt-in test calls the real local model with a synthetic reference; it does not test the browser, database, or full running application.