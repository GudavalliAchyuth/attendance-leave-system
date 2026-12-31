import {
  useState,
  useEffect,
  useCallback,
  useRef,
} from 'react';

import { learnerFollowUp } from './learnerFollowUp';
import chatbotService from '@/services/chatbotService';

import {
  CHATBOT_CONFIG,
  CHATBOT_MESSAGE_ROLE,
  CHATBOT_STATUS,
  CHATBOT_CONTEXT_TOOL,
  getChatbotWelcomeMessage,
  getChatbotSuggestions,
} from '@/constants/chatbotConstants';

// =========================================
// Message creation
// =========================================

let messageSequence = 0;

function createMessage(role, content, extra = {}) {
  return {
    id:
      globalThis.crypto?.randomUUID?.() ||
      `${Date.now()}-${++messageSequence}`,
    role,
    content,
    createdAt: new Date().toISOString(),
    ...extra,
  };
}

function createWelcomeMessage(role) {
  return createMessage(
    CHATBOT_MESSAGE_ROLE.ASSISTANT,
    getChatbotWelcomeMessage(role),
    {
      status: CHATBOT_STATUS.GREETING,
      success: true,
    }
  );
}

function createConversation(accountKey, role) {
  return {
    accountKey,
    conversationId: globalThis.crypto?.randomUUID?.(),
    messages: [createWelcomeMessage(role)],
    input: '',
    isLoading: false,
    error: null,
    capabilities: null,
    isCapabilitiesLoading: false,
    capabilitiesError: null,
  };
}

// =========================================
// Identify previous conversation context
// =========================================

function getPreviousContext(messages) {
  const last = messages.at(-1);
  if (last?.tool === "GET_LEARNER_DETAILS") return { previousTool: null, previousApplicationId: null };
  const empty = { previousTool: null, previousApplicationId: null };

  if (last?.role !== CHATBOT_MESSAGE_ROLE.ASSISTANT ||
      last.success !== true) {
    return empty;
  }

  // A clarification keeps the topic only. Never revive an older ID.
  if (last.status === CHATBOT_STATUS.CLARIFICATION_REQUIRED &&
      last.clarifyingLeave) {
    return {
      previousTool: CHATBOT_CONTEXT_TOOL.LEAVE_APPLICATIONS,
      previousApplicationId: null,
    };
  }

  if (last.status !== CHATBOT_STATUS.SUCCESS ||
      typeof last.tool !== 'string') {
    return empty;
  }

  const id = last.selectedApplicationId;
  return {
    previousTool: last.tool,
    previousApplicationId:
      last.tool === CHATBOT_CONTEXT_TOOL.LEAVE_APPLICATIONS &&
      Number.isSafeInteger(id) && id > 0 ? id : null,
  };
}

// =========================================
// Chatbot hook
// =========================================

