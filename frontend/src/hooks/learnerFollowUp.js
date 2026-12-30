// Expand only immediate follow-ups. The server reauthorizes the resulting query.
export function learnerFollowUp(text, last) {
  if (last?.tool !== 'GET_LEARNER_DETAILS' || last.success !== true ||
      last.status !== 'SUCCESS') return text;

  const { learnerCode, month, topic } = last.data ?? {};
  if (!/^[A-Za-z0-9_.-]{1,100}$/.test(learnerCode ?? '') ||
      !/^\d{4}-(0[1-9]|1[0-2])$/.test(month ?? '') ||
      !/^(attendance|attendance and leave|(?:(approved|pending|rejected|cancelled) )?leave)$/i.test(topic ?? '')) return text;

  const phrase = text.trim().toLowerCase().replace(/[?!.]+$/, '')
    .replace(/^(?:what about|show(?: me)?|and) /, '');
  if (['last month', 'this month'].includes(phrase)) {
    return `${topic} for ${learnerCode} ${phrase}`;
  }
  const leave = /^(approved|pending|rejected|cancelled) leave$/i.test(topic) ? topic : 'leave';
  const queries = new Map([
    ['documents', leave + ' documents'], ['attachments', leave + ' documents'],
    ['reasons', leave + ' reasons'], ['attendance', 'attendance'],
    ['leave', 'leave'], ['leaves', 'leave'], ['both', 'attendance and leave'],
  ]);
  const query = queries.get(phrase);
  return query ? `${query} for ${learnerCode} ${month}` : text;
}
