export const CHATBOT_CONFIG = Object.freeze({
  NAME: 'Attendance Assistant',
  MAX_QUESTION_LENGTH: 500,
  MAX_MESSAGES: 100,
  MAX_SUGGESTIONS: 6,
});

export const CHATBOT_MESSAGE_ROLE = Object.freeze({
  USER: 'user',
  ASSISTANT: 'assistant',
});

export const CHATBOT_STATUS = Object.freeze({
  SUCCESS: 'SUCCESS',
  GREETING: 'GREETING',
  CLARIFICATION_REQUIRED: 'CLARIFICATION_REQUIRED',
  ACCESS_DENIED: 'ACCESS_DENIED',
  NO_DATA: 'NO_DATA',
  INVALID_REQUEST: 'INVALID_REQUEST',
  PROCESSING_ERROR: 'PROCESSING_ERROR',
  NETWORK_ERROR: 'NETWORK_ERROR',
});

export const CHATBOT_CONTEXT_TOOL = Object.freeze({
  LEAVE_APPLICATIONS: 'GET_MY_LEAVE_APPLICATIONS',
});

export const CHATBOT_WELCOME_MESSAGES = Object.freeze({
  ADMIN:
    'Hello! I can help you with academy statistics, ' +
    'attendance, pending leave applications, notifications ' +
    'and platform information.',

  TRAINER:
    'Hello! I can help you with assigned batches, ' +
    'dashboard information, pending leave applications ' +
    'and notifications.',

  LEARNER:
    'Hello! I can help you check your attendance, ' +
    'leave information, current batch and notifications.',

  DEFAULT:
    'Hello! How can I help you with the attendance ' +
    'and leave management system today?',
});

export const CHATBOT_SUGGESTIONS = Object.freeze({
  ADMIN: Object.freeze([
    'Show me academy statistics.',
    'How many unassigned learners are there?',
    'How many unassigned trainers are there?',
    'Show pending leave applications.',
    'Show my dashboard.',
    'Show the latest platform updates.',
  ]),

  TRAINER: Object.freeze([
    'Show my assigned batches.',
    'Show pending leave applications.',
    'Show my dashboard.',
    'How many unread notifications do I have?',
    'Show my recent activity.',
    'What are the available modules?',
  ]),

  LEARNER: Object.freeze([
    'What is my attendance percentage?',
    'Show my attendance today.',
    'Was my latest leave application approved?',
    'Show my leave application history.',
    'Show my leave balance.',
    'How many unread notifications do I have?',
  ]),

  DEFAULT: Object.freeze([
    'What can you do?',
    'Show my dashboard.',
    'What are the available modules?',
  ]),
});

// =========================================
// Role normalization
// =========================================

export function normalizeChatbotRole(role) {
  return String(role || '')
    .trim()
    .toUpperCase()
    .replace(/^ROLE_/, '');
}

// =========================================
// Welcome message
// =========================================

export function getChatbotWelcomeMessage(role) {
  const normalizedRole = normalizeChatbotRole(role);

  return (
    CHATBOT_WELCOME_MESSAGES[normalizedRole] ||
    CHATBOT_WELCOME_MESSAGES.DEFAULT
  );
}

// =========================================
// Suggested questions
// =========================================

export function getChatbotSuggestions(role) {
  const normalizedRole = normalizeChatbotRole(role);

  return (
    CHATBOT_SUGGESTIONS[normalizedRole] ||
    CHATBOT_SUGGESTIONS.DEFAULT
  ).slice(0, CHATBOT_CONFIG.MAX_SUGGESTIONS);
}