import type { ReactNode } from "react";
import { Navigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export function ProtectedRoute({ children }: { children: ReactNode }) {
  const { member, loading } = useAuth();
  if (loading) return <p className="page-loading">불러오는 중...</p>;
  if (!member) return <Navigate to="/login" replace />;
  return <>{children}</>;
}

export function AdminRoute({ children }: { children: ReactNode }) {
  const { member, loading } = useAuth();
  if (loading) return <p className="page-loading">불러오는 중...</p>;
  if (!member) return <Navigate to="/login" replace />;
  if (member.role !== "ADMIN") return <Navigate to="/" replace />;
  return <>{children}</>;
}
