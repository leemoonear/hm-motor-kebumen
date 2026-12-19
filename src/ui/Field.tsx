import { useId, useState } from 'react'
import type { ChangeEvent, ReactNode } from 'react'

type BaseFieldProps = {
  label?: string
  hint?: string
  error?: string
  disabled?: boolean
  className?: string
}

export function TextField({
  label,
  hint,
  error,
  disabled,
  className,
  id,
  ...props
}: BaseFieldProps & React.InputHTMLAttributes<HTMLInputElement>) {
  const fallbackId = useId()
  const fieldId = id ?? fallbackId
  return (
    <label className={className ?? 'field-wrap'} htmlFor={fieldId}>
      {label && <span className="field-label">{label}</span>}
      <input
        {...props}
        id={fieldId}
        disabled={disabled}
        aria-invalid={error ? true : undefined}
        className={error ? 'field-input field-error' : 'field-input'}
      />
      {hint && !error && <small className="field-hint-text">{hint}</small>}
      {error && <small className="field-error-text" role="alert">{error}</small>}
    </label>
  )
}

export function TextAreaField({
  label,
  hint,
  error,
  disabled,
  className,
  id,
  ...props
}: BaseFieldProps & React.TextareaHTMLAttributes<HTMLTextAreaElement>) {
  const fallbackId = useId()
  const fieldId = id ?? fallbackId
  return (
    <label className={className ?? 'field-wrap'} htmlFor={fieldId}>
      {label && <span className="field-label">{label}</span>}
      <textarea
        {...props}
        id={fieldId}
        disabled={disabled}
        aria-invalid={error ? true : undefined}
        className={error ? 'field-input field-textarea field-error' : 'field-input field-textarea'}
      />
      {hint && !error && <small className="field-hint-text">{hint}</small>}
      {error && <small className="field-error-text" role="alert">{error}</small>}
    </label>
  )
}

export function SelectField({
  label,
  hint,
  error,
  disabled,
  className,
  id,
  children,
  ...props
}: BaseFieldProps & React.SelectHTMLAttributes<HTMLSelectElement> & { children: ReactNode }) {
  const fallbackId = useId()
  const fieldId = id ?? fallbackId
  return (
    <label className={className ?? 'field-wrap'} htmlFor={fieldId}>
      {label && <span className="field-label">{label}</span>}
      <select
        {...props}
        id={fieldId}
        disabled={disabled}
        aria-invalid={error ? true : undefined}
        className={error ? 'field-input field-error' : 'field-input'}
      >
        {children}
      </select>
      {hint && !error && <small className="field-hint-text">{hint}</small>}
      {error && <small className="field-error-text" role="alert">{error}</small>}
    </label>
  )
}

type FileUploadFieldProps = {
  accept?: string
  label: string
  hint?: string
  error?: string
  busy?: boolean
  disabled?: boolean
  name?: string
  keepValue?: boolean
  hideFileName?: boolean
  previewUrl?: string
  progress?: number | null
  className?: string
  onFileSelect: (file: File, event: ChangeEvent<HTMLInputElement>) => void
  onPickerStart?: () => void
  onPickerEnd?: () => void
}

export function FileUploadField({
  accept,
  label,
  hint,
  error,
  busy,
  disabled,
  name,
  keepValue,
  hideFileName,
  previewUrl,
  progress,
  className,
  onFileSelect,
  onPickerStart,
  onPickerEnd,
}: FileUploadFieldProps) {
  const [fileName, setFileName] = useState('')
  const effectiveDisabled = disabled || busy

  const handleChange = (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    if (!keepValue) event.target.value = ''
    if (!file) return
    setFileName(file.name)
    onFileSelect(file, event)
  }

  return (
    <div className={`field-wrap file-field-wrap ${className ?? ''}`}>
      <span className="field-label" id={undefined}>{label}</span>
      <label className={effectiveDisabled ? 'file-upload-button disabled' : 'file-upload-button'}>
        {busy ? 'Memproses...' : fileName ? (hideFileName ? 'File dipilih' : fileName) : 'Pilih file'}
        <input
          type="file"
          name={name}
          accept={accept}
          disabled={effectiveDisabled}
          aria-invalid={error ? true : undefined}
          className="field-input-file"
          onClick={() => onPickerStart?.()}
          onChange={handleChange}
          onBlur={() => onPickerEnd?.()}
        />
      </label>
      {previewUrl && <img className="file-upload-preview" src={previewUrl} alt="Pratinjau file terpilih" />}
      {progress != null && (
        <div className="file-upload-progress" role="progressbar" aria-valuenow={Math.round(progress)} aria-valuemin={0} aria-valuemax={100}>
          <i style={{ width: `${Math.max(0, Math.min(100, progress))}%` }} />
          <small>{Math.round(progress)}%</small>
        </div>
      )}
      {hint && !error && <small className="field-hint-text">{hint}</small>}
      {error && <small className="field-error-text" role="alert">{error}</small>}
    </div>
  )
}
