export default function Logo() {
  return (
    <span className="flex items-center gap-3">
      <svg
        width="32"
        height="32"
        viewBox="0 0 32 32"
        fill="none"
        stroke="currentColor"
        aria-hidden="true"
      >
        <circle cx="16" cy="16" r="15" strokeWidth="1.5" />
        <path d="M11 9h5.5a7 7 0 0 1 0 14H11zM11 16h12" strokeWidth="2" />
      </svg>
      <span className="text-xl font-semibold tracking-tight">Digital Bank</span>
    </span>
  );
}
