import React from "react";

interface State {
  hasError: boolean;
  message: string;
}

export class ErrorBoundary extends React.Component<
  { children: React.ReactNode },
  State
> {
  state: State = { hasError: false, message: "" };

  static getDerivedStateFromError(error: Error): State {
    return {
      hasError: true,
      message: error?.message || "An unexpected UI error occurred.",
    };
  }

  componentDidCatch(error: Error) {
    console.error("ResolveX UI error boundary caught:", error);
  }

  render() {
    if (this.state.hasError) {
      return (
        <main style={{ padding: "2rem", maxWidth: "40rem", margin: "4rem auto" }}>
          <h1>Something went wrong</h1>
          <p>{this.state.message}</p>
          <button
            className="primary"
            onClick={() => {
              this.setState({ hasError: false, message: "" });
              window.location.href = "/";
            }}
          >
            Reload workspace
          </button>
        </main>
      );
    }
    return this.props.children;
  }
}
