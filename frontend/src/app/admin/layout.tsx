import type { Metadata } from "next";
import { exigirAdminHabilitado } from "@/lib/api-admin";
import "./admin.css";

export const dynamic = "force-dynamic";
export const metadata: Metadata = {
  title: { default: "Administración", template: "%s · Administración" },
  robots: { index: false, follow: false, nocache: true, googleBot: { index: false, follow: false } },
};

// Envuelve todo /admin: inexistente si el despliegue no lo habilita y siempre fuera de buscadores.
export default function LayoutAdmin({ children }: { children: React.ReactNode }) {
  exigirAdminHabilitado();
  return <div className="admin">{children}</div>;
}
