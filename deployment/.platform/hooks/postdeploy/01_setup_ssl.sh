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

# Obtain production SSL certificate
echo "Requesting production SSL certificate..."

certbot certonly \
    --webroot \
    --webroot-path "$WEBROOT" \
    --cert-name "$DOMAIN" \
    --domain "$DOMAIN" \
    --domain "$WWW_DOMAIN" \
    --email "$CERTBOT_EMAIL" \
    --agree-tos \
    --non-interactive \
    --keep-until-expiring

echo "Production SSL certificate is ready."

# Configure Nginx HTTPS
echo "Configuring HTTPS..."

TEMPLATE="templates/https.conf.template"
NGINX_CONF="/etc/nginx/conf.d/01_https.conf"

# Verify certificate files exist
test -s "/etc/letsencrypt/live/$DOMAIN/fullchain.pem"
test -s "/etc/letsencrypt/live/$DOMAIN/privkey.pem"

# Preserve the previous configuration if one exists
if [ -f "$NGINX_CONF" ]; then
    cp "$NGINX_CONF" "$NGINX_CONF.bak"
fi

# Install HTTPS configuration
cp "$TEMPLATE" "$NGINX_CONF"

# Validate and activate configuration
if nginx -t && systemctl reload nginx; then
    echo "HTTPS successfully configured."
    rm -f "$NGINX_CONF.bak"
else
    echo "HTTPS configuration failed. Restoring previous settings."

    if [ -f "$NGINX_CONF.bak" ]; then
        mv "$NGINX_CONF.bak" "$NGINX_CONF"
    else
        rm -f "$NGINX_CONF"
    fi

    exit 1
fi
