export function fieldUpdater(setForm, setErrors, setServerError) {
  return (key, value) => {
    setForm(previous => ({ ...previous, [key]: value }));
    setErrors(previous => ({ ...previous, [key]: undefined }));
    setServerError('');
  };
}
