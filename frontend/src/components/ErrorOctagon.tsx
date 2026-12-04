type ErrorOctagonProps = {
  className?: string
  fill?: string
}

export default function ErrorOctagon({
  className,
  fill = 'var(--status-error-icon)',
}: ErrorOctagonProps) {
  return (
    <svg
      className={className}
      width="20"
      height="20"
      viewBox="0 0 20 20"
      aria-hidden="true"
    >
      <polygon
        points="6.5,1 13.5,1 19,6.5 19,13.5 13.5,19 6.5,19 1,13.5 1,6.5"
        fill={fill}
      />
      <rect x="9.1" y="5.5" width="1.8" height="6" rx="0.9" fill="#fff" />
      <circle cx="10" cy="14" r="1.1" fill="#fff" />
    </svg>
  )
}
