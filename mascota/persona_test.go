package main

import (
	"strings"
	"testing"
)

func TestSystemPromptLlevaNombreDocenteYPantalla(t *testing.T) {
	prompt := SystemPrompt("Titus", "Rosa", "el escritorio con la semana del docente")

	for _, want := range []string{
		"Titus",
		"puma de los Andes",
		"Docente: Rosa.",
		"Pantalla actual: el escritorio con la semana del docente.",
	} {
		if !strings.Contains(prompt, want) {
			t.Errorf("el system no contiene %q", want)
		}
	}

	if strings.Contains(prompt, "%s") {
		t.Error("quedó el marcador del nombre sin reemplazar")
	}
}
