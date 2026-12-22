import type { ReactElement } from 'react'

export interface RadioOption<Value extends string> {
  readonly value: Value
  readonly line: string
}

export interface RadioChoiceProps<Value extends string> {
  readonly name: string
  readonly legend: string
  readonly options: ReadonlyArray<RadioOption<Value>>
  readonly picked: Value | undefined
  readonly isDisabled: boolean
  readonly onPick: (value: Value) => void
}

export function RadioChoice<Value extends string>(props: RadioChoiceProps<Value>): ReactElement {
  const pick = (value: Value): void => {
    if (props.isDisabled) {
      return
    }
    props.onPick(value)
  }
  return (
    <fieldset
      aria-disabled={props.isDisabled}
      className="group m-0 flex flex-col gap-2 border-0 p-0"
    >
      <legend className="mb-1 font-sans text-label text-ink-muted">{props.legend}</legend>
      {props.options.map(({ value, line }) => (
        <label
          key={value}
          className="flex min-h-control cursor-pointer items-center gap-3 rounded-md border border-line-strong bg-surface-raised px-3 py-2 font-sans text-body text-ink has-checked:border-action has-checked:font-bold group-aria-disabled:cursor-not-allowed group-aria-disabled:border-dashed group-aria-disabled:text-ink-muted"
        >
          <input
            type="radio"
            name={props.name}
            value={value}
            checked={props.picked === value}
            onChange={() => pick(value)}
            className="size-icon shrink-0 accent-action"
          />
          {line}
        </label>
      ))}
    </fieldset>
  )
}
