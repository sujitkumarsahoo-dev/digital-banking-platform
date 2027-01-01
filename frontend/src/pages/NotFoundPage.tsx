import { Link } from "react-router";
import AuthLayout from "../components/AuthLayout.tsx";

export default function NotFoundPage() {
  return (
    <AuthLayout title="Page not found" text="This address doesn't exist.">
      <Link
        to="/"
        className="flex min-h-[50px] items-center justify-center rounded-lg bg-brand font-semibold text-white hover:bg-brand-dark"
      >
        Go to the start page
      </Link>
    </AuthLayout>
  );
}
