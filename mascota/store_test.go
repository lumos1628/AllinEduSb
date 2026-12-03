package main

import (
	"fmt"
	"sync"
	"testing"
)

func TestRecortaALosUltimos20Turnos(t *testing.T) {
	store := NewConversationStore()
	for i := 0; i < 15; i++ {
		store.Append("docente-1", fmt.Sprintf("user-%d", i), fmt.Sprintf("assistant-%d", i))
	}

	history := store.History("docente-1")
	if len(history) != 20 {
		t.Fatalf("history tiene %d turnos, esperaba 20", len(history))
	}
	if history[0].Role != "user" || history[0].Text != "user-5" {
		t.Errorf("primer turno = %#v", history[0])
	}
	if history[19].Role != "assistant" || history[19].Text != "assistant-14" {
		t.Errorf("último turno = %#v", history[19])
	}
}

func TestHistoryDevuelveUnaCopia(t *testing.T) {
	store := NewConversationStore()
	store.Append("docente-1", "Hola", "Qué tal")

	history := store.History("docente-1")
	history[0].Text = "cambiado"

	if got := store.History("docente-1")[0].Text; got != "Hola" {
		t.Errorf("el historial guardado cambió a %q", got)
	}
}

func TestAppendConcurrenteNoRompeElHistorial(t *testing.T) {
	store := NewConversationStore()

	var wg sync.WaitGroup
	for i := 0; i < 50; i++ {
		wg.Add(1)
		go func(i int) {
			defer wg.Done()
			store.Append("docente-1", fmt.Sprintf("user-%d", i), fmt.Sprintf("assistant-%d", i))
		}(i)
	}
	wg.Wait()

	if history := store.History("docente-1"); len(history) != 20 {
		t.Errorf("history tiene %d turnos, esperaba 20", len(history))
	}
}
