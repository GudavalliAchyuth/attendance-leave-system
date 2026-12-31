import apiClient, {
  unwrapResponse,
  getErrorMessage,
} from '@/api/apiClient';

import {
  CHATBOT_CONFIG,
  CHATBOT_CONTEXT_TOOL,
} from '@/constants/chatbotConstants';

export const chatbotService = {
  // =========================================
  // Submit chatbot question with context
  // =========================================

  async sendMessage(
    question,
    signal,
    previousTool = null,
    previousApplicationId = null,
    conversationId = null
  ) {
    const normalizedQuestion = question?.trim();

    if (!normalizedQuestion) {
      throw new Error('Please enter a question.');
    }

    if (
      normalizedQuestion.length >
      CHATBOT_CONFIG.MAX_QUESTION_LENGTH
    ) {
      throw new Error(
        `Question cannot exceed ` +
        `${CHATBOT_CONFIG.MAX_QUESTION_LENGTH} characters.`
      );
    }

    const payload = {
      question: normalizedQuestion,
    };

    if (conversationId) payload.conversationId = conversationId;

    // Previous conversation topic

    if (
      typeof previousTool === 'string' &&
      previousTool.trim() &&
      previousTool.length <= 80
    ) {
      payload.previousTool = previousTool.trim();
    }

    // Previous leave application reference

    if (
      payload.previousTool ===
        CHATBOT_CONTEXT_TOOL.LEAVE_APPLICATIONS &&
      Number.isSafeInteger(previousApplicationId) &&
      previousApplicationId > 0
    ) {
      payload.previousApplicationId =
        previousApplicationId;
    }

    const response = await apiClient.post(
      '/chatbot/chat',
      payload,
      {
        timeout: 100000,
        signal,
      }
    );

    return unwrapResponse(response);
  },

  // =========================================
  // Retrieve authorized capabilities
  // =========================================

  async getCapabilities(signal) {
    const response = await apiClient.get(
      '/chatbot/capabilities',
      {
        signal,
      }
    );

    return unwrapResponse(response);
  },

  // =========================================
  // Error handling
  // =========================================

  getErrorMessage(error) {
    return getErrorMessage(error);
  },
};

export default chatbotService;