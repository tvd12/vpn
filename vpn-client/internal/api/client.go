package api

import (
	"bytes"
	"context"
	"encoding/json"
	"errors"
	"fmt"
	"io"
	"mime"
	"net/http"
	"sort"
	"strconv"
	"strings"
	"time"
)

const (
	apiPrefix           = "/vpn/api/v1/agent"
	headerDeviceToken   = "X-Vpn-Device-Token"
	headerEnrollmentKey = "X-Vpn-Enrollment-Key"
	defaultTimeout      = 20 * time.Second
	maxResponseSize     = 4 << 20
)

type RegisterRequest struct {
	Name         string `json:"name,omitempty"`
	Hostname     string `json:"hostname,omitempty"`
	Os           string `json:"os,omitempty"`
	AgentVersion string `json:"agentVersion,omitempty"`
	PublicKey    string `json:"publicKey"`
}

type RegisterResponse struct {
	DeviceID             int64    `json:"deviceId"`
	DeviceToken          string   `json:"deviceToken"`
	DeviceTokenExpiredAt int64    `json:"deviceTokenExpiredAt"`
	Name                 string   `json:"name"`
	Status               string   `json:"status"`
	Ipv4Address          string   `json:"ipv4Address"`
	NetworkCidr          string   `json:"networkCidr"`
	Mtu                  int      `json:"mtu"`
	StunServers          []string `json:"stunServers"`
	PollIntervalSeconds  int      `json:"pollIntervalSeconds"`
}

type DeviceResponse struct {
	ID          int64  `json:"id"`
	NetworkID   int64  `json:"networkId"`
	Name        string `json:"name"`
	Ipv4Address string `json:"ipv4Address"`
	PublicKey   string `json:"publicKey"`
	Status      string `json:"status"`
}

type Error struct {
	Status int
	Fields map[string]string
	Body   string
}

func (e *Error) Error() string {
	if len(e.Fields) > 0 {
		keys := make([]string, 0, len(e.Fields))
		for key := range e.Fields {
			keys = append(keys, key)
		}
		sort.Strings(keys)
		parts := make([]string, 0, len(keys))
		for _, key := range keys {
			parts = append(parts, key+": "+e.Fields[key])
		}
		return fmt.Sprintf("HTTP %d (%s)", e.Status, strings.Join(parts, ", "))
	}
	if e.Body != "" {
		return fmt.Sprintf("HTTP %d: %s", e.Status, e.Body)
	}
	return fmt.Sprintf("HTTP %d", e.Status)
}

func IsUnauthorized(err error) bool {
	var apiErr *Error
	return errors.As(err, &apiErr) && apiErr.Status == http.StatusUnauthorized
}

func IsForbidden(err error) bool {
	var apiErr *Error
	return errors.As(err, &apiErr) && apiErr.Status == http.StatusForbidden
}

type Client struct {
	siteURL   string
	userAgent string
	http      *http.Client
}

func NewClient(siteURL, userAgent string) *Client {
	return &Client{
		siteURL:   strings.TrimRight(siteURL, "/"),
		userAgent: userAgent,
		http:      &http.Client{Timeout: defaultTimeout},
	}
}

func (c *Client) Register(ctx context.Context, adminToken string, request RegisterRequest) (*RegisterResponse, error) {
	var answer RegisterResponse
	header := http.Header{}
	header.Set("Authorization", "Bearer "+adminToken)
	if err := c.do(ctx, http.MethodPost, "/register", header, request, &answer); err != nil {
		return nil, err
	}
	return &answer, checkRegisterResponse(&answer)
}

func (c *Client) Enroll(ctx context.Context, enrollmentKey string, request RegisterRequest) (*RegisterResponse, error) {
	var answer RegisterResponse
	header := http.Header{}
	header.Set(headerEnrollmentKey, enrollmentKey)
	if err := c.do(ctx, http.MethodPost, "/enroll", header, request, &answer); err != nil {
		return nil, err
	}
	return &answer, checkRegisterResponse(&answer)
}

func (c *Client) Me(ctx context.Context, deviceToken string) (*DeviceResponse, error) {
	var answer DeviceResponse
	header := http.Header{}
	header.Set(headerDeviceToken, deviceToken)
	if err := c.do(ctx, http.MethodGet, "/me", header, nil, &answer); err != nil {
		return nil, err
	}
	return &answer, nil
}

func checkRegisterResponse(answer *RegisterResponse) error {
	if answer.DeviceID <= 0 || answer.DeviceToken == "" || answer.Ipv4Address == "" {
		return errors.New("the site returned an incomplete registration")
	}
	return nil
}

