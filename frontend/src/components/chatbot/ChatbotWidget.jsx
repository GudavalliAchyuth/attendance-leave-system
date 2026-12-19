
import { useState } from 'react';

import ChatbotLauncher from './ChatbotLauncher';
import ChatbotPanel from './ChatbotPanel';

import {
  normalizeChatbotRole,
} from '@/constants/chatbotConstants';

// =========================================
// Account-scoped chatbot widget
// =========================================

function AccountChatbotWidget({
  role,
  userId,
}) {
  const [open, setOpen] = useState(false);

  function handleOpen() {
    setOpen(true);
  }

  function handleClose() {
    setOpen(false);
  }

  return (
    <>
      <ChatbotLauncher
        open={open}
        onOpen={handleOpen}
      />

      <ChatbotPanel
        open={open}
        onClose={handleClose}
        role={role}
        userId={userId}
      />
    </>
  );
}

// =========================================
// Authenticated chatbot entry point
// =========================================

export default function ChatbotWidget({
  role,
  userId,
  enabled = true,
}) {
  const normalizedRole =
    normalizeChatbotRole(role);

  const hasValidRole = [
    'ADMIN',
    'TRAINER',
    'LEARNER',
  ].includes(normalizedRole);

  const hasValidUser =
    userId !== null &&
    userId !== undefined &&
    String(userId).trim() !== '';

  if (
    !enabled ||
    !hasValidRole ||
    !hasValidUser
  ) {
    return null;
  }

  const accountKey = JSON.stringify([
    userId,
    normalizedRole,
  ]);

  return (
    <AccountChatbotWidget
      key={accountKey}
      role={normalizedRole}
      userId={userId}
    />
  );
}
