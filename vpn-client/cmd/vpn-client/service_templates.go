package main

import (
	"bytes"
	"encoding/xml"
	"strings"

	"vpn-client/internal/config"
)

const launchdLabel = "org.youngmonkeys.ezyplatform-vpn"

func systemdUnit(spec serviceSpec) string {
	var builder strings.Builder
	builder.WriteString("[Unit]\n")
	builder.WriteString("Description=" + serviceDisplayName + "\n")
	builder.WriteString("Wants=network-online.target\n")
	builder.WriteString("After=network-online.target\n\n")
	builder.WriteString("[Service]\n")
	builder.WriteString("Type=simple\n")
	builder.WriteString("ExecStart=" + systemdQuote(spec.executable) + " up --service\n")
	builder.WriteString("Restart=on-failure\n")
	builder.WriteString("RestartSec=5\n")
	builder.WriteString("RestartPreventExitStatus=2 3\n")
	if spec.home != "" {
		builder.WriteString("Environment=" + systemdQuote(config.HomeEnv+"="+spec.home) + "\n")
	}
	builder.WriteString("\n[Install]\n")
	builder.WriteString("WantedBy=multi-user.target\n")
	return builder.String()
}

func systemdQuote(value string) string {
	value = strings.ReplaceAll(value, `\`, `\\`)
	value = strings.ReplaceAll(value, `"`, `\"`)
	value = strings.ReplaceAll(value, "%", "%%")
	return `"` + value + `"`
}

func launchdPlist(spec serviceSpec, logFile string) string {
	var builder strings.Builder
	builder.WriteString(`<?xml version="1.0" encoding="UTF-8"?>` + "\n")
	builder.WriteString(`<!DOCTYPE plist PUBLIC "-//Apple//DTD PLIST 1.0//EN" "http://www.apple.com/DTDs/PropertyList-1.0.dtd">` + "\n")
	builder.WriteString(`<plist version="1.0">` + "\n<dict>\n")
	writePlistKeyString(&builder, "Label", launchdLabel)
	builder.WriteString("  <key>ProgramArguments</key>\n  <array>\n")
	for _, argument := range []string{spec.executable, "up", "--service"} {
		builder.WriteString("    <string>" + xmlEscape(argument) + "</string>\n")
	}
	builder.WriteString("  </array>\n")
	builder.WriteString("  <key>RunAtLoad</key>\n  <true/>\n")
	builder.WriteString("  <key>KeepAlive</key>\n  <dict>\n    <key>SuccessfulExit</key>\n    <false/>\n  </dict>\n")
	builder.WriteString("  <key>ThrottleInterval</key>\n  <integer>10</integer>\n")
	writePlistKeyString(&builder, "StandardOutPath", logFile)
	writePlistKeyString(&builder, "StandardErrorPath", logFile)
	if spec.home != "" {
		builder.WriteString("  <key>EnvironmentVariables</key>\n  <dict>\n")
		builder.WriteString("    <key>" + config.HomeEnv + "</key>\n")
		builder.WriteString("    <string>" + xmlEscape(spec.home) + "</string>\n")
		builder.WriteString("  </dict>\n")
	}
	builder.WriteString("</dict>\n</plist>\n")
	return builder.String()
}

func writePlistKeyString(builder *strings.Builder, key, value string) {
	builder.WriteString("  <key>" + key + "</key>\n")
	builder.WriteString("  <string>" + xmlEscape(value) + "</string>\n")
}

func xmlEscape(value string) string {
	var buffer bytes.Buffer
	xml.EscapeText(&buffer, []byte(value))
	return buffer.String()
}
