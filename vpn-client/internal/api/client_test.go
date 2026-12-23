package api

import (
	"context"
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"testing"
)

func TestRegisterSendsAdminTokenAndReadsDevice(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodPost || r.URL.Path != "/vpn/api/v1/agent/register" {
			t.Errorf("unexpected %s %s", r.Method, r.URL.Path)
		}
		if r.Header.Get("Authorization") != "Bearer admin-token" {
			t.Errorf("missing admin token")
		}
		var body RegisterRequest
		json.NewDecoder(r.Body).Decode(&body)
		if body.PublicKey != "pub" || body.Hostname != "host-1" {
			t.Errorf("unexpected body %+v", body)
		}
		w.Header().Set("Content-Type", "application/json;charset=utf-8")
		w.Write([]byte(`{"deviceId":5,"deviceToken":"vpnd_a","ipv4Address":"100.64.0.5","status":"PENDING","mtu":1420}`))
	}))
	defer server.Close()
	answer, err := NewClient(server.URL+"/", "vpn-client/test").Register(
		context.Background(),
		"admin-token",
		RegisterRequest{Hostname: "host-1", PublicKey: "pub"},
	)
	if err != nil {
		t.Fatal(err)
	}
	if answer.DeviceID != 5 || answer.Ipv4Address != "100.64.0.5" || answer.Status != "PENDING" {
		t.Fatalf("unexpected answer %+v", answer)
	}
}

func TestEnrollUsesEnrollmentKeyHeaderAndNoBearer(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.URL.Path != "/vpn/api/v1/agent/enroll" || r.Header.Get("X-Vpn-Enrollment-Key") != "vpne_k" {
			t.Errorf("unexpected request %s", r.URL.Path)
		}
		if r.Header.Get("Authorization") != "" {
			t.Errorf("enroll must not send an admin token")
		}
		w.Header().Set("Content-Type", "application/json")
		w.Write([]byte(`{"deviceId":6,"deviceToken":"vpnd_b","ipv4Address":"100.64.0.6","status":"ACTIVE"}`))
	}))
	defer server.Close()
	answer, err := NewClient(server.URL, "").Enroll(context.Background(), "vpne_k", RegisterRequest{PublicKey: "pub"})
	if err != nil || answer.Status != "ACTIVE" {
		t.Fatalf("unexpected answer %+v, %v", answer, err)
	}
}

func TestErrorsKeepStatusAndFields(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "application/json")
		w.WriteHeader(http.StatusUnauthorized)
		w.Write([]byte(`{"deviceToken":"invalid"}`))
	}))
	defer server.Close()
	_, err := NewClient(server.URL, "").Me(context.Background(), "vpnd_x")
	if !IsUnauthorized(err) {
		t.Fatalf("expected 401, got %v", err)
	}
	if err.(*Error).Fields["deviceToken"] != "invalid" {
		t.Fatalf("field error not kept: %v", err)
	}
}

func TestHtmlAnswerMeansPluginMissing(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "text/html")
		w.Write([]byte("<html></html>"))
	}))
	defer server.Close()
	if _, err := NewClient(server.URL, "").Me(context.Background(), "vpnd_x"); err == nil {
		t.Fatal("an HTML page must not be read as a device")
	}
}

func TestIncompleteRegistrationIsRejected(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "application/json")
		w.Write([]byte(`{"deviceId":6}`))
	}))
	defer server.Close()
	if _, err := NewClient(server.URL, "").Enroll(context.Background(), "k", RegisterRequest{}); err == nil {
		t.Fatal("a registration without token and IP must be rejected")
	}
}

func TestUpdateKeySendsDeviceTokenAndPublicKey(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodPut || r.URL.Path != "/vpn/api/v1/agent/key" {
			t.Errorf("unexpected %s %s", r.Method, r.URL.Path)
		}
		if r.Header.Get("X-Vpn-Device-Token") != "vpnd_a" {
			t.Errorf("missing device token")
		}
		var body map[string]string
		json.NewDecoder(r.Body).Decode(&body)
		if body["publicKey"] != "new-pub" {
			t.Errorf("unexpected body %+v", body)
		}
		w.WriteHeader(http.StatusNoContent)
	}))
	defer server.Close()
	if err := NewClient(server.URL, "vpn-client/test").UpdateKey(context.Background(), "vpnd_a", "new-pub"); err != nil {
		t.Fatal(err)
	}
}

func TestRenewTokenReturnsTheNewToken(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.Method != http.MethodPost || r.URL.Path != "/vpn/api/v1/agent/token/renew" {
			t.Errorf("unexpected %s %s", r.Method, r.URL.Path)
		}
		if r.Header.Get("X-Vpn-Device-Token") != "vpnd_old" {
			t.Errorf("the renewal must be authorized by the current token")
		}
		w.Header().Set("Content-Type", "application/json")
		w.Write([]byte(`{"deviceToken":"vpnd_new","deviceTokenExpiredAt":1900000000000}`))
	}))
	defer server.Close()
	answer, err := NewClient(server.URL, "vpn-client/test").RenewToken(context.Background(), "vpnd_old")
	if err != nil {
		t.Fatal(err)
	}
	if answer.DeviceToken != "vpnd_new" || answer.DeviceTokenExpiredAt != 1900000000000 {
		t.Fatalf("unexpected answer %+v", answer)
	}
}

func TestRenewTokenRejectsAnEmptyToken(t *testing.T) {
	server := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "application/json")
		w.Write([]byte(`{}`))
	}))
	defer server.Close()
	if _, err := NewClient(server.URL, "vpn-client/test").RenewToken(context.Background(), "vpnd_old"); err == nil {
		t.Fatal("an answer without a token must be an error, the old token must be kept")
	}
}
