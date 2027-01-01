import type { ReactNode } from "react";
import Logo from "./Logo.tsx";

type Props = {
  title: string;
  text: string;
  children?: ReactNode;
};

// 24 ovals, each turned a little more than the one before. Together they make the pattern.
const RINGS = Array.from({ length: 24 }, (_, i) => i * 7.5);

/** The dark green page with a white card. Login, register and unlock all use it. */
export default function AuthLayout({ title, text, children }: Props) {
  return (
    <div className="relative flex min-h-screen flex-col overflow-hidden bg-forest px-5 py-8 sm:px-14">
      <svg
        viewBox="-400 -400 800 800"
        fill="none"
        aria-hidden="true"
        className="pointer-events-none absolute top-1/2 left-1/2 size-[1500px] max-w-none -translate-1/2"
      >
        {RINGS.map((turn) => (
          <g key={turn} transform={`rotate(${turn})`}>
            <ellipse
              rx="385"
              ry="150"
              stroke="#3f8a6b"
              strokeWidth="0.7"
              opacity="0.55"
            />
            <ellipse
              rx="262"
              ry="205"
              stroke="#5fb08d"
              strokeWidth="0.6"
              opacity="0.4"
            />
          </g>
        ))}
      </svg>

      <header className="relative text-white">
        <Logo />
      </header>

      <main className="relative flex grow items-center justify-center py-10">
        <div className="flex w-full max-w-[440px] flex-col gap-6 rounded-[14px] bg-white p-6 sm:p-10">
          <div className="flex flex-col gap-1.5">
            <h1 className="text-3xl font-semibold tracking-tight">{title}</h1>
            <p className="text-muted">{text}</p>
          </div>
          {children}
        </div>
      </main>

      <footer className="relative text-center text-sm text-[#cfe6db]">
        Digital Bank never asks for your password or code by phone or email.
      </footer>
    </div>
  );
}
