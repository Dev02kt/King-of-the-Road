#!/bin/bash
set -euo pipefail

# Domain configuration
DOMAIN="kingoftheroad.lol"
WWW_DOMAIN="www.kingoftheroad.lol"
WEBROOT="/var/www/letsencrypt"

# Install Certbot if it is not already installed
if ! command -v certbot >/dev/null 2>&1; then
    echo "Installing Certbot..."
    dnf install -y certbot
fi

# Create the directory for domain verification
mkdir -p "$WEBROOT/.well-known/acme-challenge"

# Validate the Nginx configuration
nginx -t

echo "SSL prerequisites are ready."

# Test certificate issuance for both domains
echo "Testing Let's Encrypt domain verification..."

certbot certonly \
    --webroot \
    --webroot-path "$WEBROOT" \
    --domain "$DOMAIN" \
    --domain "$WWW_DOMAIN" \
    --email "$CERTBOT_EMAIL" \
    --agree-tos \
    --non-interactive \
    --dry-run

echo "Domain verification successful."
