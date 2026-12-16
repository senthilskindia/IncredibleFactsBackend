# Deploying the backend to a cloud server (AWS or Oracle Cloud)

Three containers run on one server:

| Container | What it does |
|---|---|
| `mysql` | Database. Not reachable from the internet. Data lives in a Docker volume. |
| `backend` | This Spring Boot app, built from the repo's `Dockerfile`. |
| `caddy` | Public entry point on ports 80/443. Gets a free https certificate automatically. |

The public address is `https://api.<ip-with-dashes>.sslip.io` — sslip.io turns any IP written
with dashes into a working hostname, so no domain purchase is needed.

## 1a. Create the server on AWS (free plan, up to 6 months)

1. Sign up at aws.amazon.com/free and choose the **Free plan**. In India you can verify
   with Aadhaar (DigiLocker) instead of a card.
2. Top-right region selector: **Asia Pacific (Mumbai) ap-south-1**.
3. **Billing → Budgets → Create budget → Zero spend / Monthly cost budget** (e.g. $5) so
   you are emailed about any spend.
4. **EC2 → Instances → Launch instances**:
   - Name: `incredible-facts`
   - Image: **Ubuntu Server 24.04 LTS**, architecture **64-bit (Arm)**
   - Instance type: **t4g.small** (2 vCPU, 2 GB, Free tier eligible)
   - Key pair: **Create new key pair** → name `incredible-facts`, type ED25519, format `.pem`.
     It downloads `incredible-facts.pem`; on your Mac run
     `mkdir -p ~/.ssh && mv ~/Downloads/incredible-facts.pem ~/.ssh/ && chmod 400 ~/.ssh/incredible-facts.pem`
   - Network settings → Edit: allow **SSH from My IP**, **HTTP from anywhere**, **HTTPS from anywhere**
   - Storage: **20 GiB gp3**
   - Advanced details → **Credit specification: Standard** (avoids extra CPU charges)
5. **EC2 → Elastic IPs → Allocate** → **Associate** it with the instance, so the address
   never changes when the server restarts.
6. Log in: `ssh -i ~/.ssh/incredible-facts.pem ubuntu@<ELASTIC_IP>`

Your API address: `api.<ip-with-dashes>.sslip.io` (e.g. `13.201.5.9` → `api.13-201-5-9.sslip.io`).

## 1b. Or: create the server on Oracle Cloud (Always Free; needs a credit card)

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
ssh -i ~/.ssh/incredible-facts.pem ubuntu@<PUBLIC_IP>   # Oracle: ssh ubuntu@<PUBLIC_IP>

# Oracle only (skip on AWS): Oracle's Ubuntu images also block ports 80/443 inside the server
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 80 -j ACCEPT
sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 443 -j ACCEPT
sudo netfilter-persistent save

# Small servers (2 GB, e.g. AWS t4g.small): add 2 GB of swap so the first build has room
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab

# Docker
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker ubuntu
exit          # log out and back in so the docker group applies
```

## 3. Get the code onto the server

The repo is private, so use a GitHub token (classic, `repo` scope) as the password when cloning:

```bash
ssh -i ~/.ssh/incredible-facts.pem ubuntu@<PUBLIC_IP>   # Oracle: ssh ubuntu@<PUBLIC_IP>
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
