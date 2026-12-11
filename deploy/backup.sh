#!/usr/bin/env bash
# Daily MySQL backup, keeps the last 14. Install with:  crontab -e
#   30 2 * * * /home/ubuntu/IncredibleFactsBackend/deploy/backup.sh >> /home/ubuntu/backups/backup.log 2>&1
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p "$HOME/backups"
file="$HOME/backups/incredible_facts_$(date +%Y%m%d_%H%M).sql.gz"
docker compose exec -T mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines incredible_facts' | gzip > "$file"
find "$HOME/backups" -name 'incredible_facts_*.sql.gz' -mtime +14 -delete
echo "$(date) saved $file ($(du -h "$file" | cut -f1))"
