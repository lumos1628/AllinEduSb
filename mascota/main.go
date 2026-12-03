package main

import (
	"context"
	"errors"
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"syscall"
	"time"
)

func main() {
	logger := slog.New(slog.NewJSONHandler(os.Stdout, nil))

	port := env("PORT", "8082")
	gatewayURL := env("GATEWAY_URL", "http://localhost:8081")
	nombre := env("MASCOTA_NOMBRE", "Titus")

	handler := NewChatHandler(NewGatewayClient(gatewayURL), NewConversationStore(), nombre, logger)

	mux := http.NewServeMux()
	mux.HandleFunc("POST /v1/chat", handler.Chat)
	mux.HandleFunc("DELETE /v1/chat/{conversationId}", handler.Forget)
	mux.HandleFunc("GET /health", handler.Health)

	server := &http.Server{
		Addr:              ":" + port,
		Handler:           mux,
		ReadHeaderTimeout: 5 * time.Second,
		WriteTimeout:      90 * time.Second,
	}

	ctx, stop := signal.NotifyContext(context.Background(), os.Interrupt, syscall.SIGTERM)
	defer stop()

	go func() {
		logger.Info("mascota escuchando", "puerto", port)
		if err := server.ListenAndServe(); err != nil && !errors.Is(err, http.ErrServerClosed) {
			logger.Error("el servidor falló", "error", err)
			stop()
		}
	}()

	<-ctx.Done()
	logger.Info("apagando la mascota")

	shutdownCtx, cancel := context.WithTimeout(context.Background(), 10*time.Second)
	defer cancel()
	if err := server.Shutdown(shutdownCtx); err != nil {
		logger.Error("no se pudo apagar limpiamente", "error", err)
	}
}

// env lee una variable de entorno y usa el valor por defecto si viene vacía.
func env(key, fallback string) string {
	if value := os.Getenv(key); value != "" {
		return value
	}
	return fallback
}
