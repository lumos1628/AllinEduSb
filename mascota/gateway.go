package main

import (
	"bytes"
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"net/http"
	"strings"
	"time"
)

// GatewayClient habla con el llm-gateway, que es quien conoce a Gemini.
type GatewayClient struct {
	baseURL string
	client  *http.Client
}

func NewGatewayClient(baseURL string) *GatewayClient {
	return &GatewayClient{
		baseURL: strings.TrimRight(baseURL, "/"),
		client:  &http.Client{Timeout: 60 * time.Second},
	}
}

type gatewayRequest struct {
	System      string  `json:"system"`
	Prompt      string  `json:"prompt"`
	Temperature float64 `json:"temperature"`
	History     []Turn  `json:"history"`
}

type gatewayResponse struct {
	Text string `json:"text"`
}

// Generate pide texto libre: no manda responseSchema porque el chatbot no
// necesita una estructura fija, solo una respuesta conversacional.
func (g *GatewayClient) Generate(ctx context.Context, system, prompt string, history []Turn) (string, error) {
	if history == nil {
		history = []Turn{}
	}

	body, err := json.Marshal(gatewayRequest{
		System:      system,
		Prompt:      prompt,
		Temperature: 0.7,
		History:     history,
	})
	if err != nil {
		return "", err
	}

	req, err := http.NewRequestWithContext(ctx, http.MethodPost, g.baseURL+"/v1/generate", bytes.NewReader(body))
	if err != nil {
		return "", err
	}
	req.Header.Set("Content-Type", "application/json")

	resp, err := g.client.Do(req)
	if err != nil {
		return "", err
	}
	defer resp.Body.Close()

	if resp.StatusCode < 200 || resp.StatusCode > 299 {
		io.Copy(io.Discard, resp.Body)
		return "", fmt.Errorf("el gateway respondió %d", resp.StatusCode)
	}

	var out gatewayResponse
	if err := json.NewDecoder(resp.Body).Decode(&out); err != nil {
		return "", err
	}
	if strings.TrimSpace(out.Text) == "" {
		return "", errors.New("el gateway respondió sin texto")
	}
	return out.Text, nil
}
