# ServiceSphere database backup and restore

The Compose database stores its data in the named volume `servicesphere_mysql_data`.
A volume protects data across ordinary container recreation, but it is not a backup.

## Create a compressed backup

Start the stack and run:

```bash
docker compose up -d db
bash scripts/backup-database.sh
```

Backups are written to `./backups` with a UTC timestamp. Set `BACKUP_DIR` to choose another destination:

```bash
BACKUP_DIR=/secure/backup/location bash scripts/backup-database.sh
```

Copy backup files to storage outside the Docker host and protect them as sensitive customer data.

## Restore a backup

Restoring imports data into the database configured by the current Compose environment. It can overwrite or conflict with existing records. First create a current backup, then run:

```bash
bash scripts/restore-database.sh ./backups/servicesphere-YYYYMMDDTHHMMSSZ.sql.gz
```

The restore script requires typing `RESTORE` before it imports the file. It accepts either a gzip-compressed SQL backup or a plain SQL dump.

## Operational notes

- Keep `.env` and database credentials out of backup storage and source control.
- Restrict backup access; dumps contain customer, provider, and booking information.
- Periodically test restores in a non-production environment.
- Define retention and off-host replication according to the deployment's recovery objectives.
- The scripts require Docker Compose, the running `db` service, and standard `gzip` utilities on the host.
