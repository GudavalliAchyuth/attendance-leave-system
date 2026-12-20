export async function checkTrainer(get, selected, date) {
  const lines = ['Trainer checks · ' + date];
  async function check(label, path, params, describe = () => '') {
    let response;
    try {
      response = await get(path, params);
      const data = response.data?.data;
      if (response.data?.success !== true || data == null) throw new Error();
      const detail = describe(data);
      lines.push(label + ' · HTTP ' + response.status + detail);
      return data;
    } catch (error) {
      const status = error.response?.status;
      lines.push(label + ' · ' + (status ? 'HTTP ' + status :
        response ? 'Unexpected response' : 'Network error or timeout'));
      return null;
    }
  }

  const list = await check('My batches', '/batches/me', {}, (items) => {
    if (!Array.isArray(items)) throw new Error();
    return ' · ' + items.length;
  });
  const batch = list?.find((item) => String(item?.id) === selected);
  if (batch && /^[1-9][0-9]*$/.test(selected)) {
    await check('Details', '/batches/' + selected, {}, (data) => {
      if (String(data.id) !== selected) throw new Error();
      return '';
    });
    await check('Learners', '/assignments/batches/' + selected + '/trainer-roster', {}, (rows) => {
      if (!Array.isArray(rows) || rows.some((row) => !row?.assignment?.learner?.learnerCode ||
          !row.assignment.learner.fullName || String(row.assignment.batch?.id) !== selected)) {
        throw new Error();
      }
      const count = Number(batch.activeLearnerCount);
      return ' · ' + rows.length + ' rows' + (Number.isInteger(count) ? ' · card count ' + count : '');
    });
    await check('Attendance', '/dashboard/trainer/batches/' + selected + '/daily', { date });
    await check('Daily report', '/reports/daily', { batchId: selected, date });
  } else {
    lines.push('Batch checks skipped · no matching current assignment');
  }
  await check('Dashboard', '/dashboard/trainer', {});
  await check('Pending leave', '/leaves', { status: 'PENDING', page: 0, size: 5 });
  await check('Notifications', '/notifications', { page: 0, size: 5 });
  return lines.join('\n');
}
