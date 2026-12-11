# Deploying the backend to an Oracle Cloud "Always Free" server

Three containers run on one server:

| Container | What it does |
|---|---|
| `mysql` | Database. Not reachable from the internet. Data lives in a Docker volume. |
| `backend` | This Spring Boot app, built from the repo's `Dockerfile`. |
| `caddy` | Public entry point on ports 80/443. Gets a free https certificate automatically. |

The public address is `https://api.<ip-with-dashes>.sslip.io` — sslip.io turns any IP written
with dashes into a working hostname, so no domain purchase is needed.

## 1. Create the server (Oracle Cloud console)

1. Sign up at oracle.com/cloud/free. A card is needed for identity verification only.
   Pick a **home region** close to your users (e.g. India South – Hyderabad or India West – Mumbai).
   The home region cannot be changed later.
2. On your Mac, make an SSH key (skip if `~/.ssh/id_ed25519.pub` already exists):
   `ssh-keygen -t ed25519 -C "oracle-incredible-facts"`
3. Console → **Compute → Instances → Create instance**:
   - Image: **Canonical Ubuntu 24.04** (the *aarch64* one is picked automatically for Ampere).
   - Shape: **Ampere → VM.Standard.A1.Flex**, **2 OCPUs, 12 GB memory** (the whole free allowance).
     It must show the **Always Free-eligible** label.
   - Networking: create a new VCN with a public subnet; **Assign a public IPv4 address**: yes.
   - SSH keys: **Paste public key** → contents of `~/.ssh/id_ed25519.pub`.
   - Boot volume: default 50 GB is fine (up to 200 GB total is free).
   If you get **"Out of capacity"**, try another availability domain, or retry later.
4. Open ports 80 and 443 in Oracle's firewall:
   Instance → **Subnet** link → **Security Lists** → Default → **Add Ingress Rules**:
   source `0.0.0.0/0`, TCP, destination port `80`; then again for `443`.
5. Note the instance's **Public IP address**. Your API address becomes
   `api.<ip-with-dashes>.sslip.io` (e.g. `129.154.10.20` → `api.129-154-10-20.sslip.io`).

## 2. Prepare the server (one time)

```bash
ssh ubuntu@<PUBLIC_IP>

# Ubuntu images on Oracle block ports 80/443 inside the server too - open them:
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 80 -j ACCEPT
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 443 -j ACCEPT
sudo netfilter-persistent save

# Docker
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker ubuntu
exit          # log out and back in so the docker group applies
```

## 3. Get the code onto the server

The repo is private, so use a GitHub token (classic, `repo` scope) as the password when cloning:

```bash
ssh ubuntu@<PUBLIC_IP>
git clone https://github.com/senthilskindia/IncredibleFactsBackend.git
cd IncredibleFactsBackend && git checkout main      # or feature/app-improvements
```

## 4. Settings and secrets (never committed)

```bash
cd ~/IncredibleFactsBackend/deploy
cp .env.example .env && nano .env                    # API_DOMAIN + two passwords
mkdir -p config
cp secrets.prod.example.properties config/secrets.properties && nano config/secrets.properties
```

Copy the Firebase key from your Mac (run this **on the Mac**):

```bash
scp ~/Documents/Projects/App/backend/config/firebase-service-account.json \
    ubuntu@<PUBLIC_IP>:~/IncredibleFactsBackend/deploy/config/
```

Then lock the files down on the server: `chmod 600 .env config/*`

## 5. Start

```bash
cd ~/IncredibleFactsBackend/deploy
docker compose up -d --build        # first build takes ~5-10 minutes
docker compose logs -f backend      # wait for "Started IncredibleFactsApplication"
```

Check from your Mac: `https://api.<ip-with-dashes>.sslip.io/api/health` should return JSON.

## 6. Backups

```bash
mkdir -p ~/backups
crontab -e
# add:
30 2 * * * /home/ubuntu/IncredibleFactsBackend/deploy/backup.sh >> /home/ubuntu/backups/backup.log 2>&1
```

Copy a backup to your Mac now and then:
`scp ubuntu@<PUBLIC_IP>:~/backups/*.sql.gz ~/Downloads/`

## Updating after new commits

```bash
cd ~/IncredibleFactsBackend && git pull
cd deploy && docker compose up -d --build backend
```

## Useful commands

| Task | Command |
|---|---|
| Status | `docker compose ps` |
| Backend logs | `docker compose logs --tail 200 backend` |
| Restart backend | `docker compose restart backend` |
| MySQL shell | `docker compose exec mysql mysql -ufacts -p incredible_facts` |
