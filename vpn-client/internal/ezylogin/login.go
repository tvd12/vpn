package ezylogin

import (
	"bytes"
	"context"
	"crypto/rand"
	"crypto/sha256"
	"encoding/base64"
	"encoding/json"
	"errors"
	"fmt"
	"html"
	"io"
	"net"
	"net/http"
	"net/url"
	"os/exec"
	"runtime"
	"strings"
	"time"
)

const (
	AdminTokenPath  = "ezylogin/api/v1/cli/me/token"
	authorizePath   = "ezylogin/cli/authorize"
	loginDeviceType = "EZYPLATFORM_APP"
	loginTimeout    = 5 * time.Minute
	httpTimeout     = 20 * time.Second
	maxResponseSize = 1 << 20
)

type Token struct {
	AccessToken          string `json:"accessToken"`
	AccessTokenExpiredAt int64  `json:"accessTokenExpiredAt"`
}

type Options struct {
	SiteURL    string
	TokenPath  string
	ClientName string
	DeviceID   string
	NoBrowser  bool
	Port       int
	Out        io.Writer
}

func Login(ctx context.Context, options Options) (*Token, error) {
	if err := checkAvailable(ctx, options.SiteURL, options.TokenPath); err != nil {
		return nil, err
	}
	codeVerifier := randomURLString(32)
	challenge := sha256.Sum256([]byte(codeVerifier))
	state := randomURLString(24)
	listener, err := net.Listen("tcp", fmt.Sprintf("127.0.0.1:%d", options.Port))
	if err != nil {
		return nil, err
	}
	redirectURI := fmt.Sprintf("http://127.0.0.1:%d/callback", listener.Addr().(*net.TCPAddr).Port)
	query := url.Values{}
	query.Set("client_name", options.ClientName)
	query.Set("redirect_uri", redirectURI)
	query.Set("state", state)
	query.Set("code_challenge", base64.RawURLEncoding.EncodeToString(challenge[:]))
	query.Set("code_challenge_method", "S256")
	query.Set("device_id", options.DeviceID)
	query.Set("device_type", loginDeviceType)
	authorizeURL := options.SiteURL + "/" + authorizePath + "?" + query.Encode()

	codes := make(chan string, 1)
	server := &http.Server{
		ReadHeaderTimeout: 10 * time.Second,
		Handler: http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
			if r.URL.Path != "/callback" {
				http.NotFound(w, r)
				return
			}
			code := r.URL.Query().Get("code")
			if r.URL.Query().Get("state") != state || code == "" {
				writePage(w, http.StatusBadRequest, "Login failed", "The login request is invalid, run vpn-client login again.")
				return
			}
			writePage(w, http.StatusOK, "Logged in", "You can close this tab and return to the terminal.")
			select {
			case codes <- code:
			default:
			}
		}),
	}
	go server.Serve(listener)
	defer server.Close()

	fmt.Fprintln(options.Out, "open this URL in a browser to log in:")
	fmt.Fprintln(options.Out, authorizeURL)
	if !options.NoBrowser {
		openBrowser(authorizeURL)
	}
	timer := time.NewTimer(loginTimeout)
	defer timer.Stop()
	var code string
	select {
	case code = <-codes:
	case <-timer.C:
		return nil, errors.New("timed out waiting for the browser login")
	case <-ctx.Done():
		return nil, ctx.Err()
	}
	return exchangeCode(ctx, options.SiteURL, options.TokenPath, code, codeVerifier, redirectURI)
}

func checkAvailable(ctx context.Context, siteURL, tokenPath string) error {
	status, _, err := postJSON(ctx, siteURL+"/"+tokenPath, map[string]any{})
	if err != nil {
		return fmt.Errorf("can not connect to %s: %w", siteURL, err)
	}
	switch status {
	case http.StatusBadRequest:
		return nil
	case http.StatusForbidden:
		return errors.New("CLI login is not allowed on this site, an admin must enable it in EzyLogin settings")
	}
	return fmt.Errorf("CLI login is not available on this site (HTTP %d), the site needs the ezylogin plugin", status)
}

func exchangeCode(ctx context.Context, siteURL, tokenPath, code, codeVerifier, redirectURI string) (*Token, error) {
	status, body, err := postJSON(ctx, siteURL+"/"+tokenPath, map[string]any{
		"code":         code,
		"codeVerifier": codeVerifier,
		"redirectUri":  redirectURI,
	})
	if err != nil {
		return nil, err
	}
	if status == http.StatusForbidden {
		return nil, errors.New("CLI login is not allowed on this site")
	}
	if status != http.StatusOK {
		return nil, fmt.Errorf("token exchange failed (HTTP %d): %s", status, strings.TrimSpace(string(body)))
	}
	var token Token
	if err := json.Unmarshal(body, &token); err != nil || token.AccessToken == "" {
		return nil, errors.New("token exchange returned no access token")
	}
	return &token, nil
}

func postJSON(ctx context.Context, target string, body any) (int, []byte, error) {
	ctx, cancel := context.WithTimeout(ctx, httpTimeout)
	defer cancel()
	data, err := json.Marshal(body)
	if err != nil {
		return 0, nil, err
	}
	request, err := http.NewRequestWithContext(ctx, http.MethodPost, target, bytes.NewReader(data))
	if err != nil {
		return 0, nil, err
	}
	request.Header.Set("Content-Type", "application/json")
	request.Header.Set("Accept", "application/json")
	response, err := http.DefaultClient.Do(request)
	if err != nil {
		return 0, nil, err
	}
	defer response.Body.Close()
	answer, err := io.ReadAll(io.LimitReader(response.Body, maxResponseSize))
	return response.StatusCode, answer, err
}

func writePage(w http.ResponseWriter, status int, title, message string) {
	w.Header().Set("Content-Type", "text/html; charset=utf-8")
	w.Header().Set("Cache-Control", "no-store")
	w.WriteHeader(status)
	fmt.Fprintf(
		w,
		`<!doctype html><html><head><meta charset="utf-8"><title>%s</title>`+
			`<style>body{font-family:-apple-system,sans-serif;display:flex;align-items:center;justify-content:center;`+
			`height:100vh;margin:0;background:#f5f8fc;color:#1d2433}main{text-align:center;padding:24px}`+
			`h1{font-size:20px;margin:0 0 8px}p{color:#5b6475;margin:0}</style></head>`+
			`<body><main dir="auto"><h1>%s</h1><p>%s</p></main></body></html>`,
		html.EscapeString(title),
		html.EscapeString(title),
		html.EscapeString(message),
	)
}

func openBrowser(target string) {
	var command *exec.Cmd
	switch runtime.GOOS {
	case "darwin":
		command = exec.Command("open", target)
	case "windows":
		command = exec.Command("rundll32", "url.dll,FileProtocolHandler", target)
	default:
		command = exec.Command("xdg-open", target)
	}
	if err := command.Start(); err == nil {
		go command.Wait()
	}
}

func randomURLString(size int) string {
	b := make([]byte, size)
	if _, err := rand.Read(b); err != nil {
		panic(err)
	}
	return base64.RawURLEncoding.EncodeToString(b)
}
