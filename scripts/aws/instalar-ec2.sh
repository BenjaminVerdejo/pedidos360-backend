#!/usr/bin/env bash
# Prepara una instancia EC2 Ubuntu 24.04 para Pedidos360: Docker, Docker Compose, swap y los repositorios.
# Uso (conectado a la EC2 por SSH o EC2 Instance Connect):
#   curl -fsSL https://raw.githubusercontent.com/BenjaminVerdejo/pedidos360-backend/main/scripts/aws/instalar-ec2.sh | bash
set -euo pipefail

sudo apt-get update -y
sudo apt-get install -y docker.io docker-compose-v2 git
sudo systemctl enable --now docker
sudo usermod -aG docker "$USER"

# 4 GB de swap: Kafka (3 brokers + 3 Zookeeper), RabbitMQ (2 nodos) y 5 servicios Java usan mucha memoria
if [ ! -f /swapfile ]; then
  sudo fallocate -l 4G /swapfile
  sudo chmod 600 /swapfile
  sudo mkswap /swapfile
  sudo swapon /swapfile
  echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
fi

cd "$HOME"
[ -d pedidos360-backend ] || git clone https://github.com/BenjaminVerdejo/pedidos360-backend
[ -d pedidos360-frontend ] || git clone https://github.com/BenjaminVerdejo/pedidos360-frontend

echo
echo "Listo. Cierra esta terminal y vuelve a conectarte para usar docker sin sudo."
echo "Siguiente paso: cd ~/pedidos360-backend && cp .env.example .env && nano .env"
