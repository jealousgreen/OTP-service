package com.example.otp.model;

public class OtpConfig {
    private int codeLength;
    private int lifetimeSeconds;

    public OtpConfig() {
    }

    public OtpConfig(int codeLength, int lifetimeSeconds) {
        this.codeLength = codeLength;
        this.lifetimeSeconds = lifetimeSeconds;
    }

    public int getCodeLength() {
        return codeLength;
    }

    public void setCodeLength(int codeLength) {
        this.codeLength = codeLength;
    }

    public int getLifetimeSeconds() {
        return lifetimeSeconds;
    }

    public void setLifetimeSeconds(int lifetimeSeconds) {
        this.lifetimeSeconds = lifetimeSeconds;
    }
}
