package main

import (
	"encoding/json"
	"log/slog"
	"net/http"
	"strings"
	"time"
	"unicode/utf8"
)

const (
	maxBodyBytes    = 16 * 1024
	maxMessageRunes = 1000
)

// ChatHandler aplica las reglas del chatbot y guarda el turno solo cuando el
// gateway respondió bien. No valida tokens: vive en la red privada del core.
type ChatHandler struct {
	gateway *GatewayClient
	store   *ConversationStore
	nombre  string
	logger  *slog.Logger
}

func NewChatHandler(gateway *GatewayClient, store *ConversationStore, nombre string, logger *slog.Logger) *ChatHandler {
	return &ChatHandler{gateway: gateway, store: store, nombre: nombre, logger: logger}
}

type chatRequest struct {
	ConversationID string `json:"conversationId"`
	TeacherName    string `json:"teacherName"`
	Screen         string `json:"screen"`
	Message        string `json:"message"`
}

func (h *ChatHandler) Chat(w http.ResponseWriter, r *http.Request) {
	start := time.Now()

	var req chatRequest
	r.Body = http.MaxBytesReader(w, r.Body, maxBodyBytes)
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
		h.writeError(w, http.StatusBadRequest, "Datos inválidos")
		return
	}

	req.Message = strings.TrimSpace(req.Message)
	if strings.TrimSpace(req.ConversationID) == "" {
		h.writeError(w, http.StatusBadRequest, "Falta el identificador de la conversación")
		return
	}
	if req.Message == "" {
		h.writeError(w, http.StatusBadRequest, "El mensaje no puede estar vacío")
		return
	}
	if utf8.RuneCountInString(req.Message) > maxMessageRunes {
		h.writeError(w, http.StatusBadRequest, "El mensaje no puede superar los 1000 caracteres")
		return
	}

	// El historial se lee antes de llamar: si el gateway falla, no se guarda nada.
	history := h.store.History(req.ConversationID)
	system := SystemPrompt(h.nombre, req.TeacherName, req.Screen)
	reply, err := h.gateway.Generate(r.Context(), system, req.Message, history)
	if err != nil {
		// No se registra el mensaje ni la respuesta: pueden traer datos del docente.
		h.logger.Warn("el gateway falló",
			"conversationId", req.ConversationID,
			"duracion", time.Since(start),
			"error", err)
		h.writeError(w, http.StatusServiceUnavailable, "La mascota no está disponible en este momento")
		return
	}

	h.store.Append(req.ConversationID, req.Message, reply)
	h.logger.Info("respuesta enviada",
		"conversationId", req.ConversationID,
		"duracion", time.Since(start))
	h.writeJSON(w, http.StatusOK, map[string]string{"reply": reply})
}

func (h *ChatHandler) Forget(w http.ResponseWriter, r *http.Request) {
	h.store.Forget(r.PathValue("conversationId"))
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.WriteHeader(http.StatusNoContent)
}

func (h *ChatHandler) Health(w http.ResponseWriter, _ *http.Request) {
	h.writeJSON(w, http.StatusOK, map[string]string{"status": "UP"})
}

func (h *ChatHandler) writeJSON(w http.ResponseWriter, status int, body any) {
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.WriteHeader(status)
	json.NewEncoder(w).Encode(body)
}

func (h *ChatHandler) writeError(w http.ResponseWriter, status int, message string) {
	h.writeJSON(w, status, map[string]string{"error": message})
}
