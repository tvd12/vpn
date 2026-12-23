package main

import (
	"bytes"
	"context"
	"encoding/json"
	"os"
	"sort"
	"strings"
	"testing"
)

func TestToolDescriptorMatchesTool(t *testing.T) {
	data, err := os.ReadFile("../../tool.json")
	if err != nil {
		t.Fatal(err)
	}
	var descriptor struct {
		SchemaVersion int                                  `json:"schemaVersion"`
		ID            string                               `json:"id"`
		Version       string                               `json:"version"`
		Tagline       string                               `json:"tagline"`
		Summary       string                               `json:"summary"`
		Highlights    []string                             `json:"highlights"`
		Options       []struct{ Name, Description string } `json:"options"`
		ExitCodes     []struct{ Meaning string }           `json:"exitCodes"`
		Messages      map[string]map[string]string         `json:"messages"`
		UI            struct{ Mode string }                `json:"ui"`
	}
	if err := json.Unmarshal(data, &descriptor); err != nil {
		t.Fatal(err)
	}
	if descriptor.SchemaVersion != 1 || descriptor.ID != toolName || descriptor.Version != version {
		t.Fatalf("tool.json schemaVersion/id/version = %d/%s/%s", descriptor.SchemaVersion, descriptor.ID, descriptor.Version)
	}
	if descriptor.UI.Mode != "form" {
		t.Fatalf("ui.mode = %s", descriptor.UI.Mode)
	}
	keys := append([]string{descriptor.Tagline, descriptor.Summary}, descriptor.Highlights...)
	for _, option := range descriptor.Options {
		keys = append(keys, option.Description)
	}
	for _, exitCode := range descriptor.ExitCodes {
		keys = append(keys, exitCode.Meaning)
	}
	for _, language := range []string{"en", "vi"} {
		messages := descriptor.Messages[language]
		for _, key := range keys {
			if messages[key] == "" {
				t.Errorf("messages.%s.%s is missing", language, key)
			}
		}
	}
	en := sortedKeys(descriptor.Messages["en"])
	vi := sortedKeys(descriptor.Messages["vi"])
	if len(en) != len(vi) {
		t.Fatalf("messages.en has %d keys, messages.vi has %d", len(en), len(vi))
	}
	for i := range en {
		if en[i] != vi[i] {
			t.Fatalf("messages.en and messages.vi differ at %s / %s", en[i], vi[i])
		}
	}
}

func TestOptionsOnlyRunStatus(t *testing.T) {
	t.Setenv("VPN_CLIENT_HOME", t.TempDir())
	var stdout, stderr bytes.Buffer
	if code := run(context.Background(), []string{"--offline"}, &stdout, &stderr); code != exitOK {
		t.Fatalf("the form of the app runs vpn-client with options only, status must answer, got %d: %s", code, stderr.String())
	}
	if !strings.Contains(stdout.String(), "device:        not registered") {
		t.Fatalf("unexpected output: %s", stdout.String())
	}
}

func sortedKeys(values map[string]string) []string {
	answer := make([]string, 0, len(values))
	for key := range values {
		answer = append(answer, key)
	}
	sort.Strings(answer)
	return answer
}
