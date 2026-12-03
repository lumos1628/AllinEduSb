package main

import (
	"encoding/json"
	"fmt"
	"io"
	"log/slog"
	"net/http"
	"net/http/httptest"
	"strings"
	"sync"
	"testing"
)

type fakeGateway struct {
	mu       sync.Mutex
	requests []map[string]any
	status   int
	reply    string
}

// nuevoGatewayFalso imita al llm-gateway y guarda los cuerpos recibidos.
func nuevoGatewayFalso(t *testing.T, reply string) (*fakeGateway, *httptest.Server) {
	t.Helper()

	fake := &fakeGateway{status: http.StatusOK, reply: reply}
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		var raw map[string]any
		if err := json.NewDecoder(r.Body).Decode(&raw); err != nil {
			http.Error(w, "pedido inválido", http.StatusBadRequest)
			return
		}

		fake.mu.Lock()
		fake.requests = append(fake.requests, raw)
		status := fake.status
		texto := fake.reply
		fake.mu.Unlock()

		w.Header().Set("Content-Type", "application/json")
		w.WriteHeader(status)
		json.NewEncoder(w).Encode(map[string]any{
			"text":       texto,
			"model":      "modelo-falso",
			"attempts":   1,
			"durationMs": 1,
		})
	}))
	t.Cleanup(server.Close)

	return fake, server
}

func (f *fakeGateway) all(t *testing.T) []map[string]any {
	t.Helper()

	f.mu.Lock()
	defer f.mu.Unlock()
	return append([]map[string]any(nil), f.requests...)
}

func (f *fakeGateway) setStatus(status int) {
	f.mu.Lock()
	defer f.mu.Unlock()
	f.status = status
}

// nuevoServidorMascota arma las mismas rutas que main.go, con un logger mudo.
func nuevoServidorMascota(t *testing.T, gatewayURL string) (*httptest.Server, *ConversationStore) {
	t.Helper()

	store := NewConversationStore()
	logger := slog.New(slog.NewTextHandler(io.Discard, nil))
	handler := NewChatHandler(NewGatewayClient(gatewayURL), store, "Titus", logger)

	mux := http.NewServeMux()
	mux.HandleFunc("POST /v1/chat", handler.Chat)
	mux.HandleFunc("DELETE /v1/chat/{conversationId}", handler.Forget)
	mux.HandleFunc("GET /health", handler.Health)

	server := httptest.NewServer(mux)
	t.Cleanup(server.Close)
	return server, store
}

func postChat(t *testing.T, server *httptest.Server, body string) *http.Response {
	t.Helper()

	resp, err := http.Post(server.URL+"/v1/chat", "application/json", strings.NewReader(body))
	if err != nil {
		t.Fatalf("no se pudo hacer el POST: %v", err)
	}
	t.Cleanup(func() { resp.Body.Close() })
	return resp
}

func decodificar[T any](t *testing.T, resp *http.Response) T {
	t.Helper()

	var out T
	if err := json.NewDecoder(resp.Body).Decode(&out); err != nil {
		t.Fatalf("la respuesta no es JSON: %v", err)
	}
	return out
}

func historialDe(t *testing.T, request map[string]any) []map[string]any {
	t.Helper()

	raw, ok := request["history"].([]any)
	if !ok {
		t.Fatalf("history no es una lista: %#v", request["history"])
	}

	turns := make([]map[string]any, len(raw))
	for i, item := range raw {
		turns[i], ok = item.(map[string]any)
		if !ok {
			t.Fatalf("el turno %d no es un objeto: %#v", i, item)
		}
	}
	return turns
}

func TestChatCorrecto(t *testing.T) {
	fake, gateway := nuevoGatewayFalso(t, "respuesta del gateway")
	server, _ := nuevoServidorMascota(t, gateway.URL)

	resp := postChat(t, server, `{
		"conversationId": "docente-42",
		"teacherName": "Rosa",
		"screen": "el escritorio con la semana del docente",
		"message": "Hola"}`)
	if resp.StatusCode != http.StatusOK {
		t.Fatalf("estado = %d, esperaba 200", resp.StatusCode)
	}
	if body := decodificar[map[string]string](t, resp); body["reply"] != "respuesta del gateway" {
		t.Fatalf("reply = %q", body["reply"])
	}

	requests := fake.all(t)
	if len(requests) != 1 {
		t.Fatalf("el gateway recibió %d pedidos, esperaba 1", len(requests))
	}
	request := requests[0]
	if request["prompt"] != "Hola" {
		t.Errorf("prompt = %v, esperaba Hola", request["prompt"])
	}
	if request["temperature"] != 0.7 {
		t.Errorf("temperature = %v, esperaba 0.7", request["temperature"])
	}
	if _, ok := request["responseSchema"]; ok {
		t.Error("no debe enviarse responseSchema")
	}

	system, _ := request["system"].(string)
	for _, want := range []string{"Titus", "Rosa", "el escritorio con la semana del docente"} {
		if !strings.Contains(system, want) {
			t.Errorf("el system no contiene %q: %s", want, system)
		}
	}
}