export default function useChatbot({
  role,
  userId,
  enabled = true,
} = {}) {
  const accountKey = JSON.stringify([
    userId ?? null,
    role ?? null,
    enabled,
  ]);

  const [conversation, setConversation] = useState(
    () => createConversation(accountKey, role)
  );

  const requestRef = useRef(null);
  const capabilitiesRequestRef = useRef(null);

  // =========================================
  // Reset state when account changes
  // =========================================

  if (conversation.accountKey !== accountKey) {
    setConversation(
      createConversation(accountKey, role)
    );
  }

  const accountMatches =
    conversation.accountKey === accountKey;

  // =========================================
  // Account-scoped state updates
  // =========================================

  const updateConversation = useCallback(
    (updater) => {
      setConversation((previous) => {
        if (previous.accountKey !== accountKey) {
          return previous;
        }

        return {
          ...previous,
          ...updater(previous),
        };
      });
    },
    [accountKey]
  );

  // =========================================
  // Request cleanup
  // =========================================

  useEffect(() => {
    return () => {
      requestRef.current?.abort();
      capabilitiesRequestRef.current?.abort();

      requestRef.current = null;
      capabilitiesRequestRef.current = null;
    };
  }, [accountKey]);

  // =========================================
  // Load capabilities
  // =========================================

  const loadCapabilities = useCallback(async () => {
    if (!enabled) {
      return null;
    }

    capabilitiesRequestRef.current?.abort();

    const controller = new AbortController();

    capabilitiesRequestRef.current = controller;

    updateConversation(() => ({
      isCapabilitiesLoading: true,
      capabilitiesError: null,
    }));

    try {
      const result =
        await chatbotService.getCapabilities(
          controller.signal
        );

      if (
        !controller.signal.aborted &&
        capabilitiesRequestRef.current === controller
      ) {
        updateConversation(() => ({
          capabilities: result,
        }));
      }

      return controller.signal.aborted
        ? null
        : result;
    } catch (requestError) {
      if (!controller.signal.aborted) {
        updateConversation(() => ({
          capabilitiesError:
            chatbotService.getErrorMessage(
              requestError
            ),
        }));
      }

      return null;
    } finally {
      if (
        capabilitiesRequestRef.current === controller
      ) {
        capabilitiesRequestRef.current = null;

        if (!controller.signal.aborted) {
          updateConversation(() => ({
            isCapabilitiesLoading: false,
          }));
        }
      }
    }
  }, [enabled, updateConversation]);

  // =========================================
  // Initial capabilities request
  // =========================================

  useEffect(() => {
    if (!enabled) {
      return undefined;
    }

    const controller = new AbortController();

    capabilitiesRequestRef.current = controller;

    chatbotService
      .getCapabilities(controller.signal)
      .then((result) => {
        if (!controller.signal.aborted) {
          updateConversation(() => ({
            capabilities: result,
            capabilitiesError: null,
            isCapabilitiesLoading: false,
          }));
        }
      })
      .catch((requestError) => {
        if (!controller.signal.aborted) {
          updateConversation(() => ({
            capabilitiesError:
              chatbotService.getErrorMessage(
                requestError
              ),
            isCapabilitiesLoading: false,
          }));
        }
      })
      .finally(() => {
        if (
          capabilitiesRequestRef.current === controller
        ) {
          capabilitiesRequestRef.current = null;
        }
      });

    return () => {
      controller.abort();
    };
  }, [enabled, updateConversation]);

  // =========================================
  // Input management
  // =========================================

  const setInput = useCallback(
    (value) => {
      updateConversation((previous) => ({
        input:
          typeof value === 'function'
            ? value(previous.input)
            : value,
      }));
    },
    [updateConversation]
  );

  // =========================================
  // Submit question
  // =========================================

  const sendMessage = useCallback(
    async (question) => {
      if (
        !enabled ||
        !accountMatches ||
        requestRef.current
      ) {
        return false;
      }

      const text = String(
        question ?? conversation.input
      ).trim();

      if (!text) {
        updateConversation(() => ({
          error: 'Please enter a question.',
        }));

        return false;
      }

      if (
        text.length >
        CHATBOT_CONFIG.MAX_QUESTION_LENGTH
      ) {
        updateConversation(() => ({
          error:
            `Question cannot exceed ` +
            `${CHATBOT_CONFIG.MAX_QUESTION_LENGTH} characters.`,
        }));

        return false;
      }

      const {
        previousTool,
        previousApplicationId,
      } = getPreviousContext(
        conversation.messages
      );

      const controller = new AbortController();

      requestRef.current = controller;

      const userMessage = createMessage(
        CHATBOT_MESSAGE_ROLE.USER,
        text
      );

      updateConversation((previous) => ({
        input: '',
        error: null,
        isLoading: true,
        messages: [
          ...previous.messages,
          userMessage,
        ].slice(-CHATBOT_CONFIG.MAX_MESSAGES),
      }));

      try {
        const result =
          await chatbotService.sendMessage(
            learnerFollowUp(text, conversation.messages.at(-1)),
            controller.signal,
            previousTool,
            previousApplicationId,
            conversation.conversationId
          );

        if (
          controller.signal.aborted ||
          requestRef.current !== controller
        ) {
          return false;
        }

        const assistantMessage = createMessage(
          CHATBOT_MESSAGE_ROLE.ASSISTANT,
          result?.message ||
            'No response was received.',
          {
            success: result?.success === true,

            status:
              result?.status ||
              CHATBOT_STATUS.PROCESSING_ERROR,

            answerSource: result?.answerSource,
            tool: result?.tool ?? null,

            data: result?.data ?? null,

            selectedApplicationId:
              result?.data?.selectedApplicationId ?? null,

            clarifyingLeave:
              result?.status === CHATBOT_STATUS.CLARIFICATION_REQUIRED &&
              previousTool === CHATBOT_CONTEXT_TOOL.LEAVE_APPLICATIONS,

            generatedAt:
              result?.generatedAt ?? null,
          }
        );

        updateConversation((previous) => ({
          messages: [
            ...previous.messages,
            assistantMessage,
          ].slice(-CHATBOT_CONFIG.MAX_MESSAGES),
        }));

        return result?.success === true;
      } catch (requestError) {
        if (
          controller.signal.aborted ||
          requestRef.current !== controller
        ) {
          return false;
        }

        const message =
          chatbotService.getErrorMessage(
            requestError
          );

        const errorMessage = createMessage(
          CHATBOT_MESSAGE_ROLE.ASSISTANT,
          message,
          {
            success: false,
            status: CHATBOT_STATUS.NETWORK_ERROR,
          }
        );

        updateConversation((previous) => ({
          error: message,
          messages: [
            ...previous.messages,
            errorMessage,
          ].slice(-CHATBOT_CONFIG.MAX_MESSAGES),
        }));

        return false;
      } finally {
        if (requestRef.current === controller) {
          requestRef.current = null;

          updateConversation(() => ({
            isLoading: false,
          }));
        }
      }
    },
    [
      enabled,
      accountMatches,
      conversation.input,
      conversation.conversationId,
      conversation.messages,
      updateConversation,
    ]
  );

  // =========================================
  // Cancel active request
  // =========================================

  const cancelRequest = useCallback(() => {
    requestRef.current?.abort();
    requestRef.current = null;

    updateConversation(() => ({
      isLoading: false,
    }));
  }, [updateConversation]);

  // =========================================
  // Start new conversation
  // =========================================

  const clearConversation = useCallback(() => {
    cancelRequest();

    const welcomeMessage =
      createWelcomeMessage(role);

    updateConversation(() => ({
      conversationId: globalThis.crypto?.randomUUID?.(),
      messages: [welcomeMessage],
      input: '',
      error: null,
      isLoading: false,
    }));
  }, [
    role,
    cancelRequest,
    updateConversation,
  ]);

  // =========================================
  // Clear error
  // =========================================

  const clearError = useCallback(() => {
    updateConversation(() => ({
      error: null,
    }));
  }, [updateConversation]);

  // =========================================
  // Derived state
  // =========================================

  const isActive = enabled && accountMatches;

  const suggestions = getChatbotSuggestions(role);

  const remainingCharacters =
    CHATBOT_CONFIG.MAX_QUESTION_LENGTH -
    conversation.input.length;

  const canSend =
    isActive &&
    !conversation.isLoading &&
    conversation.input.trim().length > 0 &&
    remainingCharacters >= 0;

  return {
    messages: isActive
      ? conversation.messages
      : [],

    input: isActive
      ? conversation.input
      : '',

    setInput,

    isLoading:
      isActive && conversation.isLoading,

    error: isActive
      ? conversation.error
      : null,

    capabilities: isActive
      ? conversation.capabilities
      : null,

    isCapabilitiesLoading:
      isActive &&
      (
        conversation.isCapabilitiesLoading ||
        (
          conversation.capabilities === null &&
          conversation.capabilitiesError === null
        )
      ),

    capabilitiesError: isActive
      ? conversation.capabilitiesError
      : null,

    suggestions,
    remainingCharacters,
    canSend,

    sendMessage,
    cancelRequest,
    clearConversation,
    clearError,
    loadCapabilities,
  };
}
