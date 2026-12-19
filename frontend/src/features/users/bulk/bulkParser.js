import { bulkColumns, emptyBulkRow, MAX_BYTES, MAX_ROWS } from './bulkColumns.js';

function header(value) {
  return String(value ?? '').trim().toLowerCase().replace(/[ _-]/g, '');
}

function cellText(value, column, line) {
  if (value == null) return '';
  if (value instanceof Date && column.key === 'date' && Number.isFinite(value.getTime())) {
    return value.toISOString().slice(0, 10);
  }
  if (typeof value !== 'string') {
    throw new Error('Row ' + line + ' — format ' + column.label +
      ' as text and re-enter it to preserve the original value.');
  }
  const text = value.trim();
  if (text.length > 1024 || text.includes('\0')) {
    throw new Error('Row ' + line + ' — check the ' + column.label + ' field.');
  }
  return text;
}

// Keep source line numbers separate from the one-based API row indexes.
export function mapBulkRows(matrix, role) {
  const columns = bulkColumns(role);
  const entries = [];
  let order;
  for (const [index, cells] of matrix.entries()) {
    const line = index + 1;
    if (!cells || cells.every(value => !String(value ?? '').trim())) continue;
    if (!order) {
      const names = cells.map(header);
      while (names.length && !names.at(-1)) names.pop();
      if (new Set(names).size !== names.length) {
        throw new Error('Remove duplicate column headings.');
      }
      order = names.map(name => columns.find(col => header(col.label) === name));
      if (order.some(col => !col)) {
        throw new Error('Use the matching role template with headers. Remove extra columns, including passwords.');
      }
      const missing = columns.filter(col => col.required && !order.includes(col));
      if (missing.length) {
        throw new Error('Missing columns — ' + missing.map(col => col.label).join(', '));
      }
      continue;
    }
    if (entries.length >= MAX_ROWS) throw new Error('Import up to ' + MAX_ROWS + ' accounts at a time.');
    if (cells.slice(order.length).some(value => String(value ?? '').trim())) {
      throw new Error('Row ' + line + ' has values outside the header columns.');
    }
    const row = emptyBulkRow(role);
    order.forEach((column, i) => {
      row[column.key] = cellText(cells[i], column, line);
    });
    entries.push({ line, row });
  }
  if (!entries.length) throw new Error('Include the header and at least one account.');
  return entries;
}

export async function parseBulkText(text, role, delimiter) {
  if (typeof text !== 'string' || new Blob([text]).size > MAX_BYTES) {
    throw new Error('Enter up to 1 MiB of CSV or spreadsheet text.');
  }
  const { default: Papa } = await import('papaparse');
  const source = text.replace(/^\uFEFF/, '');
  const result = Papa.parse(source, {
    delimiter: delimiter ?? (source.split(/\r?\n/, 1)[0].includes('\t') ? '\t' : ','),
    dynamicTyping: false,
    skipEmptyLines: false,
    preview: 1001,
  });
  if (result.errors.length) throw new Error('Invalid quoting. Check the CSV or pasted cells.');
  if (result.data.length > 1000) throw new Error('Remove excess blank rows before importing.');
  return mapBulkRows(result.data, role);
}

export async function parseBulkFile(file, role) {
  if (!file?.size || file.size > MAX_BYTES) throw new Error('Select a nonempty file up to 1 MiB.');
  if (/\.csv$/i.test(file.name)) {
    let text;
    try {
      text = new TextDecoder('utf-8', { fatal: true }).decode(await file.arrayBuffer());
    } catch {
      throw new Error('Save the CSV file as UTF-8 and try again.');
    }
    return parseBulkText(text, role, ',');
  }
  if (!/\.xlsx$/i.test(file.name)) throw new Error('Choose an .xlsx or .csv file.');
  const { default: readExcelFile } = await import('read-excel-file/browser');
  let sheets;
  try {
    sheets = await readExcelFile(file, { trim: false });
  } catch {
    throw new Error('Unable to read the workbook. Use an unencrypted Excel template.');
  }
  if (sheets.length !== 1) throw new Error('Use one worksheet per import.');
  return mapBulkRows(sheets[0].data, role);
}