func TestSegundoMensajeReenviaElHistorial(t *testing.T) {
	fake, gateway := nuevoGatewayFalso(t, "te ayudo")
	server, _ := nuevoServidorMascota(t, gateway.URL)

	postChat(t, server, `{"conversationId": "docente-42", "message": "Hola"}`)
	postChat(t, server, `{"conversationId": "docente-42", "message": "Otra cosa"}`)

	requests := fake.all(t)
	if len(requests) != 2 {
		t.Fatalf("el gateway recibió %d pedidos, esperaba 2", len(requests))
	}
	if requests[1]["prompt"] != "Otra cosa" {
		t.Errorf("prompt = %v, esperaba Otra cosa", requests[1]["prompt"])
	}

	turns := historialDe(t, requests[1])
	if len(turns) != 2 {
		t.Fatalf("history tiene %d turnos, esperaba 2", len(turns))
	}
	if turns[0]["role"] != "user" || turns[0]["text"] != "Hola" {
		t.Errorf("turno 0 = %#v", turns[0])
	}
	if turns[1]["role"] != "assistant" || turns[1]["text"] != "te ayudo" {
		t.Errorf("turno 1 = %#v", turns[1])
	}
}

func TestGatewayConErrorNoGuardaElTurno(t *testing.T) {
	fake, gateway := nuevoGatewayFalso(t, "no importa")
	fake.setStatus(http.StatusServiceUnavailable)
	server, store := nuevoServidorMascota(t, gateway.URL)

	resp := postChat(t, server, `{"conversationId": "docente-42", "message": "Hola"}`)
	if resp.StatusCode != http.StatusServiceUnavailable {
		t.Fatalf("estado = %d, esperaba 503", resp.StatusCode)
	}
	body := decodificar[map[string]string](t, resp)
	if body["error"] != "La mascota no está disponible en este momento" {
		t.Errorf("error = %q", body["error"])
	}
	if turns := store.History("docente-42"); len(turns) != 0 {
		t.Errorf("el historial quedó con %d turnos", len(turns))
	}
}

func TestGatewayApagadoResponde503(t *testing.T) {
	gateway := httptest.NewServer(http.HandlerFunc(func(http.ResponseWriter, *http.Request) {}))
	url := gateway.URL
	gateway.Close()

	server, _ := nuevoServidorMascota(t, url)
	resp := postChat(t, server, `{"conversationId": "docente-42", "message": "Hola"}`)

	if resp.StatusCode != http.StatusServiceUnavailable {
		t.Fatalf("estado = %d, esperaba 503", resp.StatusCode)
	}
}

func TestPeticionesInvalidasResponden400(t *testing.T) {
	mensajeLargo, err := json.Marshal(strings.Repeat("á", 1001))
	if err != nil {
		t.Fatalf("no se pudo armar el mensaje largo: %v", err)
	}

	fake, gateway := nuevoGatewayFalso(t, "no debería llegar")
	server, _ := nuevoServidorMascota(t, gateway.URL)

	cases := []struct {
		name string
		body string
	}{
		{"mensaje vacío", `{"conversationId": "docente-42", "message": "   "}`},
		{"mensaje de más de 1000 runas", fmt.Sprintf(`{"conversationId": "docente-42", "message": %s}`, mensajeLargo)},
		{"sin conversationId", `{"message": "Hola"}`},
	}

	for _, tc := range cases {
		t.Run(tc.name, func(t *testing.T) {
			resp := postChat(t, server, tc.body)
			if resp.StatusCode != http.StatusBadRequest {
				t.Fatalf("estado = %d, esperaba 400", resp.StatusCode)
			}
			if body := decodificar[map[string]string](t, resp); body["error"] == "" {
				t.Error("la respuesta 400 no trae error")
			}
		})
	}

	if requests := fake.all(t); len(requests) != 0 {
		t.Errorf("el gateway recibió %d pedidos inválidos", len(requests))
	}
}

func TestDeleteBorraElHistorial(t *testing.T) {
	fake, gateway := nuevoGatewayFalso(t, "respuesta")
	server, store := nuevoServidorMascota(t, gateway.URL)

	postChat(t, server, `{"conversationId": "docente-42", "message": "Hola"}`)

	req, err := http.NewRequest(http.MethodDelete, server.URL+"/v1/chat/docente-42", nil)
	if err != nil {
		t.Fatalf("no se pudo armar el DELETE: %v", err)
	}
	resp, err := http.DefaultClient.Do(req)
	if err != nil {
		t.Fatalf("no se pudo hacer el DELETE: %v", err)
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusNoContent {
		t.Fatalf("estado = %d, esperaba 204", resp.StatusCode)
	}
	if turns := store.History("docente-42"); len(turns) != 0 {
		t.Errorf("el historial no se borró: %d turnos", len(turns))
	}

	postChat(t, server, `{"conversationId": "docente-42", "message": "De nuevo"}`)
	requests := fake.all(t)
	if len(requests) != 2 {
		t.Fatalf("el gateway recibió %d pedidos, esperaba 2", len(requests))
	}
	if turns := historialDe(t, requests[1]); len(turns) != 0 {
		t.Errorf("el siguiente chat llevó %d turnos de historial", len(turns))
	}
}

func TestHealth(t *testing.T) {
	_, gateway := nuevoGatewayFalso(t, "")
	server, _ := nuevoServidorMascota(t, gateway.URL)

	resp, err := http.Get(server.URL + "/health")
	if err != nil {
		t.Fatalf("no se pudo hacer el GET: %v", err)
	}
	defer resp.Body.Close()

	if resp.StatusCode != http.StatusOK {
		t.Fatalf("estado = %d, esperaba 200", resp.StatusCode)
	}
	if body := decodificar[map[string]string](t, resp); body["status"] != "UP" {
		t.Errorf("status = %q", body["status"])
	}
}
