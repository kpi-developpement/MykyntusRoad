"use client";

import { useEffect } from "react";
import { MotionConfig } from "motion/react";
import { installPointerFx } from "../../../fx/pointerFx";
import { AuthProvider } from "../../../context/AuthContext";
import { ConfirmProvider } from "../../confirm/ConfirmProvider/ConfirmProvider";
import { ToastProvider } from "../../toast/ToastProvider/ToastProvider";

/** Global providers: animations, authentication, notifications, confirmations. */
export function AppProviders({ children }: { children: React.ReactNode }) {
  // one hover engine for every card of the application
  useEffect(() => installPointerFx(), []);
  return (
    <MotionConfig reducedMotion="user">
      <AuthProvider>
        <ToastProvider>
          <ConfirmProvider>{children}</ConfirmProvider>
        </ToastProvider>
      </AuthProvider>
    </MotionConfig>
  );
}
