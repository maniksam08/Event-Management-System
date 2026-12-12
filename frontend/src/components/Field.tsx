import { useId, type InputHTMLAttributes, type ReactNode, type SelectHTMLAttributes } from 'react'

const control = 'border-line bg-paper w-full rounded-lg border px-3 py-2.5 aria-[invalid=true]:border-danger'

interface FieldProps {
  label: string
  error?: string
  children: (props: { id: string; className: string; 'aria-invalid': boolean; 'aria-describedby'?: string }) => ReactNode
}

/** A labelled form control that shows its own error message underneath. */
export function Field({ label, error, children }: FieldProps) {
  const id = useId()
  const errorId = `${id}-error`
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-sm font-semibold">{label}</label>
      {children({ id, className: control, 'aria-invalid': Boolean(error), 'aria-describedby': error ? errorId : undefined })}
      {error && <p id={errorId} className="text-danger text-sm">{error}</p>}
    </div>
  )
}

export function TextField({ label, error, ...input }: { label: string; error?: string } & InputHTMLAttributes<HTMLInputElement>) {
  return <Field label={label} error={error}>{(props) => <input {...input} {...props} />}</Field>
}

export function SelectField({ label, error, children, ...select }: { label: string; error?: string } & SelectHTMLAttributes<HTMLSelectElement>) {
  return <Field label={label} error={error}>{(props) => <select {...select} {...props}>{children}</select>}</Field>
}
