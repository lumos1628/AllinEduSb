package main

import "sync"

const maxTurns = 20

// Turn es un mensaje de la conversación tal como viaja al gateway.
type Turn struct {
	Role string `json:"role"`
	Text string `json:"text"`
}

// ConversationStore guarda el historial en memoria: el chatbot lo reenvía en
// cada llamada, como en la semana 15. Un mutex protege el mapa entre goroutines.
type ConversationStore struct {
	mu   sync.Mutex
	byID map[string][]Turn
}

func NewConversationStore() *ConversationStore {
	return &ConversationStore{byID: make(map[string][]Turn)}
}

// History devuelve una copia para que quien la use no mute el historial guardado.
func (s *ConversationStore) History(id string) []Turn {
	s.mu.Lock()
	defer s.mu.Unlock()

	turns := make([]Turn, len(s.byID[id]))
	copy(turns, s.byID[id])
	return turns
}

// Append guarda el intercambio solo cuando el gateway respondió bien y recorta
// a los últimos 20 mensajes para no crecer sin límite.
func (s *ConversationStore) Append(id, user, assistant string) {
	s.mu.Lock()
	defer s.mu.Unlock()

	turns := append(s.byID[id],
		Turn{Role: "user", Text: user},
		Turn{Role: "assistant", Text: assistant})
	if len(turns) > maxTurns {
		turns = turns[len(turns)-maxTurns:]
	}
	s.byID[id] = turns
}

func (s *ConversationStore) Forget(id string) {
	s.mu.Lock()
	defer s.mu.Unlock()
	delete(s.byID, id)
}