func (c *Client) do(
	ctx context.Context,
	method string,
	path string,
	header http.Header,
	body any,
	answer any,
) error {
	var reader io.Reader
	if body != nil {
		data, err := json.Marshal(body)
		if err != nil {
			return err
		}
		reader = bytes.NewReader(data)
	}
	request, err := http.NewRequestWithContext(ctx, method, c.siteURL+apiPrefix+path, reader)
	if err != nil {
		return err
	}
	for key, values := range header {
		for _, value := range values {
			request.Header.Add(key, value)
		}
	}
	request.Header.Set("Accept", "application/json")
	if body != nil {
		request.Header.Set("Content-Type", "application/json")
	}
	if c.userAgent != "" {
		request.Header.Set("User-Agent", c.userAgent)
	}
	response, err := c.http.Do(request)
	if err != nil {
		return fmt.Errorf("can not connect to %s: %w", c.siteURL, err)
	}
	defer response.Body.Close()
	data, err := io.ReadAll(io.LimitReader(response.Body, maxResponseSize))
	if err != nil {
		return err
	}
	if response.StatusCode >= 400 {
		return toError(response.StatusCode, data)
	}
	if answer == nil || response.StatusCode == http.StatusNoContent {
		return nil
	}
	mediaType, _, _ := mime.ParseMediaType(response.Header.Get("Content-Type"))
	if mediaType != "application/json" {
		return errors.New("the site did not answer with JSON, check the site URL is the admin URL and the vpn plugin is installed")
	}
	if err := json.Unmarshal(data, answer); err != nil {
		return fmt.Errorf("the site returned an invalid answer: %w", err)
	}
	return nil
}

func toError(status int, data []byte) error {
	answer := &Error{Status: status}
	var fields map[string]any
	if json.Unmarshal(data, &fields) == nil && len(fields) > 0 {
		answer.Fields = map[string]string{}
		for key, value := range fields {
			answer.Fields[key] = fmt.Sprint(value)
		}
		return answer
	}
	text := strings.TrimSpace(string(data))
	if len(text) > 200 || strings.HasPrefix(text, "<") {
		text = ""
	}
	answer.Body = text
	return answer
}

type Endpoint struct {
	EndpointType string `json:"endpointType"`
	Address      string `json:"address"`
	Port         int    `json:"port"`
}

type HeartbeatRequest struct {
	Endpoints []Endpoint `json:"endpoints"`
}

type HeartbeatResponse struct {
	Status               string   `json:"status"`
	Version              int64    `json:"version"`
	Mtu                  int      `json:"mtu"`
	StunServers          []string `json:"stunServers"`
	PollIntervalSeconds  int      `json:"pollIntervalSeconds"`
	DeviceTokenExpiredAt int64    `json:"deviceTokenExpiredAt"`
}

type TokenResponse struct {
	DeviceToken          string `json:"deviceToken"`
	DeviceTokenExpiredAt int64  `json:"deviceTokenExpiredAt"`
}

type keyRequest struct {
	PublicKey string `json:"publicKey"`
}

type Peer struct {
	DeviceID      int64      `json:"deviceId"`
	Name          string     `json:"name"`
	PublicKey     string     `json:"publicKey"`
	Ipv4Address   string     `json:"ipv4Address"`
	AllowedIps    []string   `json:"allowedIps"`
	Endpoints     []Endpoint `json:"endpoints"`
	Online        bool       `json:"online"`
	OutboundPorts []string   `json:"outboundPorts"`
	InboundPorts  []string   `json:"inboundPorts"`
}

type PeersResponse struct {
	Version int64  `json:"version"`
	Changed bool   `json:"changed"`
	Peers   []Peer `json:"peers"`
}

func (c *Client) Heartbeat(ctx context.Context, deviceToken string, request HeartbeatRequest) (*HeartbeatResponse, error) {
	if request.Endpoints == nil {
		request.Endpoints = []Endpoint{}
	}
	var answer HeartbeatResponse
	header := http.Header{}
	header.Set(headerDeviceToken, deviceToken)
	if err := c.do(ctx, http.MethodPut, "/heartbeat", header, request, &answer); err != nil {
		return nil, err
	}
	return &answer, nil
}

func (c *Client) Peers(ctx context.Context, deviceToken string, knownVersion int64) (*PeersResponse, error) {
	var answer PeersResponse
	header := http.Header{}
	header.Set(headerDeviceToken, deviceToken)
	path := "/peers?version=" + strconv.FormatInt(knownVersion, 10)
	if err := c.do(ctx, http.MethodGet, path, header, nil, &answer); err != nil {
		return nil, err
	}
	return &answer, nil
}

func (c *Client) UpdateKey(ctx context.Context, deviceToken, publicKey string) error {
	header := http.Header{}
	header.Set(headerDeviceToken, deviceToken)
	return c.do(ctx, http.MethodPut, "/key", header, keyRequest{PublicKey: publicKey}, nil)
}

func (c *Client) RenewToken(ctx context.Context, deviceToken string) (*TokenResponse, error) {
	var answer TokenResponse
	header := http.Header{}
	header.Set(headerDeviceToken, deviceToken)
	if err := c.do(ctx, http.MethodPost, "/token/renew", header, nil, &answer); err != nil {
		return nil, err
	}
	if answer.DeviceToken == "" || answer.DeviceTokenExpiredAt <= 0 {
		return nil, errors.New("the site did not return a new device token")
	}
	return &answer, nil
}
